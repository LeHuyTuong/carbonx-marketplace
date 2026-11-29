import { api } from '@/shared/api/client'
import type { AxiosRequestConfig } from 'axios'

/** Endpoint catalogue for admin screens — callers never type raw URLs. */
type GetArgs = [params?: Record<string, unknown>, config?: AxiosRequestConfig]
type BodyArgs = [data?: unknown, config?: AxiosRequestConfig]
type DeleteArgs = [config?: AxiosRequestConfig]

export const adminPagesApi = {
  deleteProjectsByProjectId: <T = unknown>(projectId: string | number, ...args: DeleteArgs) => api.delete<T>(`/projects/${projectId}`, ...args),
  getCreditsBatches: <T = unknown>(...args: GetArgs) => api.get<T>('/credits/batches', ...args),
  getCreditsPreviewBySelectedId: <T = unknown>(selectedId: string | number, ...args: GetArgs) => api.get<T>(`/credits/preview/${selectedId}`, ...args),
  getKycAdmin: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/admin', ...args),
  getKycCompanyListkyccompany: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/company/listKYCCompany', ...args),
  getKycCvaList: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/cva/list', ...args),
  getKycUserListkyc: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/user/listKYC', ...args),
  getProjectApplications: <T = unknown>(...args: GetArgs) => api.get<T>('/project-applications', ...args),
  getProjectsAll: <T = unknown>(...args: GetArgs) => api.get<T>('/projects/all', ...args),
  getReportsBySelectedId: <T = unknown>(selectedId: string | number, ...args: GetArgs) => api.get<T>(`/reports/${selectedId}`, ...args),
  getReportsList: <T = unknown>(...args: GetArgs) => api.get<T>('/reports/list', ...args),
  getTradingOrdersAll: <T = unknown>(...args: GetArgs) => api.get<T>('/trading/orders/all', ...args),
  getUsers: <T = unknown>(...args: GetArgs) => api.get<T>('/users', ...args),
  getVehiclesListPageno0Pagesize50: <T = unknown>(...args: GetArgs) => api.get<T>('/vehicles/list?pageNo=0&pageSize=50', ...args),
  getWalletTransactions: <T = unknown>(...args: GetArgs) => api.get<T>('/wallet/transactions', ...args),
  getWalletTransactionsCount: <T = unknown>(...args: GetArgs) => api.get<T>('/wallet/transactions/count', ...args),
  getWithdrawalAdmin: <T = unknown>(...args: GetArgs) => api.get<T>('/withdrawal/admin', ...args),
  postCreditsIssue: <T = unknown>(...args: BodyArgs) => api.post<T>('/credits/issue', ...args),
  postProjects: <T = unknown>(...args: BodyArgs) => api.post<T>('/projects', ...args),
  postUsers: <T = unknown>(...args: BodyArgs) => api.post<T>('/users', ...args),
  putProjectApplicationsAdminDecisionById: <T = unknown>(id: string | number, ...args: BodyArgs) => api.put<T>(`/project-applications/${id}/admin-decision`, ...args),
  putProjectsByProjectId: <T = unknown>(projectId: string | number, ...args: BodyArgs) => api.put<T>(`/projects/${projectId}`, ...args),
  putReportsApproveByReportId: <T = unknown>(reportId: string | number, ...args: BodyArgs) => api.put<T>(`/reports/${reportId}/approve`, ...args),
}
