import { api } from '@/shared/api/client'
import type { AxiosRequestConfig } from 'axios'

/** Endpoint catalogue for dashboard screens — callers never type raw URLs. */
type GetArgs = [params?: Record<string, unknown>, config?: AxiosRequestConfig]

export const dashboardApi = {
  getApiWebDashboardRoleByRole: <T = unknown>(role: string | number, ...args: GetArgs) => api.get<T>(`/api/web/dashboard/${role}`, ...args),
  getLegacyVehicles: <T = unknown>(...args: GetArgs) => api.get<T>('/vehicles', ...args),
  // Legacy per-service fallback for the EV_OWNER dashboard before the BFF rollout.
  getLegacyWallet: <T = unknown>(...args: GetArgs) => api.get<T>('/wallet', ...args),
  getLegacyProjects: <T = unknown>(...args: GetArgs) => api.get<T>('/projects', ...args),
  getLegacyMarketplace: <T = unknown>(...args: GetArgs) => api.get<T>('/marketplace', ...args),
}
