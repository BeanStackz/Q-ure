import { useEffect, useState } from 'react'
import {
  BrowserRouter,
  Navigate,
  Outlet,
  Route,
  Routes,
  useLocation,
  useNavigate,
} from 'react-router-dom'
import AccountPage from './AccountPage'
import AppointmentBookingPage from './AppointmentBookingPage'
import AppointmentDetailsPage from './AppointmentDetailsPage'
import AuthPage from './AuthPage'
import DoctorConsultationPage from './DoctorConsultationPage'
import DoctorDirectoryPage from './DoctorDirectoryPage'
import DoctorSchedulePage from './DoctorSchedulePage'
import DoctorWorkspacePage from './DoctorWorkspacePage'
import HomePage from './HomePage'
import PatientAppointmentsPage from './PatientAppointmentsPage'
import PatientConsultationsPage from './PatientConsultationsPage'
import PatientProfilePage from './PatientProfilePage'
import { AuthProvider } from './auth/AuthProvider'
import { useAuth } from './auth/useAuth'
import { AuthApiError } from './lib/authApi'
import type { PatientProfile } from './lib/patientApi'

function ProtectedRoutes() {
  const { session, sessionNotice } = useAuth()
  const location = useLocation()

  if (!session) {
    return (
      <Navigate
        to="/login"
        replace
        state={sessionNotice ? { notice: sessionNotice } : undefined}
      />
    )
  }

  if (session.mustChangePassword && location.pathname !== '/change-password') {
    return <Navigate to="/change-password?required=1" replace />
  }

  return <Outlet />
}

function AccountRoute() {
  const { authenticatedGet, session } = useAuth()
  const role = session?.role
  const navigate = useNavigate()
  const [attempt, setAttempt] = useState(0)
  const [checking, setChecking] = useState(session?.role === 'PATIENT')
  const [error, setError] = useState('')
  const [patientProfile, setPatientProfile] = useState<PatientProfile | null>(
    null,
  )

  useEffect(() => {
    if (role !== 'PATIENT') {
      return
    }

    let active = true
    authenticatedGet<PatientProfile>('/api/v1/patients/me')
      .then((profile) => {
        if (active) {
          setPatientProfile(profile)
          setChecking(false)
        }
      })
      .catch((requestError: unknown) => {
        if (!active) return
        if (requestError instanceof AuthApiError && requestError.status === 404) {
          navigate('/onboarding/profile', { replace: true })
          return
        }
        setError(
          requestError instanceof Error
            ? requestError.message
            : 'Unable to check your patient profile.',
        )
        setChecking(false)
      })

    return () => {
      active = false
    }
  }, [attempt, authenticatedGet, navigate, role])

  if (role === 'DOCTOR') {
    return <DoctorWorkspacePage />
  }

  if (role !== 'PATIENT') {
    return <AccountPage />
  }

  if (checking) {
    return (
      <main className="account-page">
        <div className="profile-loading" role="status">
          Checking your patient profile…
        </div>
      </main>
    )
  }

  if (error) {
    return (
      <main className="account-page">
        <section className="account-card">
          <p className="form-notice form-notice--error" role="alert">
            {error}
          </p>
          <button
            className="button"
            type="button"
            onClick={() => {
              setChecking(true)
              setError('')
              setAttempt((current) => current + 1)
            }}
          >
            Try again
          </button>
        </section>
      </main>
    )
  }

  return <AccountPage patientProfile={patientProfile} />
}

function PatientProfileRoute() {
  const { session } = useAuth()
  if (session?.role !== 'PATIENT') {
    return <Navigate to="/account" replace />
  }
  return <PatientProfilePage />
}

function DoctorDirectoryRoute() {
  const { session } = useAuth()
  if (session?.role !== 'PATIENT') {
    return <Navigate to="/account" replace />
  }
  return <DoctorDirectoryPage />
}

function AppointmentBookingRoute() {
  const { session } = useAuth()
  if (session?.role !== 'PATIENT') {
    return <Navigate to="/account" replace />
  }
  return <AppointmentBookingPage />
}

function PatientAppointmentsRoute() {
  const { session } = useAuth()
  if (session?.role !== 'PATIENT') {
    return <Navigate to="/account" replace />
  }
  return <PatientAppointmentsPage />
}

function PatientConsultationsRoute() {
  const { session } = useAuth()
  if (session?.role !== 'PATIENT') {
    return <Navigate to="/account" replace />
  }
  return <PatientConsultationsPage />
}

function AppointmentDetailsRoute() {
  const { session } = useAuth()
  if (session?.role !== 'PATIENT') {
    return <Navigate to="/account" replace />
  }
  return <AppointmentDetailsPage />
}

function DoctorWorkspaceRoute() {
  const { session } = useAuth()
  if (session?.role !== 'DOCTOR') {
    return <Navigate to="/account" replace />
  }
  return <DoctorWorkspacePage />
}

function DoctorScheduleRoute() {
  const { session } = useAuth()
  if (session?.role !== 'DOCTOR') {
    return <Navigate to="/account" replace />
  }
  return <DoctorSchedulePage />
}

function DoctorConsultationRoute() {
  const { session } = useAuth()
  if (session?.role !== 'DOCTOR') {
    return <Navigate to="/account" replace />
  }
  return <DoctorConsultationPage />
}

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<AuthPage mode="login" />} />
          <Route path="/signup" element={<AuthPage mode="signup" />} />
          <Route path="/verify-email" element={<AuthPage mode="verify" />} />
          <Route path="/forgot-password" element={<AuthPage mode="forgot" />} />
          <Route path="/reset-password" element={<AuthPage mode="reset" />} />
          <Route element={<ProtectedRoutes />}>
            <Route path="/account" element={<AccountRoute />} />
            <Route
              path="/doctor/workspace"
              element={<DoctorWorkspaceRoute />}
            />
            <Route
              path="/doctor/schedule"
              element={<DoctorScheduleRoute />}
            />
            <Route
              path="/doctor/consultations/:appointmentId"
              element={<DoctorConsultationRoute />}
            />
            <Route path="/doctors" element={<DoctorDirectoryRoute />} />
            <Route
              path="/appointments/book/:doctorProfileId"
              element={<AppointmentBookingRoute />}
            />
            <Route
              path="/appointments"
              element={<PatientAppointmentsRoute />}
            />
            <Route
              path="/appointments/:appointmentId"
              element={<AppointmentDetailsRoute />}
            />
            <Route
              path="/consultations/:consultationId?"
              element={<PatientConsultationsRoute />}
            />
            <Route
              path="/onboarding/profile"
              element={<PatientProfileRoute />}
            />
            <Route
              path="/change-password"
              element={<AuthPage mode="password-change" />}
            />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
