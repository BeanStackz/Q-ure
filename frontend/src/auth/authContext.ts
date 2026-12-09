import { createContext } from 'react'
import type { AuthResponse, AuthSession } from '../lib/authApi'

export type AuthContextValue = {
  session: AuthSession | null
  sessionNotice: string
  signIn: (response: AuthResponse) => AuthSession
  signOut: () => Promise<void>
  signOutEverywhere: () => Promise<void>
  clearSession: () => void
  authenticatedPost: <T>(path: string, body: unknown) => Promise<T>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
