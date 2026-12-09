import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import {
  buildDoctorDirectoryPath,
  type DoctorDirectoryEntry,
  type DoctorDirectoryPage as DoctorDirectoryResult,
  type DoctorSearchFilters,
} from './lib/doctorApi'

const emptyFilters: DoctorSearchFilters = {
  search: '',
  specialization: '',
  department: '',
}

function initials(name: string): string {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? '')
    .join('')
}

function DoctorCard({ doctor }: { doctor: DoctorDirectoryEntry }) {
  return (
    <article className="doctor-directory-card">
      <div className="doctor-card-heading">
        <div className="doctor-avatar doctor-directory-avatar" aria-hidden="true">
          {initials(doctor.displayName)}
        </div>
        <div className="doctor-card-identity">
          <h2>{doctor.displayName}</h2>
          <p>{doctor.specialization}</p>
        </div>
      </div>

      <div className="doctor-card-tags">
        {doctor.department && <span>{doctor.department}</span>}
        {doctor.experienceYears !== null && (
          <span>
            {doctor.experienceYears}{' '}
            {doctor.experienceYears === 1 ? 'year' : 'years'} experience
          </span>
        )}
      </div>

      <p className="doctor-card-qualifications">{doctor.qualifications}</p>
      {doctor.bio && <p className="doctor-card-bio">{doctor.bio}</p>}

      <div className="doctor-card-footer">
        {doctor.clinicAddress && (
          <p className="doctor-card-address">{doctor.clinicAddress}</p>
        )}
        <p className="doctor-card-fee">
          <span>Consultation</span>
          <strong>{doctor.consultationFee.toLocaleString()}</strong>
        </p>
        <Link
          className="button doctor-book-link"
          to={`/appointments/book/${encodeURIComponent(doctor.id)}`}
          state={{ doctor }}
        >
          Choose this doctor
        </Link>
      </div>
    </article>
  )
}

export default function DoctorDirectoryPage() {
  const { authenticatedGet, session, signOut } = useAuth()
  const navigate = useNavigate()
  const [inputs, setInputs] = useState(emptyFilters)
  const [filters, setFilters] = useState(emptyFilters)
  const [result, setResult] = useState<DoctorDirectoryResult | null>(null)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    document.title = 'Find a doctor | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

  useEffect(() => {
    let active = true
    authenticatedGet<DoctorDirectoryResult>(
      buildDoctorDirectoryPath(filters, page),
    )
      .then((directory) => {
        if (!active) return
        setResult(directory)
      })
      .catch((requestError: unknown) => {
        if (!active) return
        setError(
          requestError instanceof Error
            ? requestError.message
            : 'Unable to load doctors. Please try again.',
        )
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [attempt, authenticatedGet, filters, page])

  if (!session || session.role !== 'PATIENT') {
    return null
  }

  function updateInput(field: keyof DoctorSearchFilters, value: string) {
    setInputs((current) => ({ ...current, [field]: value }))
  }

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setLoading(true)
    setError('')
    setPage(0)
    setFilters({
      search: inputs.search,
      specialization: inputs.specialization,
      department: inputs.department,
    })
  }

  function handlePageChange(nextPage: number) {
    setLoading(true)
    setError('')
    setPage(nextPage)
  }

  async function handleSignOut() {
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
    }
  }

  const totalPages = result?.totalPages ?? 0

  return (
    <main className="directory-page">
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
        <div className="directory-header-actions">
          <Link className="profile-account-link" to="/account">
            Dashboard
          </Link>
          <button
            className="account-signout"
            type="button"
            onClick={handleSignOut}
          >
            Sign out
          </button>
        </div>
      </header>

      <section className="directory-content">
        <div className="directory-intro">
          <p className="eyebrow">PERSONALIZED CARE STARTS HERE</p>
          <h1>Find the right doctor for you.</h1>
          <p>
            Search approved Q-ure providers by name, specialty, or department.
            Compare their experience, clinic, and consultation fee.
          </p>
        </div>

        <form className="doctor-search-form" onSubmit={handleSearch}>
          <label className="doctor-search-field" htmlFor="doctor-search">
            <span>Doctor or specialty</span>
            <input
              id="doctor-search"
              name="search"
              value={inputs.search}
              onChange={(event) => updateInput('search', event.target.value)}
              placeholder="Name, specialty, or department"
              autoComplete="off"
            />
          </label>
          <label className="doctor-search-field" htmlFor="doctor-specialization">
            <span>Specialization</span>
            <input
              id="doctor-specialization"
              name="specialization"
              value={inputs.specialization}
              onChange={(event) =>
                updateInput('specialization', event.target.value)
              }
              placeholder="e.g. Cardiology"
            />
          </label>
          <label className="doctor-search-field" htmlFor="doctor-department">
            <span>Department</span>
            <input
              id="doctor-department"
              name="department"
              value={inputs.department}
              onChange={(event) => updateInput('department', event.target.value)}
              placeholder="e.g. Internal medicine"
            />
          </label>
          <button className="auth-submit doctor-search-submit" type="submit">
            Search doctors
          </button>
        </form>

        <section className="doctor-results" aria-labelledby="doctor-results-title">
          <div className="doctor-results-heading">
            <div>
              <h2 id="doctor-results-title">Available doctors</h2>
              <p>
                {loading
                  ? 'Finding care providers…'
                  : `${result?.totalElements ?? 0} ${
                      result?.totalElements === 1 ? 'doctor' : 'doctors'
                    } found`}
              </p>
            </div>
            {result && result.totalElements > 0 && (
              <span className="directory-page-count">
                Page {result.page + 1} of {Math.max(result.totalPages, 1)}
              </span>
            )}
          </div>

          {loading ? (
            <div className="directory-message" role="status">
              Loading doctors…
            </div>
          ) : error ? (
            <div className="directory-error">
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
          ) : result?.doctors.length ? (
            <>
              <div className="doctor-directory-grid">
                {result.doctors.map((doctor) => (
                  <DoctorCard doctor={doctor} key={doctor.id} />
                ))}
              </div>
              {totalPages > 1 && (
                <nav className="directory-pagination" aria-label="Doctor pages">
                  <button
                    className="button button--outline"
                    type="button"
                    disabled={result.first || loading}
                    onClick={() => handlePageChange(page - 1)}
                  >
                    Previous
                  </button>
                  <span>
                    Page {result.page + 1} of {totalPages}
                  </span>
                  <button
                    className="button button--outline"
                    type="button"
                    disabled={result.last || loading}
                    onClick={() => handlePageChange(page + 1)}
                  >
                    Next
                  </button>
                </nav>
              )}
            </>
          ) : (
            <div className="directory-empty">
              <h3>No matching doctors found</h3>
              <p>Try a different name, specialty, or department.</p>
            </div>
          )}
        </section>
      </section>
    </main>
  )
}
