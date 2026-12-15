export type AuthResponse = {
  userId: string
  email: string
  role: string
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

export type AuthSession = AuthResponse & {
  expiresAt: number
  mustChangePassword: boolean
}

type ApiResponse<T> = {
  success: boolean
  message: string
  data: T
}

type PatientRegistration = {
  email: string
  password: string
}

type DoctorRegistration = PatientRegistration & {
  profile: {
    displayName: string
    specialization: string
    qualifications: string
    experienceYears: number
    bio: string
    department: string
    consultationFee: number
    clinicAddress: string
  }
}

export class AuthApiError extends Error {
  readonly status: number
  readonly code: string | null

  constructor(message: string, status: number, code: string | null = null) {
    super(message)
    this.name = 'AuthApiError'
    this.status = status
    this.code = code
  }
}

const sessionKey = 'qure.auth.session'
const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '')

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isApiResponse<T>(value: unknown): value is ApiResponse<T> {
  return (
    isRecord(value) &&
    typeof value.success === 'boolean' &&
    typeof value.message === 'string' &&
    'data' in value
  )
}

function isAuthResponse(value: unknown): value is AuthResponse {
  return (
    isRecord(value) &&
    typeof value.userId === 'string' &&
    typeof value.email === 'string' &&
    typeof value.role === 'string' &&
    typeof value.accessToken === 'string' &&
    typeof value.refreshToken === 'string' &&
    typeof value.tokenType === 'string' &&
    typeof value.expiresIn === 'number'
  )
}

function createAuthSession(response: AuthResponse): AuthSession {
  const tokenParts = response.accessToken.split('.')
  if (tokenParts.length !== 3) {
    throw new Error('Q-ure returned an invalid access token.')
  }

  let claims: unknown
  try {
    const encodedPayload = tokenParts[1].replace(/-/g, '+').replace(/_/g, '/')
    const paddedPayload = encodedPayload.padEnd(
      Math.ceil(encodedPayload.length / 4) * 4,
      '=',
    )
    claims = JSON.parse(atob(paddedPayload))
  } catch {
    throw new Error('Q-ure returned an unreadable access token.')
  }

  if (!isRecord(claims) || typeof claims.exp !== 'number') {
    throw new Error('Q-ure returned an access token without an expiry.')
  }

  return {
    ...response,
    expiresAt: claims.exp * 1000,
    mustChangePassword: claims.pwd_change_required === true,
  }
}

function getErrorMessage(payload: unknown, fallback: string): string {
  if (isRecord(payload) && typeof payload.message === 'string') {
    return payload.message
  }
  if (isRecord(payload) && typeof payload.detail === 'string') {
    return payload.detail
  }
  return fallback
}

function getErrorCode(payload: unknown): string | null {
  return isRecord(payload) && typeof payload.code === 'string'
    ? payload.code
    : null
}

async function requestJson<T>(
  path: string,
  method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE',
  body: unknown,
  accessToken?: string,
  responseFormat: 'enveloped' | 'raw' = 'enveloped',
): Promise<T> {
  let response: Response

  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      method,
      headers: {
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
        ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
      },
      ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
    })
  } catch {
    throw new Error('Unable to reach Q-ure. Check your connection and try again.')
  }

  let payload: unknown
  try {
    payload = await response.json()
  } catch {
    if (!response.ok) {
      throw new AuthApiError(
        `Request failed (${response.status}). Please try again.`,
        response.status,
      )
    }
    throw new Error('Q-ure returned an unreadable response. Please try again.')
  }

  if (!response.ok) {
    throw new AuthApiError(
      getErrorMessage(payload, `Request failed (${response.status}).`),
      response.status,
      getErrorCode(payload),
    )
  }

  if (responseFormat === 'raw') {
    return payload as T
  }

  if (!isApiResponse<T>(payload)) {
    throw new Error('Q-ure returned an unexpected response. Please try again.')
  }

  if (!payload.success) {
    throw new Error(payload.message || 'Q-ure could not complete the request.')
  }

  return payload.data
}

function postAuth<T>(path: string, body: unknown): Promise<T> {
  return requestJson<T>(`/api/v1/auth${path}`, 'POST', body)
}

function getAuthResponse(value: unknown): AuthResponse {
  if (!isAuthResponse(value)) {
    throw new Error('Q-ure returned invalid sign-in details. Please try again.')
  }
  return value
}

export async function login(
  email: string,
  password: string,
): Promise<AuthResponse> {
  return getAuthResponse(
    await postAuth<unknown>('/login', { email, password }),
  )
}

export async function refreshAuthSession(
  refreshToken: string,
): Promise<AuthSession> {
  const response = getAuthResponse(
    await postAuth<unknown>('/refresh', { refreshToken }),
  )
  return createAuthSession(response)
}

export function registerPatient(
  credentials: PatientRegistration,
): Promise<null> {
  return postAuth<null>('/register', credentials)
}

export function registerDoctor(
  registration: DoctorRegistration,
): Promise<null> {
  return postAuth<null>('/register/doctor', registration)
}

export function verifyEmail(token: string): Promise<null> {
  return postAuth<null>('/verify-email', { token })
}

export function resendVerification(email: string): Promise<null> {
  return postAuth<null>('/resend-verification', { email })
}

export function requestPasswordReset(email: string): Promise<null> {
  return postAuth<null>('/forgot-password', { email })
}

export function resetPassword(token: string, newPassword: string): Promise<null> {
  return postAuth<null>('/reset-password', { token, newPassword })
}

export function revokeSession(refreshToken: string): Promise<null> {
  return postAuth<null>('/logout', { refreshToken })
}

export function postWithAccessToken<T>(
  path: string,
  body: unknown,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(`/api/v1/auth${path}`, 'POST', body, accessToken)
}

export function postJsonWithAccessToken<T>(
  path: string,
  body: unknown,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'POST', body, accessToken)
}

export function postRawWithAccessToken<T>(
  path: string,
  body: unknown,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'POST', body, accessToken, 'raw')
}

export function getWithAccessToken<T>(
  path: string,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'GET', undefined, accessToken)
}

export function getRawWithAccessToken<T>(
  path: string,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'GET', undefined, accessToken, 'raw')
}

export async function patchNoContentWithAccessToken(
  path: string,
  accessToken: string,
): Promise<void> {
  let response: Response

  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      method: 'PATCH',
      headers: {
        Authorization: `Bearer ${accessToken}`,
      },
    })
  } catch {
    throw new Error('Unable to reach Q-ure. Check your connection and try again.')
  }

  if (!response.ok) {
    let payload: unknown
    try {
      payload = await response.json()
    } catch {
      throw new AuthApiError(
        `Request failed (${response.status}). Please try again.`,
        response.status,
      )
    }

    throw new AuthApiError(
      getErrorMessage(payload, `Request failed (${response.status}).`),
      response.status,
      getErrorCode(payload),
    )
  }

  if (response.status === 204) return

  let payload: unknown
  try {
    payload = await response.json()
  } catch {
    throw new Error('Q-ure returned an unreadable response. Please try again.')
  }

  if (!isApiResponse<null>(payload) || !payload.success || payload.data !== null) {
    throw new Error('Q-ure returned an unexpected response. Please try again.')
  }
}

export function patchJsonWithAccessToken<T>(
  path: string,
  body: unknown,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'PATCH', body, accessToken)
}

export async function getEventStreamWithAccessToken(
  path: string,
  accessToken: string,
  signal?: AbortSignal,
): Promise<Response> {
  let response: Response

  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      headers: {
        Accept: 'text/event-stream',
        Authorization: `Bearer ${accessToken}`,
      },
      signal,
    })
  } catch {
    throw new Error(
      'Unable to connect to live updates. Check your connection and try again.',
    )
  }

  if (!response.ok) {
    let payload: unknown
    try {
      payload = await response.json()
    } catch {
      payload = null
    }

    throw new AuthApiError(
      getErrorMessage(payload, `Live updates failed (${response.status}).`),
      response.status,
    )
  }

  if (
    !response.headers.get('content-type')?.includes('text/event-stream') ||
    !response.body
  ) {
    throw new Error('Q-ure returned an unexpected live updates response.')
  }

  return response
}

export function putWithAccessToken<T>(
  path: string,
  body: unknown,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'PUT', body, accessToken)
}

export function deleteWithAccessToken<T>(
  path: string,
  accessToken: string,
): Promise<T> {
  return requestJson<T>(path, 'DELETE', undefined, accessToken)
}

export function createSession(response: AuthResponse): AuthSession {
  return createAuthSession(response)
}

export function saveAuthSession(session: AuthSession): void {
  sessionStorage.setItem(sessionKey, JSON.stringify(session))
}

export function loadAuthSession(): AuthSession | null {
  const serialized = sessionStorage.getItem(sessionKey)
  if (!serialized) {
    return null
  }

  try {
    const stored: unknown = JSON.parse(serialized)
    if (!isAuthResponse(stored)) {
      sessionStorage.removeItem(sessionKey)
      return null
    }

    return createAuthSession(stored)
  } catch {
    sessionStorage.removeItem(sessionKey)
    return null
  }
}

export function clearAuthSession(): void {
  sessionStorage.removeItem(sessionKey)
}
