import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import type {
  AppointmentBookingInput,
  DoctorAvailableSlot,
  PatientAppointment,
} from './lib/appointmentApi'
import { doctorAvailabilityPath } from './lib/appointmentApi'
import type { DoctorDirectoryEntry } from './lib/doctorApi'

function isDoctorDirectoryEntry(value: unknown): value is DoctorDirectoryEntry {
  if (!isRecord(value)) return false
  return (
    typeof value.id === 'string' &&
    typeof value.displayName === 'string' &&
    typeof value.specialization === 'string' &&
    typeof value.qualifications === 'string' &&
    (typeof value.experienceYears === 'number' ||
      value.experienceYears === null) &&
    (typeof value.bio === 'string' || value.bio === null) &&
    (typeof value.department === 'string' || value.department === null) &&
    typeof value.consultationFee === 'number' &&
    (typeof value.clinicAddress === 'string' || value.clinicAddress === null)
  )
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function getLocalDate(): string {
  const today = new Date()
  const year = today.getFullYear()
  const month = String(today.getMonth() + 1).padStart(2, '0')
  const day = String(today.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatSlotTime(value: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return 'Time unavailable'
  return new Intl.DateTimeFormat(undefined, {
    hour: 'numeric',
    minute: '2-digit',
    timeZoneName: 'short',
  }).format(date)
}

function formatBookingDate(value: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return 'Date unavailable'
  return new Intl.DateTimeFormat(undefined, {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
    timeZoneName: 'short',
  }).format(date)
}

function initials(name: string): string {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? '')
    .join('')
}

export default function AppointmentBookingPage() {
  const { doctorProfileId = '' } = useParams()
  const { state } = useLocation()
  const doctor =
    typeof state === 'object' &&
    state !== null &&
    'doctor' in state &&
    isDoctorDirectoryEntry(state.doctor)
      ? state.doctor
      : null
  const { authenticatedApiPost, authenticatedGet, session } = useAuth()
  const [date, setDate] = useState(getLocalDate)
  const [slots, setSlots] = useState<DoctorAvailableSlot[]>([])
  const [selectedStartAt, setSelectedStartAt] = useState('')
  const [availabilityLoading, setAvailabilityLoading] = useState(true)
  const [availabilityError, setAvailabilityError] = useState('')
  const [availabilityAttempt, setAvailabilityAttempt] = useState(0)
  const [reasonForVisit, setReasonForVisit] = useState('')
  const [patientNotes, setPatientNotes] = useState('')
  const [booking, setBooking] = useState(false)
  const [bookingError, setBookingError] = useState('')
  const [confirmation, setConfirmation] = useState<PatientAppointment | null>(
    null,
  )

  useEffect(() => {
    document.title = confirmation
      ? 'Appointment confirmed | Q-ure'
      : 'Book an appointment | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [confirmation])

  useEffect(() => {
    let active = true
    authenticatedGet<DoctorAvailableSlot[]>(
      doctorAvailabilityPath(doctorProfileId, date),
    )
      .then((availableSlots) => {
        if (!active) return
        const upcomingSlots = availableSlots.filter(
          (slot) => new Date(slot.startAt).getTime() > Date.now(),
        )
        setSlots(upcomingSlots)
        setSelectedStartAt('')
      })
      .catch((error: unknown) => {
        if (!active) return
        setAvailabilityError(
          error instanceof Error
            ? error.message
            : 'Unable to load availability. Please try again.',
        )
      })
      .finally(() => {
        if (active) setAvailabilityLoading(false)
      })

    return () => {
      active = false
    }
  }, [authenticatedGet, availabilityAttempt, date, doctorProfileId])

  if (!session || session.role !== 'PATIENT') {
    return null
  }

  function handleDateChange(value: string) {
    setDate(value)
    setSlots([])
    setSelectedStartAt('')
    setAvailabilityLoading(true)
    setAvailabilityError('')
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedStartAt) {
      setBookingError('Choose an available appointment time to continue.')
      return
    }

    setBookingError('')
    setBooking(true)

    const request: AppointmentBookingInput = {
      doctorProfileId,
      startAt: selectedStartAt,
      reasonForVisit: reasonForVisit.trim() || null,
      patientNotes: patientNotes.trim() || null,
    }

    try {
      const appointment = await authenticatedApiPost<PatientAppointment>(
        '/api/v1/patients/me/appointments',
        request,
      )
      setConfirmation(appointment)
    } catch (error) {
      setBookingError(
        error instanceof Error
          ? error.message
          : 'Unable to book this appointment. Please choose another time.',
      )
      setSelectedStartAt('')
      setAvailabilityLoading(true)
      setAvailabilityError('')
      setAvailabilityAttempt((attempt) => attempt + 1)
    } finally {
      setBooking(false)
    }
  }

  const minDate = getLocalDate()
  const displayedName = doctor?.displayName ?? 'Selected doctor'

  return (
    <main className="booking-page">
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
        <Link className="profile-account-link" to="/account">
          Dashboard
        </Link>
      </header>

      <section className="booking-content">
        {confirmation ? (
          <div className="booking-confirmation">
            <span className="booking-success-mark" aria-hidden="true">
              ✓
            </span>
            <p className="eyebrow">BOOKING COMPLETE</p>
            <h1>Your appointment is confirmed.</h1>
            <p className="booking-confirmation-intro">
              We’ve scheduled your visit with {displayedName}.
            </p>
            <div className="booking-confirmation-detail">
              <span>Appointment</span>
              <strong>{formatBookingDate(confirmation.startAt)}</strong>
            </div>
            {confirmation.reasonForVisit && (
              <div className="booking-confirmation-detail">
                <span>Reason for visit</span>
                <strong>{confirmation.reasonForVisit}</strong>
              </div>
            )}
            <Link className="button" to="/account">
              Go to your dashboard
            </Link>
          </div>
        ) : (
          <>
            <div className="booking-intro">
              <Link className="booking-back-link" to="/doctors">
                ← Back to doctors
              </Link>
              <p className="eyebrow">APPOINTMENT BOOKING</p>
              <h1>Choose a time that works for you.</h1>
              <p>
                Select an available appointment time. Your booking is confirmed
                only after you submit the request.
              </p>
            </div>

            <section className="booking-doctor-summary">
              <div className="doctor-avatar doctor-directory-avatar" aria-hidden="true">
                {doctor ? initials(doctor.displayName) : 'MD'}
              </div>
              <div>
                <span>Booking with</span>
                <strong>{displayedName}</strong>
                {doctor && (
                  <p>
                    {doctor.specialization}
                    {doctor.department ? ` · ${doctor.department}` : ''}
                  </p>
                )}
              </div>
              {doctor && (
                <div className="booking-doctor-fee">
                  <span>Consultation fee</span>
                  <strong>{doctor.consultationFee.toLocaleString()}</strong>
                </div>
              )}
            </section>

            <form className="booking-form" onSubmit={handleSubmit}>
              <label className="booking-date-field" htmlFor="appointment-date">
                <span>Choose a date</span>
                <input
                  id="appointment-date"
                  type="date"
                  min={minDate}
                  value={date}
                  onChange={(event) => handleDateChange(event.target.value)}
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
                    <p className="form-notice form-notice--error" role="alert">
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
                ) : slots.length ? (
                  <div className="booking-slot-grid">
                    {slots.map((slot) => (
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
                          setBookingError('')
                        }}
                      >
                        <strong>{formatSlotTime(slot.startAt)}</strong>
                        <span>{slot.durationMinutes} min</span>
                      </button>
                    ))}
                  </div>
                ) : (
                  <p className="booking-state-message">
                    No available times on this date. Choose another date to
                    check availability.
                  </p>
                )}
              </fieldset>

              <label className="booking-text-field" htmlFor="visit-reason">
                <span>Reason for visit <small>(optional)</small></span>
                <textarea
                  id="visit-reason"
                  value={reasonForVisit}
                  onChange={(event) => setReasonForVisit(event.target.value)}
                  maxLength={1000}
                  rows={3}
                />
              </label>

              <label className="booking-text-field" htmlFor="patient-notes">
                <span>Notes for the doctor <small>(optional)</small></span>
                <textarea
                  id="patient-notes"
                  value={patientNotes}
                  onChange={(event) => setPatientNotes(event.target.value)}
                  maxLength={5000}
                  rows={4}
                />
              </label>

              {bookingError && (
                <p className="form-notice form-notice--error" role="alert">
                  {bookingError}
                </p>
              )}

              <button
                className="auth-submit booking-submit"
                type="submit"
                disabled={
                  booking ||
                  availabilityLoading ||
                  Boolean(availabilityError) ||
                  !selectedStartAt
                }
              >
                {booking ? 'Booking appointment…' : 'Confirm appointment'}
              </button>
              <p className="booking-privacy-note">
                Your booking is subject to slot availability and will be checked
                again when submitted.
              </p>
            </form>
          </>
        )}
      </section>
    </main>
  )
}
