import {
  useCallback,
  useEffect,
  useRef,
  useState,
} from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './authContext'
import {
  AuthApiError,
  clearAuthSession,
  createSession,
  deleteWithAccessToken,
  getEventStreamWithAccessToken,
  getRawWithAccessToken,
  getWithAccessToken,
  loadAuthSession,
  patchJsonWithAccessToken,
  postJsonWithAccessToken,
  postRawWithAccessToken,
  postWithAccessToken,
  patchNoContentWithAccessToken,
  putWithAccessToken,
  refreshAuthSession,
  revokeSession,
  saveAuthSession,
} from '../lib/authApi'
import type { AuthResponse, AuthSession } from '../lib/authApi'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(loadAuthSession)
  const [sessionNotice, setSessionNotice] = useState('')
  const sessionRef = useRef(session)
  const refreshPromiseRef = useRef<Promise<AuthSession> | null>(null)

  const updateSession = useCallback((nextSession: AuthSession | null) => {
    sessionRef.current = nextSession
    setSession(nextSession)
  }, [])

  const clearSession = useCallback(() => {
    clearAuthSession()
    updateSession(null)
  }, [updateSession])

  const refresh = useCallback((): Promise<AuthSession> => {
    const currentSession = sessionRef.current
    if (!currentSession) {
      return Promise.reject(new Error('Please sign in again to continue.'))
    }
    if (refreshPromiseRef.current) {
      return refreshPromiseRef.current
    }

    const refreshRequest = refreshAuthSession(currentSession.refreshToken)
      .then((nextSession) => {
        saveAuthSession(nextSession)
        updateSession(nextSession)
        setSessionNotice('')
        return nextSession
      })
      .catch((error: unknown) => {
        clearAuthSession()
        updateSession(null)
        setSessionNotice(
          error instanceof Error
            ? `Your session ended: ${error.message}`
            : 'Your session ended. Please sign in again.',
        )
        throw error
      })
      .finally(() => {
        refreshPromiseRef.current = null
      })

    refreshPromiseRef.current = refreshRequest
    return refreshRequest
  }, [updateSession])

  const signIn = useCallback(
    (response: AuthResponse) => {
      const nextSession = createSession(response)
      saveAuthSession(nextSession)
      updateSession(nextSession)
      setSessionNotice('')
      return nextSession
    },
    [updateSession],
  )

  const withFreshAccessToken = useCallback(
    async <T,>(request: (accessToken: string) => Promise<T>): Promise<T> => {
      let activeSession = sessionRef.current
      if (!activeSession) {
        throw new Error('Please sign in again to continue.')
      }

      if (activeSession.expiresAt <= Date.now() + 15_000) {
        activeSession = await refresh()
      }

      try {
        return await request(activeSession.accessToken)
      } catch (error) {
        if (!(error instanceof AuthApiError) || error.status !== 401) {
          throw error
        }
        const renewedSession = await refresh()
        return request(renewedSession.accessToken)
      }
    },
    [refresh],
  )

  const authenticatedPost = useCallback(
    <T,>(path: string, body: unknown) =>
      withFreshAccessToken<T>((accessToken) =>
        postWithAccessToken<T>(path, body, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedApiPost = useCallback(
    <T,>(path: string, body: unknown) =>
      withFreshAccessToken<T>((accessToken) =>
        postJsonWithAccessToken<T>(path, body, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedRawPost = useCallback(
    <T,>(path: string, body: unknown) =>
      withFreshAccessToken<T>((accessToken) =>
        postRawWithAccessToken<T>(path, body, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedGet = useCallback(
    <T,>(path: string) =>
      withFreshAccessToken<T>((accessToken) =>
        getWithAccessToken<T>(path, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedRawGet = useCallback(
    <T,>(path: string) =>
      withFreshAccessToken<T>((accessToken) =>
        getRawWithAccessToken<T>(path, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedPatch = useCallback(
    (path: string) =>
      withFreshAccessToken<void>((accessToken) =>
        patchNoContentWithAccessToken(path, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedApiPatch = useCallback(
    <T,>(path: string, body: unknown) =>
      withFreshAccessToken<T>((accessToken) =>
        patchJsonWithAccessToken<T>(path, body, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedDelete = useCallback(
    <T,>(path: string) =>
      withFreshAccessToken<T>((accessToken) =>
        deleteWithAccessToken<T>(path, accessToken),
      ),
    [withFreshAccessToken],
  )

  const authenticatedEventStream = useCallback(
    (path: string, signal?: AbortSignal) =>
      withFreshAccessToken<Response>((accessToken) =>
        getEventStreamWithAccessToken(path, accessToken, signal),
      ),
    [withFreshAccessToken],
  )

  const authenticatedPut = useCallback(
    <T,>(path: string, body: unknown) =>
      withFreshAccessToken<T>((accessToken) =>
        putWithAccessToken<T>(path, body, accessToken),
      ),
    [withFreshAccessToken],
  )

  const signOut = useCallback(async () => {
    const currentSession = sessionRef.current
    clearSession()
    if (currentSession) {
      await revokeSession(currentSession.refreshToken)
    }
  }, [clearSession])

  const signOutEverywhere = useCallback(async () => {
    await authenticatedPost<null>('/logout-all', {})
    clearSession()
  }, [authenticatedPost, clearSession])

  useEffect(() => {
    if (!session) {
      return
    }

    const refreshDelay = Math.max(
      0,
      session.expiresAt - Date.now() - 60_000,
    )
    const timer = window.setTimeout(() => {
      refresh().catch(() => undefined)
    }, refreshDelay)

    return () => window.clearTimeout(timer)
  }, [refresh, session])

  return (
    <AuthContext.Provider
      value={{
        session,
        sessionNotice,
        signIn,
        signOut,
        signOutEverywhere,
        clearSession,
        authenticatedPost,
        authenticatedApiPost,
        authenticatedApiPatch,
        authenticatedRawPost,
        authenticatedGet,
        authenticatedRawGet,
        authenticatedPatch,
        authenticatedDelete,
        authenticatedEventStream,
        authenticatedPut,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

