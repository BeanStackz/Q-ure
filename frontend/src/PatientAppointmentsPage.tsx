import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import {
  isAppointmentPage,
  type AppointmentPage,
  type PatientAppointment,
} from './lib/appointmentApi'

type AppointmentTab = 'upcoming' | 'past' | 'cancelled'

const tabLabels: Record<AppointmentTab, string> = {
  upcoming: 'Upcoming',
  past: 'Past visits',
  cancelled: 'Cancelled',
}

function formatDate(value: string, options: Intl.DateTimeFormatOptions): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Date unavailable'
    : new Intl.DateTimeFormat(undefined, options).format(date)
}

function formatStatus(status: string): string {
  return status
    .toLowerCase()
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function getAppointmentsPath(tab: AppointmentTab, page: number): string {
  const params = new URLSearchParams({ page: String(page), size: '10' })
  if (tab === 'upcoming') {
    return `/api/v1/patients/me/appointments/upcoming?${params.toString()}`
  }
  if (tab === 'past') {
    return `/api/v1/patients/me/appointments/history?${params.toString()}`
  }
  params.set('status', 'CANCELLED')
  return `/api/v1/patients/me/appointments?${params.toString()}`
}

function AppointmentRow({ appointment }: { appointment: PatientAppointment }) {
  return (
    <article className="managed-appointment-row">
      <div className="managed-appointment-date">
        <strong>
          {formatDate(appointment.startAt, {
            weekday: 'short',
            month: 'short',
            day: 'numeric',
            year: 'numeric',
          })}
        </strong>
        <span>
          {formatDate(appointment.startAt, {
            hour: 'numeric',
            minute: '2-digit',
            timeZoneName: 'short',
          })}
        </span>
      </div>
      <div className="managed-appointment-summary">
        <strong>Doctor appointment</strong>
        <span>
          {appointment.reasonForVisit || 'No reason provided'}
        </span>
      </div>
      <span
        className={`appointment-status appointment-status--${appointment.status.toLowerCase()}`}
      >
        {formatStatus(appointment.status)}
      </span>
      <Link
        className="managed-appointment-link"
        to={`/appointments/${encodeURIComponent(appointment.id)}`}
        state={{ appointment }}
      >
        View details
      </Link>
    </article>
  )
}

export default function PatientAppointmentsPage() {
  const { authenticatedGet, session } = useAuth()
  const [tab, setTab] = useState<AppointmentTab>('upcoming')
  const [pageNumber, setPageNumber] = useState(0)
  const [result, setResult] = useState<AppointmentPage | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    document.title = 'My appointments | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

  useEffect(() => {
    if (session?.role !== 'PATIENT') return

    let active = true
    authenticatedGet<unknown>(
      getAppointmentsPath(tab, pageNumber),
    )
      .then((response) => {
        if (!isAppointmentPage(response)) {
          throw new Error('Q-ure returned an unexpected appointments response.')
        }
        if (active) setResult(response)
      })
      .catch((requestError: unknown) => {
        if (!active) return
        setError(
          requestError instanceof Error
            ? requestError.message
            : 'Unable to load appointments. Please try again.',
        )
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [attempt, authenticatedGet, pageNumber, session?.role, tab])

  if (!session || session.role !== 'PATIENT') return null

  function chooseTab(nextTab: AppointmentTab) {
    setTab(nextTab)
    setPageNumber(0)
    setResult(null)
    setLoading(true)
    setError('')
  }

  function changePage(nextPage: number) {
    setPageNumber(nextPage)
    setLoading(true)
    setError('')
  }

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
        <Link className="profile-account-link" to="/account">
          Dashboard
        </Link>
      </header>

      <section className="appointments-content">
        <div className="appointments-page-heading">
          <div>
            <p className="eyebrow">YOUR CARE, IN ONE PLACE</p>
            <h1>My appointments</h1>
            <p>Review upcoming visits and manage changes to your care.</p>
          </div>
          <div className="appointments-heading-actions">
            <Link className="button button--outline" to="/consultations">
              Visit history
            </Link>
            <Link className="button" to="/doctors">
              Find a doctor
            </Link>
          </div>
        </div>

        <nav className="appointment-tabs" aria-label="Appointment categories">
          {(Object.keys(tabLabels) as AppointmentTab[]).map((tabKey) => (
            <button
              aria-pressed={tab === tabKey}
              className={`appointment-tab${tab === tabKey ? ' is-active' : ''}`}
              key={tabKey}
              type="button"
              onClick={() => chooseTab(tabKey)}
            >
              {tabLabels[tabKey]}
            </button>
          ))}
        </nav>

        <section className="appointments-list-panel">
          <div className="appointments-list-heading">
            <div>
              <h2>{tabLabels[tab]}</h2>
              <p>
                {loading
                  ? 'Loading appointments…'
                  : `${result?.totalElements ?? 0} ${
                      result?.totalElements === 1
                        ? 'appointment'
                        : 'appointments'
                    }`}
              </p>
            </div>
            {result && result.totalPages > 1 && (
              <span>
                Page {result.page + 1} of {result.totalPages}
              </span>
            )}
          </div>

          {loading ? (
            <p className="appointments-state" role="status">
              Loading your appointments…
            </p>
          ) : error ? (
            <div className="appointments-error">
              <p className="form-notice form-notice--error" role="alert">
                {error}
              </p>
              <button
                className="button button--outline"
                type="button"
                onClick={() => {
                  setLoading(true)
                  setError('')
                  setAttempt((current) => current + 1)
                }}
              >
                Try again
              </button>
            </div>
          ) : result?.content.length ? (
            <>
              <div className="managed-appointment-list">
                {result.content.map((appointment) => (
                  <AppointmentRow
                    appointment={appointment}
                    key={appointment.id}
                  />
                ))}
              </div>
              {result.totalPages > 1 && (
                <nav
                  className="appointments-pagination"
                  aria-label="Appointment pages"
                >
                  <button
                    className="button button--outline"
                    type="button"
                    disabled={result.first || loading}
                    onClick={() => changePage(pageNumber - 1)}
                  >
                    Previous
                  </button>
                  <span>
                    Page {result.page + 1} of {result.totalPages}
                  </span>
                  <button
                    className="button button--outline"
                    type="button"
                    disabled={result.last || loading}
                    onClick={() => changePage(pageNumber + 1)}
                  >
                    Next
                  </button>
                </nav>
              )}
            </>
          ) : (
            <div className="appointments-empty">
              <h3>
                {tab === 'upcoming'
                  ? 'No upcoming appointments'
                  : tab === 'past'
                    ? 'No past visits yet'
                    : 'No cancelled appointments'}
              </h3>
              <p>
                {tab === 'upcoming'
                  ? 'When you book a visit, it will appear here.'
                  : 'Appointments in this section will appear here.'}
              </p>
              {tab === 'upcoming' && (
                <Link className="button button--outline" to="/doctors">
                  Browse doctors
                </Link>
              )}
            </div>
          )}
        </section>
      </section>
    </main>
  )
}
