import { api } from '@/shared/api/client'
import type { AxiosRequestConfig } from 'axios'

/** Endpoint catalogue for pages screens — callers never type raw URLs. */
type GetArgs = [params?: Record<string, unknown>, config?: AxiosRequestConfig]
type BodyArgs = [data?: unknown, config?: AxiosRequestConfig]

export const pagesApi = {
  getCompaniesPayoutFormula: <T = unknown>(...args: GetArgs) => api.get<T>('/companies/payout-formula', ...args),
  getProfitSharingDistributions: <T = unknown>(...args: GetArgs) => api.get<T>('/profit-sharing/distributions', ...args),
  getReportsMyReports: <T = unknown>(...args: GetArgs) => api.get<T>('/reports/my-reports', ...args),
  postChangePassword: <T = unknown>(...args: BodyArgs) => api.post<T>('/change-password', ...args),
  postOrders: <T = unknown>(...args: BodyArgs) => api.post<T>('/orders', ...args),
  postOrdersCompleteByOrderId: <T = unknown>(orderId: string | number, ...args: BodyArgs) => api.post<T>(`/orders/${orderId}/complete`, ...args),
  postProfitSharingDistributionsRetryByDistributionId: <T = unknown>(distributionId: string | number, ...args: BodyArgs) => api.post<T>(`/profit-sharing/distributions/${distributionId}/retry`, ...args),
  postProfitSharingShare: <T = unknown>(...args: BodyArgs) => api.post<T>('/profit-sharing/share', ...args),
}
