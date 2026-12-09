export type PatientProfile = {
  id: string
  userId: string
  firstName: string
  lastName: string
  dateOfBirth: string | null
  gender: string | null
  phoneNumber: string | null
  addressLine: string | null
  city: string | null
  state: string | null
  postalCode: string | null
  createdAt: string
  updatedAt: string
}

export type PatientProfileInput = {
  firstName: string
  lastName: string
  dateOfBirth: string | null
  gender: string | null
  phoneNumber: string | null
  addressLine: string | null
  city: string | null
  state: string | null
  postalCode: string | null
}
