export type DoctorDirectoryEntry = {
  id: string
  displayName: string
  specialization: string
  qualifications: string
  experienceYears: number | null
  bio: string | null
  department: string | null
  consultationFee: number
  clinicAddress: string | null
}

export type DoctorDirectoryPage = {
  doctors: DoctorDirectoryEntry[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export type DoctorSearchFilters = {
  search: string
  specialization: string
  department: string
}

export function buildDoctorDirectoryPath(
  filters: DoctorSearchFilters,
  page: number,
): string {
  const params = new URLSearchParams({ page: String(page), size: '9' })
  if (filters.search.trim()) params.set('search', filters.search.trim())
  if (filters.specialization.trim()) {
    params.set('specialization', filters.specialization.trim())
  }
  if (filters.department.trim()) {
    params.set('department', filters.department.trim())
  }
  return `/api/v1/doctors?${params.toString()}`
}
