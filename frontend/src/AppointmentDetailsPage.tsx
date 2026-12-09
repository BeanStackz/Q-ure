import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import type {
  AppointmentCancellationResponse,
  DoctorAvailableSlot,
  PatientAppointment,
} from './lib/appointmentApi'
import {
  doctorAvailabilityPath,
  isAppointmentCancellationResponse,
  isPatientAppointment,
} from './lib/appointmentApi'
import PatientQueueStatusPanel from './PatientQueueStatusPanel'

function formatDate(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Date unavailable'
    : new Intl.DateTimeFormat(undefined, {
        weekday: 'long',
        year: 'numeric',
        month: 'long',
        day: 'numeric',
        hour: 'numeric',
        minute: '2-digit',
        timeZoneName: 'short',
      }).format(date)
}

function formatSlotTime(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Time unavailable'
    : new Intl.DateTimeFormat(undefined, {
        weekday: 'short',
        hour: 'numeric',
        minute: '2-digit',
        timeZoneName: 'short',
      }).format(date)
}

function formatStatus(status: string): string {
  return status
    .toLowerCase()
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function localDate(value?: string): string {
  const date = value ? new Date(value) : new Date()
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export default function AppointmentDetailsPage() {
  const { appointmentId = '' } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const { authenticatedGet, authenticatedRawPost, session } = useAuth()
  const [appointment, setAppointment] = useState<PatientAppointment | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [loadAttempt, setLoadAttempt] = useState(0)
  const [cancelOpen, setCancelOpen] = useState(false)
  const [cancelReason, setCancelReason] = useState('')
  const [rescheduleOpen, setRescheduleOpen] = useState(false)
  const [rescheduleDate, setRescheduleDate] = useState(localDate)
  const [availableSlots, setAvailableSlots] = useState<DoctorAvailableSlot[]>([])
  const [selectedStartAt, setSelectedStartAt] = useState('')
  const [availabilityLoading, setAvailabilityLoading] = useState(false)
  const [availabilityError, setAvailabilityError] = useState('')
  const [availabilityAttempt, setAvailabilityAttempt] = useState(0)
  const [actionError, setActionError] = useState('')
  const [actionLoading, setActionLoading] = useState(false)
  const [cancellation, setCancellation] =
    useState<AppointmentCancellationResponse | null>(null)
  const stateNotice =
    typeof location.state === 'object' &&
    location.state !== null &&
    'notice' in location.state &&
    typeof location.state.notice === 'string'
      ? location.state.notice
      : ''

  useEffect(() => {
    document.title = 'Appointment details | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

  useEffect(() => {
    let active = true
    authenticatedGet<unknown>(
      `/api/v1/patients/me/appointments/${encodeURIComponent(appointmentId)}`,
    )
      .then((response) => {
        if (!isPatientAppointment(response)) {
          throw new Error('Q-ure returned unexpected appointment details.')
        }
        if (active) setAppointment(response)
      })
      .catch((error: unknown) => {
        if (!active) return
        setLoadError(
          error instanceof Error
            ? error.message
            : 'Unable to load this appointment.',
        )
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [appointmentId, authenticatedGet, loadAttempt])

  useEffect(() => {
    if (!rescheduleOpen || !appointment) return

    let active = true
    authenticatedGet<DoctorAvailableSlot[]>(
      doctorAvailabilityPath(appointment.doctorProfileId, rescheduleDate),
    )
      .then((slots) => {
        if (!active) return
        setAvailableSlots(
          slots.filter((slot) => new Date(slot.startAt).getTime() > Date.now()),
        )
        setSelectedStartAt('')
      })
      .catch((error: unknown) => {
        if (!active) return
        setAvailabilityError(
          error instanceof Error
            ? error.message
            : 'Unable to load available times.',
        )
      })
      .finally(() => {
        if (active) setAvailabilityLoading(false)
      })

    return () => {
      active = false
    }
  }, [
    authenticatedGet,
    appointment,
    availabilityAttempt,
    rescheduleDate,
    rescheduleOpen,
  ])

  if (!session || session.role !== 'PATIENT') return null

  async function handleCancel(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setActionLoading(true)
    setActionError('')
    try {
      const response = await authenticatedRawPost<unknown>(
          `/api/v1/patients/me/appointments/${encodeURIComponent(appointmentId)}/cancel`,
          { reason: cancelReason.trim() },
        )
      if (!isAppointmentCancellationResponse(response)) {
        throw new Error('Q-ure returned an unexpected cancellation response.')
      }
      setCancellation(response)
      setAppointment((current) =>
        current ? { ...current, status: response.status } : current,
      )
      setCancelOpen(false)
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to cancel this appointment.',
      )
    } finally {
      setActionLoading(false)
    }
  }

  async function handleReschedule(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedStartAt) {
      setActionError('Choose an available time for your new appointment.')
      return
    }

    setActionLoading(true)
    setActionError('')
    try {
      const response = await authenticatedRawPost<unknown>(
        `/api/v1/patients/me/appointments/${encodeURIComponent(appointmentId)}/reschedule`,
        { newStartAt: selectedStartAt },
      )
      if (!isPatientAppointment(response)) {
        throw new Error('Q-ure returned unexpected appointment details.')
      }
      const replacement = response
      navigate(`/appointments/${encodeURIComponent(replacement.id)}`, {
        replace: true,
        state: { notice: 'Your appointment has been rescheduled.' },
      })
    } catch (error) {
      setActionError(
        error instanceof Error
          ? error.message
          : 'Unable to reschedule this appointment.',
      )
      setSelectedStartAt('')
      setAvailabilityLoading(true)
      setAvailabilityError('')
      setAvailabilityAttempt((attempt) => attempt + 1)
    } finally {
      setActionLoading(false)
    }
  }

  function openReschedule() {
    setActionError('')
    setAvailabilityError('')
    setAvailableSlots([])
    setSelectedStartAt('')
    setRescheduleDate(localDate(appointment?.startAt))
    setAvailabilityLoading(true)
    setRescheduleOpen(true)
  }

  const minDate = localDate()

  return (
    <main className="appointments-page">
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
        <Link className="profile-account-link" to="/appointments">
          All appointments
        </Link>
      </header>

      <section className="appointment-details-content">
        <Link className="booking-back-link" to="/appointments">
          ← Back to appointments
        </Link>

        {loading ? (
          <p className="appointments-state" role="status">
            Loading appointment details…
          </p>
        ) : loadError ? (
          <div className="appointments-error">
            <p className="form-notice form-notice--error" role="alert">
              {loadError}
            </p>
            <button
              className="button button--outline"
              type="button"
              onClick={() => {
                setLoading(true)
                setLoadError('')
                setLoadAttempt((attempt) => attempt + 1)
              }}
            >
              Try again
            </button>
          </div>
        ) : appointment ? (
          <article className="appointment-details-card">
            <p className="eyebrow">APPOINTMENT DETAILS</p>
            <div className="appointment-details-heading">
              <div>
                <h1>Doctor appointment</h1>
                <p>{formatDate(appointment.startAt)}</p>
              </div>
              <span
                className={`appointment-status appointment-status--${appointment.status.toLowerCase()}`}
              >
                {formatStatus(appointment.status)}
              </span>
            </div>

            {stateNotice && (
              <p className="form-notice form-notice--success" role="status">
                {stateNotice}
              </p>
            )}
            {cancellation && (
              <p className="form-notice form-notice--success" role="status">
                Appointment cancelled. The confirmation was sent to your email.
              </p>
            )}

            <dl className="appointment-details-list">
              <div>
                <dt>Reason for visit</dt>
                <dd>{appointment.reasonForVisit || 'Not provided'}</dd>
              </div>
              <div>
                <dt>Notes for the doctor</dt>
                <dd>{appointment.patientNotes || 'Not provided'}</dd>
              </div>
              <div>
                <dt>Consultation fee</dt>
                <dd>{appointment.consultationFee.toLocaleString()}</dd>
              </div>
              <div>
                <dt>Appointment reference</dt>
                <dd>{appointment.id}</dd>
              </div>
            </dl>

            <PatientQueueStatusPanel
              key={appointment.id}
              appointmentId={appointment.id}
              appointmentStatus={appointment.status}
              startAt={appointment.startAt}
            />

            {appointment.status === 'SCHEDULED' ? (
              <div className="appointment-management">
                {actionError && (
                  <p className="form-notice form-notice--error" role="alert">
                    {actionError}
                  </p>
                )}
                {!cancelOpen && !rescheduleOpen && (
                  <div className="account-actions">
                    <button
                      className="button"
                      type="button"
                      onClick={openReschedule}
                    >
                      Reschedule
                    </button>
                    <button
                      className="button button--outline"
                      type="button"
                      onClick={() => {
                        setActionError('')
                        setCancelOpen(true)
                      }}
                    >
                      Cancel appointment
                    </button>
                  </div>
                )}

                {cancelOpen && (
                  <form className="appointment-action-form" onSubmit={handleCancel}>
                    <h2>Cancel this appointment?</h2>
                    <p>
                      Cancellation is subject to the clinic’s notice period.
                      The server will confirm whether this visit can be
                      cancelled.
                    </p>
                    <label className="booking-text-field" htmlFor="cancel-reason">
                      <span>Reason for cancellation</span>
                      <textarea
                        id="cancel-reason"
                        value={cancelReason}
                        onChange={(event) => setCancelReason(event.target.value)}
                        maxLength={500}
                        rows={3}
                        required
                      />
                    </label>
                    <div className="account-actions">
                      <button
                        className="button button--outline"
                        type="button"
                        disabled={actionLoading}
                        onClick={() => setCancelOpen(false)}
                      >
                        Keep appointment
                      </button>
                      <button
                        className="button"
                        type="submit"
                        disabled={actionLoading || !cancelReason.trim()}
                      >
                        {actionLoading ? 'Cancelling…' : 'Confirm cancellation'}
                      </button>
                    </div>
                  </form>
                )}

                {rescheduleOpen && (
                  <form
                    className="appointment-action-form"
                    onSubmit={handleReschedule}
                  >
                    <h2>Choose a new time</h2>
                    <p>
                      Your replacement appointment will be with the same doctor.
                    </p>
                    <label
                      className="booking-date-field"
                      htmlFor="reschedule-date"
                    >
                      <span>New appointment date</span>
                      <input
                        id="reschedule-date"
                        type="date"
                        min={minDate}
                        value={rescheduleDate}
                        onChange={(event) => {
                          setRescheduleDate(event.target.value)
                          setSelectedStartAt('')
                          setAvailabilityLoading(true)
                          setAvailabilityError('')
                          setActionError('')
                        }}
                        required
                      />
                    </label>
                    <fieldset className="booking-slot-fieldset">
                      <legend>Available times</legend>
                      {availabilityLoading ? (
                        <p className="booking-state-message" role="status">
                          Checking available times…
                        </p>
                      ) : availabilityError ? (
                        <div className="booking-inline-error">
                          <p
                            className="form-notice form-notice--error"
                            role="alert"
                          >
                            {availabilityError}
                          </p>
                          <button
                            className="button button--outline"
                            type="button"
                            onClick={() => {
                              setAvailabilityLoading(true)
                              setAvailabilityError('')
                              setAvailabilityAttempt((attempt) => attempt + 1)
                            }}
                          >
                            Try again
                          </button>
                        </div>
                      ) : availableSlots.length ? (
                        <div className="booking-slot-grid">
                          {availableSlots.map((slot) => (
                            <button
                              aria-pressed={selectedStartAt === slot.startAt}
                              className={`booking-slot${
                                selectedStartAt === slot.startAt
                                  ? ' is-selected'
                                  : ''
                              }`}
                              key={slot.startAt}
                              type="button"
                              onClick={() => {
                                setSelectedStartAt(slot.startAt)
                                setActionError('')
                              }}
                            >
                              <strong>{formatSlotTime(slot.startAt)}</strong>
                              <span>{slot.durationMinutes} min</span>
                            </button>
                          ))}
                        </div>
                      ) : (
                        <p className="booking-state-message">
                          No available times on this date. Choose another date.
                        </p>
                      )}
                    </fieldset>
                    <div className="account-actions">
                      <button
                        className="button button--outline"
                        type="button"
                        disabled={actionLoading}
                        onClick={() => {
                          setRescheduleOpen(false)
                          setActionError('')
                        }}
                      >
                        Keep current time
                      </button>
                      <button
                        className="button"
                        type="submit"
                        disabled={
                          actionLoading ||
                          availabilityLoading ||
                          Boolean(availabilityError) ||
                          !selectedStartAt
                        }
                      >
                        {actionLoading ? 'Rescheduling…' : 'Confirm new time'}
                      </button>
                    </div>
                  </form>
                )}
              </div>
            ) : (
              <p className="appointment-policy-note">
                Only scheduled appointments can be changed. Contact the clinic
                if you need help with this visit.
              </p>
            )}
          </article>
        ) : null}
      </section>
    </main>
  )
}
