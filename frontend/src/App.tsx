import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import AccountPage from './AccountPage'
import AuthPage from './AuthPage'
import HomePage from './HomePage'
import { AuthProvider } from './auth/AuthProvider'
import { useAuth } from './auth/useAuth'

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
            <Route path="/account" element={<AccountPage />} />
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
