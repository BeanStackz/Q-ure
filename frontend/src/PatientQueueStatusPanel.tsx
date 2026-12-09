import { useCallback, useEffect, useRef, useState } from 'react'
import { AuthApiError } from './lib/authApi'
import {
  isPatientQueueStatus,
  patientQueueEventsPath,
  patientQueueStatusPath,
} from './lib/appointmentApi'
import type { PatientQueueStatus } from './lib/appointmentApi'
import { useAuth } from './auth/useAuth'

type PatientQueueStatusPanelProps = {
  appointmentId: string
  appointmentStatus: string
  startAt: string
}

const queueVisibleAppointmentStatuses = new Set([
  'SCHEDULED',
  'CHECKED_IN',
  'IN_PROGRESS',
  'COMPLETED',
])

function isQueueMonitoringAvailable(
  appointmentStatus: string,
  startAt: string,
): boolean {
  if (appointmentStatus !== 'SCHEDULED') {
    return ['CHECKED_IN', 'IN_PROGRESS', 'COMPLETED'].includes(
      appointmentStatus,
    )
  }

  const appointmentTime = new Date(startAt).getTime()
  return (
    Number.isFinite(appointmentTime) &&
    appointmentTime <= Date.now() + 12 * 60 * 60 * 1000
  )
}

function formatQueueStatus(status: string): string {
  return status
    .toLowerCase()
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function formatQueueDate(value: string): string {
  const date = new Date(`${value}T00:00:00Z`)
  return Number.isNaN(date.getTime())
    ? 'Date unavailable'
    : new Intl.DateTimeFormat(undefined, {
        weekday: 'long',
        month: 'long',
        day: 'numeric',
        timeZone: 'UTC',
      }).format(date)
}

function formatUpdatedAt(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Update time unavailable'
    : `Updated ${new Intl.DateTimeFormat(undefined, {
        hour: 'numeric',
        minute: '2-digit',
      }).format(date)}`
}

function getEntryStatusLabel(status: PatientQueueStatus['entryStatus']): string {
  switch (status) {
    case 'WAITING':
      return 'Waiting in queue'
    case 'IN_CONSULTATION':
      return 'Your consultation is in progress'
    case 'COMPLETED':
      return 'Visit complete'
    case 'SKIPPED':
      return 'Please contact the clinic for assistance'
    case 'NO_SHOW':
      return 'Marked as no-show; contact the clinic if this is incorrect'
  }
}

function getEstimatedWait(status: PatientQueueStatus): string {
  if (status.entryStatus === 'IN_CONSULTATION') {
    return 'You are being seen now'
  }
  if (status.estimatedWaitMinutes === null) {
    return 'Not available'
  }
  if (status.estimatedWaitMinutes === 0) {
    return 'Your turn is next'
  }
  return `About ${status.estimatedWaitMinutes} minutes`
}

export default function PatientQueueStatusPanel({
  appointmentId,
  appointmentStatus,
  startAt,
}: PatientQueueStatusPanelProps) {
  const { authenticatedEventStream, authenticatedGet } = useAuth()
  const [queueStatus, setQueueStatus] = useState<PatientQueueStatus | null>(null)
  const [loading, setLoading] = useState(() =>
    isQueueMonitoringAvailable(appointmentStatus, startAt),
  )
  const [unavailable, setUnavailable] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [liveError, setLiveError] = useState('')
  const [liveConnected, setLiveConnected] = useState(false)
  const [attempt, setAttempt] = useState(0)
  const requestInProgress = useRef(false)

  const refreshQueueStatus = useCallback(async () => {
    if (requestInProgress.current) return
    requestInProgress.current = true

    try {
      const response = await authenticatedGet<unknown>(
        patientQueueStatusPath(appointmentId),
      )
      if (!isPatientQueueStatus(response) || response.appointmentId !== appointmentId) {
        throw new Error('Q-ure returned unexpected queue details.')
      }
      setQueueStatus(response)
      setUnavailable(false)
      setLoadError('')
    } catch (error) {
      if (error instanceof AuthApiError && error.status === 404) {
        setQueueStatus(null)
        setUnavailable(true)
        setLoadError('')
      } else {
        setLoadError(
          error instanceof Error
            ? error.message
            : 'Unable to load your queue status.',
        )
      }
    } finally {
      requestInProgress.current = false
      setLoading(false)
    }
  }, [appointmentId, authenticatedGet])

  const canMonitor = isQueueMonitoringAvailable(appointmentStatus, startAt)
  const hasQueueStatus = queueStatus !== null

  useEffect(() => {
    if (!canMonitor || queueStatus || loadError) return

    const initialLoad = unavailable
      ? undefined
      : window.setTimeout(() => {
          void refreshQueueStatus()
        }, 0)
    const interval = window.setInterval(() => {
      void refreshQueueStatus()
    }, 15_000)

    return () => {
      if (initialLoad !== undefined) window.clearTimeout(initialLoad)
      window.clearInterval(interval)
    }
  }, [
    attempt,
    canMonitor,
    loadError,
    queueStatus,
    refreshQueueStatus,
    unavailable,
  ])

  useEffect(() => {
    if (!hasQueueStatus) return

    let active = true
    let reconnectTimer: number | undefined
    let controller: AbortController | undefined

    async function connect() {
      controller = new AbortController()
      try {
        const response = await authenticatedEventStream(
          patientQueueEventsPath(appointmentId),
          controller.signal,
        )
        const reader = response.body?.getReader()
        if (!reader) {
          throw new Error('Q-ure did not provide a queue updates stream.')
        }

        setLiveConnected(true)
        setLiveError('')
        const decoder = new TextDecoder()
        let buffer = ''

        while (active) {
          const { done, value } = await reader.read()
          if (done) break
          buffer += decoder.decode(value, { stream: true })

          let boundary = buffer.match(/\r?\n\r?\n/)
          while (boundary && boundary.index !== undefined) {
            const frame = buffer.slice(0, boundary.index)
            buffer = buffer.slice(boundary.index + boundary[0].length)
            const eventLine = frame
              .split(/\r?\n/)
              .find((line) => line.startsWith('event:'))
            const eventName = eventLine?.slice('event:'.length).trim()
            if (eventName === 'QUEUE_UPDATED' || eventName === 'SYNC_REQUIRED') {
              void refreshQueueStatus()
            }
            boundary = buffer.match(/\r?\n\r?\n/)
          }
        }

        if (active) {
          throw new Error('The live queue updates connection closed.')
        }
      } catch (error) {
        if (!active) return
        setLiveConnected(false)
        setLiveError(
          error instanceof Error
            ? error.message
            : 'Live queue updates are temporarily unavailable.',
        )
        reconnectTimer = window.setTimeout(() => {
          void connect()
        }, 5_000)
      }
    }

    void connect()
    return () => {
      active = false
      if (reconnectTimer !== undefined) window.clearTimeout(reconnectTimer)
      controller?.abort()
    }
  }, [
    appointmentId,
    authenticatedEventStream,
    hasQueueStatus,
    refreshQueueStatus,
  ])

  useEffect(() => {
    if (!queueStatus || !liveError) return
    const interval = window.setInterval(() => {
      void refreshQueueStatus()
    }, 30_000)
    return () => window.clearInterval(interval)
  }, [liveError, queueStatus, refreshQueueStatus])

  if (!queueVisibleAppointmentStatuses.has(appointmentStatus)) return null

  return (
    <section
      className="patient-queue-panel"
      aria-labelledby="patient-queue-heading"
    >
      <div className="patient-queue-panel-heading">
        <div>
          <p className="eyebrow">VISIT DAY</p>
          <h2 id="patient-queue-heading">Your queue status</h2>
        </div>
        {queueStatus && (
          <span
            className={`appointment-status appointment-status--${queueStatus.entryStatus.toLowerCase()}`}
          >
            {formatQueueStatus(queueStatus.entryStatus)}
          </span>
        )}
      </div>

      {queueStatus ? (
        <>
          <p className="patient-queue-date">
            {formatQueueDate(queueStatus.queueDate)} · Queue{' '}
            {queueStatus.queueStatus.toLowerCase()}
          </p>
          <div className="patient-queue-grid">
            <div>
              <span>Your queue number</span>
              <strong>#{queueStatus.queueNumber}</strong>
            </div>
            <div>
              <span>Patients ahead</span>
              <strong>{queueStatus.patientsAhead}</strong>
            </div>
            <div>
              <span>Estimated wait</span>
              <strong>{getEstimatedWait(queueStatus)}</strong>
            </div>
            <div>
              <span>Now serving</span>
              <strong>
                {queueStatus.currentlyServingQueueNumber === null
                  ? 'Not started'
                  : `#${queueStatus.currentlyServingQueueNumber}`}
              </strong>
            </div>
          </div>
          <p className="patient-queue-update" role="status" aria-live="polite">
            {liveError ||
              (liveConnected
                ? `Live updates on · ${formatUpdatedAt(queueStatus.lastUpdatedAt)}`
                : `Connecting to live updates · ${formatUpdatedAt(queueStatus.lastUpdatedAt)}`)}
          </p>
          {queueStatus.entryStatus === 'SKIPPED' ||
          queueStatus.entryStatus === 'NO_SHOW' ? (
            <p className="patient-queue-help">
              {getEntryStatusLabel(queueStatus.entryStatus)}
            </p>
          ) : null}
        </>
      ) : loading ? (
        <p className="patient-queue-message" role="status">
          Checking your queue status…
        </p>
      ) : loadError ? (
        <div className="patient-queue-error">
          <p className="form-notice form-notice--error" role="alert">
            {loadError}
          </p>
          <button
            className="button button--outline"
            type="button"
            onClick={() => {
              setLoadError('')
              setUnavailable(false)
              setLoading(true)
              setAttempt((current) => current + 1)
            }}
          >
            Try again
          </button>
        </div>
      ) : unavailable ? (
        <p className="patient-queue-message">
          Your queue position will appear after the clinic checks you in.
        </p>
      ) : (
        <p className="patient-queue-message">
          Queue details become available after check-in on your visit day.
        </p>
      )}
    </section>
  )
}
