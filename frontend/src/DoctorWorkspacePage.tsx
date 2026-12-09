import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import { AuthApiError } from './lib/authApi'
import {
  doctorAppointmentActionPath,
  doctorQueueEntrySkipPath,
  isDoctorDailyAppointments,
  isDoctorDailyQueue,
  isDoctorProfile,
} from './lib/doctorApi'
import type {
  DoctorAppointment,
  DoctorDailyAppointments,
  DoctorDailyQueue,
  DoctorProfile,
} from './lib/doctorApi'

function formatTime(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Time unavailable'
    : new Intl.DateTimeFormat(undefined, {
        hour: 'numeric',
        minute: '2-digit',
      }).format(date)
}

function formatStatus(status: string): string {
  return status
    .toLowerCase()
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function formatDate(value: string): string {
  const date = new Date(`${value}T00:00:00Z`)
  return Number.isNaN(date.getTime())
    ? 'Date unavailable'
    : new Intl.DateTimeFormat(undefined, {
        weekday: 'long',
        year: 'numeric',
        month: 'long',
        day: 'numeric',
        timeZone: 'UTC',
      }).format(date)
}

type AppointmentAction = 'check-in' | 'complete' | 'no-show'

function AppointmentActions({
  appointment,
  approved,
  activeAction,
  onAction,
  onConfirmNoShow,
  confirmingNoShow,
}: {
  appointment: DoctorAppointment
  approved: boolean
  activeAction: string
  onAction: (appointmentId: string, action: AppointmentAction) => void
  onConfirmNoShow: (appointmentId: string) => void
  confirmingNoShow: boolean
}) {
  if (!approved) return null

  if (confirmingNoShow) {
    return (
      <div className="doctor-confirm-actions">
        <span>Mark this patient as a no-show?</span>
        <button
          className="button button--outline"
          type="button"
          onClick={() => onConfirmNoShow('')}
        >
          Keep appointment
        </button>
        <button
          className="button"
          type="button"
          disabled={activeAction === appointment.id}
          onClick={() => onAction(appointment.id, 'no-show')}
        >
          {activeAction === appointment.id ? 'Updating…' : 'Confirm no-show'}
        </button>
      </div>
    )
  }

  if (appointment.status === 'SCHEDULED') {
    return (
      <div className="doctor-row-actions">
        <button
          className="button"
          type="button"
          disabled={activeAction === appointment.id}
          onClick={() => onAction(appointment.id, 'check-in')}
        >
          {activeAction === appointment.id ? 'Checking in…' : 'Check in'}
        </button>
        <button
          className="button button--outline"
          type="button"
          disabled={activeAction === appointment.id}
          onClick={() => onConfirmNoShow(appointment.id)}
        >
          Mark no-show
        </button>
      </div>
    )
  }

  if (appointment.status === 'IN_PROGRESS') {
    return (
      <div className="doctor-row-actions">
        <Link
          className="button button--outline"
          to={`/doctor/consultations/${encodeURIComponent(appointment.id)}`}
        >
          Open consultation
        </Link>
        <button
          className="button"
          type="button"
          disabled={activeAction === appointment.id}
          onClick={() => onAction(appointment.id, 'complete')}
        >
          {activeAction === appointment.id
            ? 'Completing…'
            : 'Complete visit'}
        </button>
      </div>
    )
  }

  if (appointment.status === 'COMPLETED') {
    return (
      <div className="doctor-row-actions">
        <Link
          className="button button--outline"
          to={`/doctor/consultations/${encodeURIComponent(appointment.id)}`}
        >
          View consultation
        </Link>
      </div>
    )
  }

  return null
}

export default function DoctorWorkspacePage() {
  const {
    authenticatedApiPost,
    authenticatedGet,
    authenticatedPatch,
    authenticatedRawGet,
    session,
    signOut,
  } = useAuth()
  const navigate = useNavigate()
  const [profile, setProfile] = useState<DoctorProfile | null>(null)
  const [profileLoading, setProfileLoading] = useState(true)
  const [profileError, setProfileError] = useState('')
  const [dailyAppointments, setDailyAppointments] =
    useState<DoctorDailyAppointments | null>(null)
  const [appointmentsLoading, setAppointmentsLoading] = useState(true)
  const [appointmentsError, setAppointmentsError] = useState('')
  const [queue, setQueue] = useState<DoctorDailyQueue | null>(null)
  const [queueLoading, setQueueLoading] = useState(true)
  const [queueError, setQueueError] = useState('')
  const [refreshAttempt, setRefreshAttempt] = useState(0)
  const [activeAction, setActiveAction] = useState('')
  const [confirmingNoShow, setConfirmingNoShow] = useState('')
  const [confirmingSkip, setConfirmingSkip] = useState('')
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [working, setWorking] = useState(false)
  const approved = profile?.profileStatus === 'APPROVED'

  useEffect(() => {
    document.title = 'Doctor workspace | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

  useEffect(() => {
    let active = true
    authenticatedGet<unknown>('/api/v1/doctors/me/profile')
      .then((response) => {
        if (!isDoctorProfile(response)) {
          throw new Error('Q-ure returned unexpected doctor profile details.')
        }
        if (active) setProfile(response)
      })
      .catch((error: unknown) => {
        if (!active) return
        setProfileError(
          error instanceof Error
            ? error.message
            : 'Unable to load your doctor profile.',
        )
      })
      .finally(() => {
        if (active) setProfileLoading(false)
      })

    return () => {
      active = false
    }
  }, [authenticatedGet])

  useEffect(() => {
    let active = true
    authenticatedRawGet<unknown>('/api/v1/doctors/me/appointments/today')
      .then((response) => {
        if (!isDoctorDailyAppointments(response)) {
          throw new Error('Q-ure returned unexpected daily appointment details.')
        }
        if (!active) return
        setDailyAppointments(response)
        setAppointmentsError('')
      })
      .catch((error: unknown) => {
        if (!active) return
        setAppointmentsError(
          error instanceof Error
            ? error.message
            : 'Unable to load today’s appointments.',
        )
      })
      .finally(() => {
        if (active) setAppointmentsLoading(false)
      })

    return () => {
      active = false
    }
  }, [authenticatedRawGet, refreshAttempt])

  useEffect(() => {
    let active = true
    authenticatedGet<unknown>('/api/v1/doctors/me/queue/today')
      .then((response) => {
        if (!isDoctorDailyQueue(response)) {
          throw new Error('Q-ure returned unexpected queue details.')
        }
        if (!active) return
        setQueue(response)
        setQueueError('')
      })
      .catch((error: unknown) => {
        if (!active) return
        if (error instanceof AuthApiError && error.status === 404) {
          setQueue(null)
          setQueueError('')
        } else {
          setQueueError(
            error instanceof Error
              ? error.message
              : 'Unable to load today’s queue.',
          )
        }
      })
      .finally(() => {
        if (active) setQueueLoading(false)
      })

    return () => {
      active = false
    }
  }, [authenticatedGet, refreshAttempt])

  async function runAppointmentAction(
    appointmentId: string,
    action: AppointmentAction,
  ) {
    setActiveAction(appointmentId)
    setActionError('')
    setNotice('')
    try {
      await authenticatedPatch(
        doctorAppointmentActionPath(appointmentId, action),
      )
      setNotice(
        action === 'check-in'
          ? 'Patient checked in and added to today’s queue.'
          : action === 'complete'
            ? 'Visit marked complete.'
            : 'Appointment marked as a no-show.',
      )
      setConfirmingNoShow('')
      setRefreshAttempt((attempt) => attempt + 1)
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to update this appointment.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function runQueueAction(
    action: 'close' | 'reopen' | 'skip',
    entryId?: string,
  ) {
    const actionId = entryId ?? `queue-${action}`
    setActiveAction(actionId)
    setActionError('')
    setNotice('')
    try {
      const path =
        action === 'skip' && entryId
          ? doctorQueueEntrySkipPath(entryId)
          : `/api/v1/doctors/me/queue/${action}`
      await authenticatedPatch(path)
      setNotice(
        action === 'skip'
          ? 'Patient skipped in the queue.'
          : action === 'close'
            ? 'Today’s queue is closed.'
            : 'Today’s queue is open.',
      )
      setConfirmingSkip('')
      setRefreshAttempt((attempt) => attempt + 1)
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to update today’s queue.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function startNextConsultation() {
    setActiveAction('queue-call-next')
    setActionError('')
    setNotice('')
    try {
      const appointmentId = await authenticatedApiPost<unknown>(
        '/api/v1/doctors/me/queue/call-next',
        {},
      )
      if (typeof appointmentId !== 'string') {
        throw new Error('Q-ure returned an unexpected next-patient response.')
      }
      const patient = queue?.entries.find(
        (entry) => entry.appointmentId === appointmentId,
      )
      setNotice(
        patient
          ? `Consultation started for ${patient.patientName}.`
          : 'The next consultation has started.',
      )
      setRefreshAttempt((attempt) => attempt + 1)
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to start the next consultation.',
      )
    } finally {
      setActiveAction('')
    }
  }

  async function handleSignOut() {
    setWorking(true)
    try {
      await signOut()
      navigate('/login', {
        replace: true,
        state: { notice: 'You have signed out of this device.' },
      })
    } catch (error) {
      navigate('/login', {
        replace: true,
        state: {
          notice:
            error instanceof Error
              ? `You are signed out here, but the server could not revoke the refresh token: ${error.message}`
              : 'You are signed out here, but the server could not revoke the refresh token.',
        },
      })
    } finally {
      setWorking(false)
    }
  }

  if (!session || session.role !== 'DOCTOR') return null

  return (
    <main className="doctor-workspace-page">
      <header className="account-header">
        <Link className="brand" to="/" aria-label="Q-ure home">
          <span className="brand-mark" aria-hidden="true">
            <svg viewBox="0 0 40 40" fill="none">
              <path
                d="M20 3.5a16.5 16.5 0 1 0 11.67 4.83"
                stroke="currentColor"
                strokeWidth="4"
                strokeLinecap="round"
              />
              <path
                d="M20 12v16M12 20h16"
                stroke="currentColor"
                strokeWidth="3.5"
                strokeLinecap="round"
              />
            </svg>
          </span>
          <span>Q-ure</span>
        </Link>
        <button
          className="account-signout"
          type="button"
          disabled={working}
          onClick={handleSignOut}
        >
          Sign out
        </button>
      </header>

      <div className="doctor-workspace">
        <section className="doctor-workspace-welcome">
          <div>
            <p className="eyebrow">DOCTOR WORKSPACE</p>
            <h1>
              {profileLoading
                ? 'Your practice today'
                : profile
                  ? `Welcome, ${profile.displayName}`
                  : 'Your practice today'}
            </h1>
            <p>
              {profile?.specialization ||
                'Manage today’s appointments and patient queue.'}
            </p>
          </div>
          <div className="doctor-workspace-welcome-actions">
            <button
              className="button button--outline"
              type="button"
              onClick={() => setRefreshAttempt((attempt) => attempt + 1)}
            >
              Refresh
            </button>
            <Link className="button" to="/doctor/schedule">
              Manage availability
            </Link>
          </div>
        </section>

        {profileError && (
          <p className="form-notice form-notice--error" role="alert">
            {profileError}
          </p>
        )}
        {profile && profile.profileStatus !== 'APPROVED' && (
          <p className="doctor-workspace-review-note" role="status">
            Your doctor profile is {profile.profileStatus.toLowerCase()}.
            Appointment and queue actions are available after approval.
          </p>
        )}
        {notice && (
          <p className="form-notice form-notice--success" role="status">
            {notice}
          </p>
        )}
        {actionError && (
          <p className="form-notice form-notice--error" role="alert">
            {actionError}
          </p>
        )}

        <section className="doctor-workspace-panel">
          <div className="doctor-workspace-panel-heading">
            <div>
              <h2>Today’s appointments</h2>
              <p>
                {dailyAppointments
                  ? formatDate(dailyAppointments.date)
                  : 'Your schedule for the current clinic day'}
              </p>
            </div>
            {dailyAppointments && (
              <span>{dailyAppointments.totalAppointments} total</span>
            )}
          </div>

          {appointmentsLoading ? (
            <p className="doctor-workspace-state" role="status">
              Loading today’s appointments…
            </p>
          ) : appointmentsError ? (
            <div className="doctor-workspace-error">
              <p className="form-notice form-notice--error" role="alert">
                {appointmentsError}
              </p>
              <button
                className="button button--outline"
                type="button"
                onClick={() => setRefreshAttempt((attempt) => attempt + 1)}
              >
                Try again
              </button>
            </div>
          ) : !dailyAppointments?.appointments.length ? (
            <p className="doctor-workspace-state">
              No appointments are scheduled for today.
            </p>
          ) : (
            <div className="doctor-appointment-list">
              {dailyAppointments.appointments.map((appointment) => (
                <article
                  className="doctor-appointment-row"
                  key={appointment.id}
                >
                  <div className="doctor-appointment-time">
                    <strong>{formatTime(appointment.startAt)}</strong>
                    <span>to {formatTime(appointment.endAt)}</span>
                  </div>
                  <div className="doctor-appointment-patient">
                    <strong>{appointment.patientName}</strong>
                    {appointment.patientPhoneNumber && (
                      <span>{appointment.patientPhoneNumber}</span>
                    )}
                    <span>
                      {appointment.reasonForVisit || 'Reason not provided'}
                    </span>
                    {appointment.patientNotes && (
                      <small>Patient note: {appointment.patientNotes}</small>
                    )}
                  </div>
                  <span
                    className={`appointment-status appointment-status--${appointment.status.toLowerCase()}`}
                  >
                    {formatStatus(appointment.status)}
                  </span>
                  <AppointmentActions
                    appointment={appointment}
                    approved={approved}
                    activeAction={activeAction}
                    confirmingNoShow={confirmingNoShow === appointment.id}
                    onAction={runAppointmentAction}
                    onConfirmNoShow={(appointmentId) =>
                      setConfirmingNoShow(appointmentId)
                    }
                  />
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="doctor-workspace-panel">
          <div className="doctor-workspace-panel-heading">
            <div>
              <h2>Patient queue</h2>
              <p>Check in patients, manage the queue, and start visits in order.</p>
            </div>
            {queue && (
              <span
                className={`appointment-status appointment-status--${queue.status.toLowerCase()}`}
              >
                {formatStatus(queue.status)}
              </span>
            )}
          </div>

          {queueLoading ? (
            <p className="doctor-workspace-state" role="status">
              Loading today’s queue…
            </p>
          ) : queueError ? (
            <div className="doctor-workspace-error">
              <p className="form-notice form-notice--error" role="alert">
                {queueError}
              </p>
              <button
                className="button button--outline"
                type="button"
                onClick={() => setRefreshAttempt((attempt) => attempt + 1)}
              >
                Try again
              </button>
            </div>
          ) : !queue ? (
            <p className="doctor-workspace-state">
              Today’s queue will be created when you check in the first patient.
            </p>
          ) : (
            <>
              <div className="doctor-queue-statistics">
                <div>
                  <span>Waiting</span>
                  <strong>{queue.statistics.waiting}</strong>
                </div>
                <div>
                  <span>In consultation</span>
                  <strong>{queue.statistics.inConsultation}</strong>
                </div>
                <div>
                  <span>Completed</span>
                  <strong>{queue.statistics.completed}</strong>
                </div>
                <div>
                  <span>Queue number</span>
                  <strong>{queue.lastQueueNumber}</strong>
                </div>
              </div>

              {approved && (
                <div className="doctor-queue-actions">
                  <button
                    className="button"
                    type="button"
                    disabled={
                      activeAction === 'queue-call-next' ||
                      queue.status !== 'OPEN' ||
                      queue.statistics.waiting === 0 ||
                      queue.statistics.inConsultation > 0
                    }
                    onClick={startNextConsultation}
                  >
                    {activeAction === 'queue-call-next'
                      ? 'Starting…'
                      : 'Start next consultation'}
                  </button>
                  <button
                    className="button button--outline"
                    type="button"
                    disabled={
                      activeAction === 'queue-close' ||
                      activeAction === 'queue-reopen'
                    }
                    onClick={() =>
                      runQueueAction(
                        queue.status === 'OPEN' ? 'close' : 'reopen',
                      )
                    }
                  >
                    {queue.status === 'OPEN' ? 'Close queue' : 'Reopen queue'}
                  </button>
                </div>
              )}

              {queue.entries.length ? (
                <div className="doctor-queue-list">
                  {queue.entries.map((entry) => (
                    <article className="doctor-queue-row" key={entry.id}>
                      <span className="doctor-queue-number">
                        #{entry.queueNumber}
                      </span>
                      <div className="doctor-queue-patient">
                        <strong>{entry.patientName}</strong>
                        <span>
                          {formatTime(entry.appointmentStartAt)}
                          {entry.reasonForVisit
                            ? ` · ${entry.reasonForVisit}`
                            : ''}
                        </span>
                      </div>
                      <span
                        className={`appointment-status appointment-status--${entry.status.toLowerCase()}`}
                      >
                        {formatStatus(entry.status)}
                      </span>
                      {approved && entry.status === 'WAITING' && (
                        confirmingSkip === entry.id ? (
                          <div className="doctor-confirm-actions">
                            <span>Skip this patient?</span>
                            <button
                              className="button button--outline"
                              type="button"
                              onClick={() => setConfirmingSkip('')}
                            >
                              Keep in queue
                            </button>
                            <button
                              className="button"
                              type="button"
                              disabled={activeAction === entry.id}
                              onClick={() =>
                                runQueueAction('skip', entry.id)
                              }
                            >
                              {activeAction === entry.id
                                ? 'Updating…'
                                : 'Confirm skip'}
                            </button>
                          </div>
                        ) : (
                          <button
                            className="button button--outline"
                            type="button"
                            disabled={queue.status !== 'OPEN'}
                            onClick={() => setConfirmingSkip(entry.id)}
                          >
                            Skip
                          </button>
                        )
                      )}
                    </article>
                  ))}
                </div>
              ) : (
                <p className="doctor-workspace-state">
                  No patients have checked in yet.
                </p>
              )}
            </>
          )}
        </section>

        <section className="doctor-workspace-summary" aria-label="Today summary">
          <div>
            <span>Scheduled</span>
            <strong>{dailyAppointments?.scheduledAppointments ?? '—'}</strong>
          </div>
          <div>
            <span>Checked in</span>
            <strong>{dailyAppointments?.checkedInAppointments ?? '—'}</strong>
          </div>
          <div>
            <span>In progress</span>
            <strong>{dailyAppointments?.inProgressAppointments ?? '—'}</strong>
          </div>
          <div>
            <span>Completed</span>
            <strong>{dailyAppointments?.completedAppointments ?? '—'}</strong>
          </div>
        </section>

        <footer className="doctor-workspace-footer">
          <span>{session.email}</span>
          <Link to="/change-password">Change password</Link>
        </footer>
      </div>
    </main>
  )
}
