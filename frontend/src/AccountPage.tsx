import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from './auth/useAuth'

export default function AccountPage() {
  const { session, signOut, signOutEverywhere } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [error, setError] = useState('')
  const [working, setWorking] = useState(false)
  const notice =
    typeof location.state === 'object' &&
    location.state !== null &&
    'notice' in location.state &&
    typeof location.state.notice === 'string'
      ? location.state.notice
      : ''

  useEffect(() => {
    document.title = 'Your account | Q-ure'
    return () => {
      document.title = 'Q-ure | Thoughtful care, made easier'
    }
  }, [])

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

      <section className="account-card">
        <p className="eyebrow">YOUR Q-URE ACCOUNT</p>
        <h1>Welcome back</h1>
        <p className="account-intro">
          Manage your patient details and keep your sign-in secure. Appointment
          and workspace features will be available here as they’re added.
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
    </main>
  )
}
