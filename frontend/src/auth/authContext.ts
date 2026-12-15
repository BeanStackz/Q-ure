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
  authenticatedApiPost: <T>(path: string, body: unknown) => Promise<T>
  authenticatedApiPatch: <T>(path: string, body: unknown) => Promise<T>
  authenticatedRawPost: <T>(path: string, body: unknown) => Promise<T>
  authenticatedGet: <T>(path: string) => Promise<T>
  authenticatedRawGet: <T>(path: string) => Promise<T>
  authenticatedPatch: (path: string) => Promise<void>
  authenticatedDelete: <T>(path: string) => Promise<T>
  authenticatedEventStream: (
    path: string,
    signal?: AbortSignal,
  ) => Promise<Response>
  authenticatedPut: <T>(path: string, body: unknown) => Promise<T>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
