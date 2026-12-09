export type PatientAppointment = {
  id: string
  patientProfileId: string
  doctorProfileId: string
  startAt: string
  endAt: string
  status: string
  consultationFee: number
  reasonForVisit: string | null
  patientNotes: string | null
  createdAt: string
}

export type AppointmentPage = {
  content: PatientAppointment[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export type DoctorAvailableSlot = {
  doctorProfileId: string
  date: string
  startAt: string
  endAt: string
  durationMinutes: number
}

export type AppointmentBookingInput = {
  doctorProfileId: string
  startAt: string
  reasonForVisit: string | null
  patientNotes: string | null
}

export function doctorAvailabilityPath(
  doctorProfileId: string,
  date: string,
): string {
  const params = new URLSearchParams({ date })
  return `/api/v1/doctors/${encodeURIComponent(doctorProfileId)}/availability?${params.toString()}`
}
