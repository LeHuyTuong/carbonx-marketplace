import { api } from '@/shared/api/client'
import type { AxiosRequestConfig } from 'axios'

/** Endpoint catalogue for ev screens — callers never type raw URLs. */
type GetArgs = [params?: Record<string, unknown>, config?: AxiosRequestConfig]
type BodyArgs = [data?: unknown, config?: AxiosRequestConfig]
type DeleteArgs = [config?: AxiosRequestConfig]

export const evPagesApi = {
  deleteVehiclesByVehicleId: <T = unknown>(vehicleId: string | number, ...args: DeleteArgs) => api.delete<T>(`/vehicles/${vehicleId}`, ...args),
  getKycUser: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/user', ...args),
  getMarketplace: <T = unknown>(...args: GetArgs) => api.get<T>('/marketplace', ...args),
  getUsersCompanies: <T = unknown>(...args: GetArgs) => api.get<T>('/users/companies', ...args),
  getVehicles: <T = unknown>(...args: GetArgs) => api.get<T>('/vehicles', ...args),
  postKycUser: <T = unknown>(...args: BodyArgs) => api.post<T>('/kyc/user', ...args),
  postVehicles: <T = unknown>(...args: BodyArgs) => api.post<T>('/vehicles', ...args),
  putKycUser: <T = unknown>(...args: BodyArgs) => api.put<T>('/kyc/user', ...args),
  putVehiclesByVehicleId: <T = unknown>(vehicleId: string | number, ...args: BodyArgs) => api.put<T>(`/vehicles/${vehicleId}`, ...args),
}
