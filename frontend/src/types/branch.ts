export interface BranchResponse {
  id: number
  name: string
  isHeadquarters: boolean
  address: string
  phone: string
  latitude: number
  longitude: number
  isActive: boolean
  createdAt: string
  updatedAt: string
}

export interface BranchRequest {
  name: string
  isHeadquarters?: boolean
  address: string
  phone: string
  latitude: number
  longitude: number
  isActive?: boolean
}
