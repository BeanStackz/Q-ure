import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import type { AppointmentPage, PatientAppointment } from './lib/appointmentApi'
import type { PatientProfile } from './lib/patientApi'

type AccountPageProps = {
  patientProfile?: PatientProfile | null
}

function formatAppointmentDate(
  value: string,
  options: Intl.DateTimeFormatOptions,
) {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Date to be confirmed'
    : new Intl.DateTimeFormat(undefined, options).format(date)
}

function formatAppointmentStatus(status: string) {
  return status
    .toLowerCase()
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function AppointmentCard({ appointment }: { appointment: PatientAppointment }) {
  return (
    <article className="appointment-card">
      <div className="appointment-date">
        <strong>
          {formatAppointmentDate(appointment.startAt, {
            weekday: 'short',
            month: 'short',
            day: 'numeric',
            year: 'numeric',
          })}
        </strong>
        <span>
          {formatAppointmentDate(appointment.startAt, {
            hour: 'numeric',
            minute: '2-digit',
          })}
        </span>
      </div>
      <div className="appointment-description">
        <strong>Doctor appointment</strong>
        {appointment.reasonForVisit && <span>{appointment.reasonForVisit}</span>}
      </div>
      <span className="appointment-status">
        {formatAppointmentStatus(appointment.status)}
      </span>
    </article>
  )
}

export default function AccountPage({ patientProfile }: AccountPageProps) {
  const { authenticatedGet, session, signOut, signOutEverywhere } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [error, setError] = useState('')
  const [working, setWorking] = useState(false)
  const [appointments, setAppointments] = useState<PatientAppointment[]>([])
  const [appointmentCount, setAppointmentCount] = useState(0)
  const [appointmentsLoading, setAppointmentsLoading] = useState(
    session?.role === 'PATIENT',
  )
  const [appointmentsError, setAppointmentsError] = useState('')
  const [appointmentAttempt, setAppointmentAttempt] = useState(0)
  const isPatientDashboard = session?.role === 'PATIENT' && patientProfile
  const notice =
    typeof location.state === 'object' &&
    location.state !== null &&
    'notice' in location.state &&
    typeof location.state.notice === 'string'
      ? location.state.notice
      : ''

  useEffect(() => {
    document.title = isPatientDashboard
      ? 'Patient dashboard | Q-ure'
      : 'Your account | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [isPatientDashboard])

  useEffect(() => {
    if (session?.role !== 'PATIENT') return

    let active = true
    authenticatedGet<AppointmentPage>(
      '/api/v1/patients/me/appointments/upcoming?page=0&size=3',
    )
      .then((page) => {
        if (!active) return
        setAppointments(page.content)
        setAppointmentCount(page.totalElements)
      })
      .catch((appointmentError: unknown) => {
        if (!active) return
        setAppointmentsError(
          appointmentError instanceof Error
            ? appointmentError.message
            : 'Unable to load your upcoming appointments.',
        )
      })
      .finally(() => {
        if (active) setAppointmentsLoading(false)
      })

    return () => {
      active = false
    }
  }, [appointmentAttempt, authenticatedGet, session?.role])

  if (!session) {
    return null
  }

  async function handleSignOut() {
    setError('')
    setWorking(true)
    try {
      await signOut()
      navigate('/login', {
        replace: true,
        state: { notice: 'You have signed out of this device.' },
      })
    } catch (signOutError) {
      navigate('/login', {
        replace: true,
        state: {
          notice:
            signOutError instanceof Error
              ? `You are signed out here, but the server could not revoke the refresh token: ${signOutError.message}`
              : 'You are signed out here, but the server could not revoke the refresh token.',
        },
      })
    } finally {
      setWorking(false)
    }
  }

  async function handleSignOutEverywhere() {
    setError('')
    setWorking(true)
    try {
      await signOutEverywhere()
      navigate('/login', {
        replace: true,
        state: { notice: 'All sessions have been signed out.' },
      })
    } catch (signOutError) {
      setError(
        signOutError instanceof Error
          ? signOutError.message
          : 'Unable to sign out all sessions.',
      )
    } finally {
      setWorking(false)
    }
  }

  return (
    <main className="account-page">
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
          onClick={handleSignOut}
          disabled={working}
        >
          Sign out
        </button>
      </header>

      {isPatientDashboard ? (
        <div className="patient-dashboard">
          <section className="dashboard-welcome">
            <div>
              <p className="eyebrow">YOUR PATIENT DASHBOARD</p>
              <h1>Welcome, {patientProfile.firstName}</h1>
              <p className="account-intro">
                Keep your upcoming care and personal details in one place.
              </p>
            </div>
            <div className="dashboard-welcome-actions">
              <Link className="button" to="/doctors">
                Find a doctor
              </Link>
              <Link className="button button--outline" to="/onboarding/profile">
                Edit profile
              </Link>
            </div>
          </section>

          {notice && (
            <p className="form-notice form-notice--success" role="status">
              {notice}
            </p>
          )}

          <section className="dashboard-overview" aria-label="Account overview">
            <article className="dashboard-overview-card">
              <span>Upcoming appointments</span>
              <strong>{appointmentsLoading ? '—' : appointmentCount}</strong>
              <small>
                {appointmentCount === 1
                  ? 'appointment scheduled'
                  : 'appointments scheduled'}
              </small>
            </article>
            <article className="dashboard-overview-card dashboard-profile-card">
              <span>Patient profile</span>
              <strong>
                {patientProfile.firstName} {patientProfile.lastName}
              </strong>
              <Link to="/onboarding/profile">Review your details</Link>
            </article>
          </section>

          <section className="dashboard-panel">
            <div className="dashboard-panel-heading">
              <div>
                <h2>Upcoming appointments</h2>
                <p>Your next scheduled visits</p>
              </div>
              <div className="dashboard-appointment-heading-actions">
                {appointmentCount > appointments.length && (
                  <span className="dashboard-results-note">
                    Showing the next {appointments.length}
                  </span>
                )}
                <Link to="/appointments">View all</Link>
              </div>
            </div>

            {appointmentsLoading ? (
              <p className="dashboard-loading" role="status">
                Loading your appointments…
              </p>
            ) : appointmentsError ? (
              <div className="dashboard-appointment-error">
                <p className="form-notice form-notice--error" role="alert">
                  {appointmentsError}
                </p>
                <button
                  className="button button--outline"
                  type="button"
                  onClick={() => {
                    setAppointmentsLoading(true)
                    setAppointmentsError('')
                    setAppointmentAttempt((attempt) => attempt + 1)
                  }}
                >
                  Try again
                </button>
              </div>
            ) : appointments.length ? (
              <div className="appointment-list">
                {appointments.map((appointment) => (
                  <Link
                    className="dashboard-appointment-link"
                    key={appointment.id}
                    to={`/appointments/${encodeURIComponent(appointment.id)}`}
                  >
                    <AppointmentCard appointment={appointment} />
                  </Link>
                ))}
              </div>
            ) : (
              <div className="dashboard-empty">
                <p>
                  No upcoming appointments yet. Your scheduled visits will
                  appear here.
                </p>
                <Link className="dashboard-find-doctor" to="/doctors">
                  Browse available doctors
                </Link>
              </div>
            )}
          </section>

          <section className="dashboard-panel dashboard-account-panel">
            <div className="dashboard-panel-heading">
              <div>
                <h2>Account settings</h2>
                <p>Signed in as {session.email}</p>
              </div>
            </div>
            {error && (
              <p className="form-notice form-notice--error" role="alert">
                {error}
              </p>
            )}
            <div className="account-actions">
              <Link className="button button--outline" to="/change-password">
                Change password
              </Link>
              <button
                className="button button--outline"
                type="button"
                onClick={handleSignOutEverywhere}
                disabled={working}
              >
                Sign out all devices
              </button>
            </div>
          </section>
        </div>
      ) : (
        <section className="account-card">
          <p className="eyebrow">YOUR Q-URE ACCOUNT</p>
          <h1>Welcome back</h1>
          <p className="account-intro">
            {session.role === 'PATIENT'
              ? 'Manage your patient details and keep your sign-in secure. Appointment and workspace features will be available here as they’re added.'
              : 'Your sign-in is secure. Doctor workspace features will be available here as they’re added.'}
          </p>

          {notice && (
            <p className="form-notice form-notice--success" role="status">
              {notice}
            </p>
          )}

          <dl className="account-details">
            <div>
              <dt>Email</dt>
              <dd>{session.email}</dd>
            </div>
            <div>
              <dt>Account type</dt>
              <dd>{session.role.toLowerCase()}</dd>
            </div>
          </dl>

          {error && (
            <p className="form-notice form-notice--error" role="alert">
              {error}
            </p>
          )}

          <div className="account-actions">
            {session.role === 'PATIENT' && (
              <Link className="button button--outline" to="/onboarding/profile">
                Edit patient profile
              </Link>
            )}
            <Link className="button" to="/change-password">
              Change password
            </Link>
            <button
              className="button button--outline"
              type="button"
              onClick={handleSignOutEverywhere}
              disabled={working}
            >
              Sign out all devices
            </button>
          </div>
        </section>
      )}
    </main>
  )
}
