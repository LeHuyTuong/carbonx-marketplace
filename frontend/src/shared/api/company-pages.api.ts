import { api } from '@/shared/api/client'
import type { AxiosRequestConfig } from 'axios'

/** Endpoint catalogue for company screens — callers never type raw URLs. */
type GetArgs = [params?: Record<string, unknown>, config?: AxiosRequestConfig]
type BodyArgs = [data?: unknown, config?: AxiosRequestConfig]
type DeleteArgs = [config?: AxiosRequestConfig]

export const companyPagesApi = {
  deleteMarketplaceByListingId: <T = unknown>(listingId: string | number, ...args: DeleteArgs) => api.delete<T>(`/marketplace/${listingId}`, ...args),
  deleteOrdersByOrderId: <T = unknown>(orderId: string | number, ...args: DeleteArgs) => api.delete<T>(`/orders/${orderId}`, ...args),
  getKycCompany: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/company', ...args),
  getMarketplaceCompany: <T = unknown>(...args: GetArgs) => api.get<T>('/marketplace/company', ...args),
  getMyCredits: <T = unknown>(...args: GetArgs) => api.get<T>('/my/credits', ...args),
  getMyCreditsBatches: <T = unknown>(...args: GetArgs) => api.get<T>('/my/credits/batches', ...args),
  getOrders: <T = unknown>(...args: GetArgs) => api.get<T>('/orders', ...args),
  getProjectApplicationsMy: <T = unknown>(...args: GetArgs) => api.get<T>('/project-applications/my', ...args),
  getProjectsAll: <T = unknown>(...args: GetArgs) => api.get<T>('/projects/all', ...args),
  getReportsAnalysisRulesBySelectedId: <T = unknown>(selectedId: string | number, ...args: GetArgs) => api.get<T>(`/reports/${selectedId}/analysis/rules`, ...args),
  getReportsMyReports: <T = unknown>(...args: GetArgs) => api.get<T>('/reports/my-reports', ...args),
  getVehiclesCompanySummary: <T = unknown>(...args: GetArgs) => api.get<T>('/vehicles/company/summary', ...args),
  postKycCompany: <T = unknown>(...args: BodyArgs) => api.post<T>('/kyc/company', ...args),
  postMarketplace: <T = unknown>(...args: BodyArgs) => api.post<T>('/marketplace', ...args),
  postMyCreditsRetire: <T = unknown>(...args: BodyArgs) => api.post<T>('/my/credits/retire', ...args),
  postOrdersCompleteByOrderId: <T = unknown>(orderId: string | number, ...args: BodyArgs) => api.post<T>(`/orders/${orderId}/complete`, ...args),
  postProjectApplications: <T = unknown>(...args: BodyArgs) => api.post<T>('/project-applications', ...args),
  postReportsUpload: <T = unknown>(...args: BodyArgs) => api.post<T>('/reports/upload', ...args),
  putKycCompany: <T = unknown>(...args: BodyArgs) => api.put<T>('/kyc/company', ...args),
}
