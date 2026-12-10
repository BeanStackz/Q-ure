import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import {
  isPatientConsultationDetail,
  isPatientConsultationHistoryPage,
  type PatientConsultationDetail,
  type PatientConsultationHistoryPage,
} from './lib/patientApi'

const pageSize = 20

function formatDate(value: string | null): string {
  if (!value) return 'Date unavailable'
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

function ConsultationHeader() {
  return (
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
  )
}

function ConsultationDetails({
  consultation,
}: {
  consultation: PatientConsultationDetail
}) {
  const prescription = consultation.prescription

  return (
    <article className="appointment-details-card patient-consultation-details">
      <p className="eyebrow">COMPLETED VISIT</p>
      <div className="appointment-details-heading">
        <div>
          <h1>Visit with {consultation.doctorName}</h1>
          <p>
            {consultation.doctorSpecialization} ·{' '}
            {formatDate(consultation.completedAt || consultation.startedAt)}
          </p>
        </div>
        <span className="appointment-status appointment-status--completed">
          Completed
        </span>
      </div>

      <section className="patient-prescription" aria-labelledby="prescription-title">
        <div className="patient-prescription-heading">
          <div>
            <p className="eyebrow">YOUR TREATMENT</p>
            <h2 id="prescription-title">Prescription</h2>
          </div>
          {prescription && (
            <span className="appointment-status appointment-status--completed">
              Finalized
            </span>
          )}
        </div>

        {prescription ? (
          <>
            <p className="patient-prescription-date">
              Prescribed {formatDate(prescription.finalizedAt)}
            </p>
            <ul className="patient-prescription-list">
              {prescription.items.map((item) => (
                <li key={item.id}>
                  <div className="patient-prescription-item-heading">
                    <h3>{item.medicineName}</h3>
                    <span>{item.strength}</span>
                  </div>
                  <dl>
                    <div>
                      <dt>Dosage</dt>
                      <dd>{item.dosage}</dd>
                    </div>
                    <div>
                      <dt>Route</dt>
                      <dd>{item.route}</dd>
                    </div>
                    <div>
                      <dt>Frequency</dt>
                      <dd>{item.frequency}</dd>
                    </div>
                    <div>
                      <dt>Duration</dt>
                      <dd>
                        {item.durationDays}{' '}
                        {item.durationDays === 1 ? 'day' : 'days'}
                      </dd>
                    </div>
                    <div>
                      <dt>Quantity</dt>
                      <dd>{item.quantity}</dd>
                    </div>
                  </dl>
                  {item.instructions && (
                    <p className="patient-prescription-instructions">
                      <strong>Instructions:</strong> {item.instructions}
                    </p>
                  )}
                </li>
              ))}
            </ul>
          </>
        ) : (
          <p className="appointments-state patient-prescription-empty">
            There is no finalized prescription for this visit.
          </p>
        )}
      </section>
    </article>
  )
}

export default function PatientConsultationsPage() {
  const { consultationId } = useParams()
  const { authenticatedGet, session } = useAuth()
  const [page, setPage] = useState(0)
  const [history, setHistory] = useState<PatientConsultationHistoryPage | null>(
    null,
  )
  const [consultation, setConsultation] =
    useState<PatientConsultationDetail | null>(null)
  const [attempt, setAttempt] = useState(0)
  const [requestState, setRequestState] = useState<{
    key: string
    error: string
  } | null>(null)

  useEffect(() => {
    document.title = consultationId
      ? 'Visit details | Q-ure'
      : 'Visit history | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [consultationId])

  const isDetailsPage = Boolean(consultationId)
  const path = consultationId
    ? `/api/v1/patients/me/consultations/${encodeURIComponent(consultationId)}`
    : `/api/v1/patients/me/consultations?page=${page}&size=${pageSize}`
  const requestKey = `${path}:${attempt}`
  const loading = requestState?.key !== requestKey
  const error = requestState?.key === requestKey ? requestState.error : ''

  useEffect(() => {
    if (session?.role !== 'PATIENT') return

    let active = true
    authenticatedGet<unknown>(path)
      .then((response) => {
        if (consultationId) {
          if (!isPatientConsultationDetail(response)) {
            throw new Error('Q-ure returned unexpected visit details.')
          }
          if (active) setConsultation(response)
        } else {
          if (!isPatientConsultationHistoryPage(response)) {
            throw new Error('Q-ure returned unexpected visit history.')
          }
          if (active) setHistory(response)
        }
        if (active) setRequestState({ key: requestKey, error: '' })
      })
      .catch((requestError: unknown) => {
        if (!active) return
        setRequestState({
          key: requestKey,
          error:
            requestError instanceof Error
              ? requestError.message
              : 'Unable to load your visit records.',
        })
      })

    return () => {
      active = false
    }
  }, [
    authenticatedGet,
    consultationId,
    page,
    path,
    requestKey,
    session?.role,
  ])

  if (!session || session.role !== 'PATIENT') return null

  function retry() {
    setAttempt((current) => current + 1)
  }

  return (
    <main className="appointments-page">
      <ConsultationHeader />
      <section
        className={
          isDetailsPage ? 'appointment-details-content' : 'appointments-content'
        }
      >
        {isDetailsPage ? (
          <Link className="booking-back-link" to="/consultations">
            ← Back to visit history
          </Link>
        ) : (
          <Link className="booking-back-link" to="/appointments">
            ← Back to appointments
          </Link>
        )}

        {isDetailsPage ? (
          loading ? (
            <p className="appointments-state" role="status">
              Loading visit details…
            </p>
          ) : error ? (
            <div className="appointments-error">
              <p className="form-notice form-notice--error" role="alert">
                {error}
              </p>
              <button
                className="button button--outline"
                type="button"
                onClick={retry}
              >
                Try again
              </button>
            </div>
          ) : consultation ? (
            <ConsultationDetails consultation={consultation} />
          ) : null
        ) : (
          <>
            <div className="appointments-page-heading">
              <div>
                <p className="eyebrow">YOUR CARE, IN ONE PLACE</p>
                <h1>Visit history</h1>
                <p>Review completed visits and any finalized prescriptions.</p>
              </div>
            </div>

            <section className="appointments-list-panel">
              <div className="appointments-list-heading">
                <div>
                  <h2>Completed visits</h2>
                  <p>
                    {loading
                      ? 'Loading visit history…'
                      : `${history?.totalElements ?? 0} ${
                          history?.totalElements === 1 ? 'visit' : 'visits'
                        }`}
                  </p>
                </div>
                {history && history.totalPages > 1 && (
                  <span>
                    Page {history.page + 1} of {history.totalPages}
                  </span>
                )}
              </div>

              {loading ? (
                <p className="appointments-state" role="status">
                  Loading your completed visits…
                </p>
              ) : error ? (
                <div className="appointments-error">
                  <p className="form-notice form-notice--error" role="alert">
                    {error}
                  </p>
                  <button
                    className="button button--outline"
                    type="button"
                    onClick={retry}
                  >
                    Try again
                  </button>
                </div>
              ) : history?.content.length ? (
                <>
                  <div className="managed-appointment-list">
                    {history.content.map((visit) => (
                      <article
                        className="managed-appointment-row"
                        key={visit.consultationId}
                      >
                        <div className="managed-appointment-date">
                          <strong>{formatDate(visit.completedAt)}</strong>
                          <span>Completed visit</span>
                        </div>
                        <div className="managed-appointment-summary">
                          <strong>{visit.doctorName}</strong>
                          <span>{visit.doctorSpecialization}</span>
                        </div>
                        <Link
                          className="managed-appointment-link"
                          to={`/consultations/${encodeURIComponent(visit.consultationId)}`}
                        >
                          View visit and prescription
                        </Link>
                      </article>
                    ))}
                  </div>
                  {history.totalPages > 1 && (
                    <nav
                      className="appointments-pagination"
                      aria-label="Visit history pages"
                    >
                      <button
                        className="button button--outline"
                        type="button"
                        disabled={history.first || loading}
                        onClick={() => setPage((current) => current - 1)}
                      >
                        Previous
                      </button>
                      <span>
                        Page {history.page + 1} of {history.totalPages}
                      </span>
                      <button
                        className="button button--outline"
                        type="button"
                        disabled={history.last || loading}
                        onClick={() => setPage((current) => current + 1)}
                      >
                        Next
                      </button>
                    </nav>
                  )}
                </>
              ) : (
                <div className="appointments-empty">
                  <h3>No completed visits yet</h3>
                  <p>Your completed consultations will appear here.</p>
                </div>
              )}
            </section>
          </>
        )}
      </section>
    </main>
  )
}
