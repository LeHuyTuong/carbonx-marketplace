import { api } from '@/shared/api/client'
import type { AxiosRequestConfig } from 'axios'

/** Endpoint catalogue for cva screens — callers never type raw URLs. */
type GetArgs = [params?: Record<string, unknown>, config?: AxiosRequestConfig]
type BodyArgs = [data?: unknown, config?: AxiosRequestConfig]

export const cvaPagesApi = {
  getCreditsBatches: <T = unknown>(...args: GetArgs) => api.get<T>('/credits/batches', ...args),
  getKycCompanyListkyccompany: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/company/listKYCCompany', ...args),
  getKycCva: <T = unknown>(...args: GetArgs) => api.get<T>('/kyc/cva', ...args),
  getProjectApplicationsPendingCva: <T = unknown>(...args: GetArgs) => api.get<T>('/project-applications/pending-cva', ...args),
  getProjects: <T = unknown>(...args: GetArgs) => api.get<T>('/projects', ...args),
  getReportsAnalysisRulesBySelectedId: <T = unknown>(selectedId: string | number, ...args: GetArgs) => api.get<T>(`/reports/${selectedId}/analysis/rules`, ...args),
  getReportsBySelectedId: <T = unknown>(selectedId: string | number, ...args: GetArgs) => api.get<T>(`/reports/${selectedId}`, ...args),
  getReportsDetailsBySelectedId: <T = unknown>(selectedId: string | number, ...args: GetArgs) => api.get<T>(`/reports/${selectedId}/details`, ...args),
  getReportsListCvaCheck: <T = unknown>(...args: GetArgs) => api.get<T>('/reports/list-cva-check', ...args),
  postReportsAiScoreByReportId: <T = unknown>(reportId: string | number, ...args: BodyArgs) => api.post<T>(`/reports/${reportId}/ai-score`, ...args),
  postReportsAnalyzeByReportId: <T = unknown>(reportId: string | number, ...args: BodyArgs) => api.post<T>(`/reports/${reportId}/analyze`, ...args),
  postReportsVerifyByReportId: <T = unknown>(reportId: string | number, ...args: BodyArgs) => api.post<T>(`/reports/${reportId}/verify`, ...args),
  putProjectApplicationsCvaDecisionById: <T = unknown>(id: string | number, ...args: BodyArgs) => api.put<T>(`/project-applications/${id}/cva-decision`, ...args),
  putReportsVerifyByReportId: <T = unknown>(reportId: string | number, ...args: BodyArgs) => api.put<T>(`/reports/${reportId}/verify`, ...args),
}
