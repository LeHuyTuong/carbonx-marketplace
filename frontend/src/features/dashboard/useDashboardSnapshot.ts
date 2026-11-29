import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/client'
import { mapActivity } from '@/shared/api/mappers'
import type { BreakdownPoint, DashboardMetric, DashboardSnapshot, TrendPoint } from '@/shared/api/types'
import { toNumber } from '@/shared/lib/format'
import { queryKeys } from '@/shared/lib/queryKeys'
import type { Role } from '@/shared/stores/auth.store'

type Raw = Record<string, unknown>

const DASHBOARD_KEY = {
  EV_OWNER: 'ev',
  COMPANY: 'company',
  CVA: 'cva',
  ADMIN: 'admin',
} as const

function isRaw(value: unknown): value is Raw {
  return value !== null && typeof value === 'object' && !Array.isArray(value)
}

function numberFrom(raw: unknown, keys: readonly string[], depth = 2): number | null {
  if (!isRaw(raw)) return null
  for (const key of keys) {
    const value = raw[key]
    if (value !== undefined && value !== null) {
      const parsed = toNumber(value, Number.NaN)
      if (Number.isFinite(parsed)) return parsed
    }
  }
  if (depth > 0) {
    for (const value of Object.values(raw)) {
      if (isRaw(value)) {
        const found = numberFrom(value, keys, depth - 1)
        if (found !== null) return found
      }
    }
  }
  return null
}

function itemsFrom(raw: unknown): Raw[] {
  if (Array.isArray(raw)) return raw.filter(isRaw)
  if (!isRaw(raw)) return []
  const preferred = ['items', 'rows', 'content', 'reports', 'list', 'applications', 'data']
  for (const key of preferred) {
    const nested = itemsFrom(raw[key])
    if (nested.length) return nested
  }
  return []
}

function countOf(raw: unknown): number | null {
  if (Array.isArray(raw)) return raw.length
  if (!isRaw(raw)) return null
  return numberFrom(raw, ['totalElements', 'totalCount', 'count', 'total'])
}

function averagePrice(listings: Raw[]): number | null {
  const prices = listings
    .map((item) => numberFrom(item, ['pricePerCredit'], 0))
    .filter((value): value is number => value !== null && value > 0)
  if (!prices.length) return null
  return Math.round((prices.reduce((sum, value) => sum + value, 0) / prices.length) * 100) / 100
}

function firstText(raw: Raw, keys: readonly string[]): string | null {
  for (const key of keys) {
    const value = raw[key]
    if (typeof value === 'string' && value) return value
  }
  return null
}

function buildTrend(sources: unknown[]): TrendPoint[] {
  const grouped = new Map<string, number>()
  for (const source of sources) {
    for (const item of itemsFrom(source)) {
      const rawDate = firstText(item, ['createdAt', 'submittedAt', 'requestedAt', 'requestDate', 'date', 'issueDate', 'issuedAt'])
      if (!rawDate) continue
      const date = new Date(rawDate)
      if (Number.isNaN(date.getTime())) continue
      const label = `${date.getMonth() + 1}/${String(date.getFullYear()).slice(-2)}`
      grouped.set(label, (grouped.get(label) ?? 0) + 1)
    }
  }
  return [...grouped.entries()]
    .map(([label, value]) => ({ label, value }))
    .slice(-8)
}

function groupByKey(items: Raw[], keys: readonly string[], labelMap?: Record<string, string>): BreakdownPoint[] {
  const counts = new Map<string, number>()
  for (const item of items) {
    const rawVal = firstText(item, keys) ?? 'Khác'
    const label = labelMap?.[rawVal.toUpperCase()] ?? rawVal
    counts.set(label, (counts.get(label) ?? 0) + 1)
  }
  return [...counts.entries()]
    .map(([name, value]) => ({ name, value }))
    .sort((a, b) => b.value - a.value)
    .slice(0, 5)
}

function metric(
  key: string,
  label: string,
  value: number | null,
  hint: string,
  unit?: string,
): DashboardMetric {
  return { key, label, value, hint, unit }
}

type BffRole = 'admin' | 'cva' | 'company'

const UNAVAILABLE_HINT = 'dữ liệu không sẵn'

interface MetricDefinition {
  label: string
  hint: string
  unit?: string
}

function normalizeKey(value: unknown): string {
  if (typeof value !== 'string') return ''
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]/g, '')
}

function aliases(keys: string[], definition: MetricDefinition): Record<string, MetricDefinition> {
  return Object.fromEntries(keys.map((key) => [key, definition]))
}

/** BFF trả key/label đa dạng; FE giữ lại nhãn tiếng Việt của từng màn. */
const METRIC_DEFINITIONS: Record<string, MetricDefinition> = {
  ...aliases(['users', 'totalusers', 'usercount', 'accounts', 'totalaccounts'], {
    label: 'Người dùng', hint: 'Tổng tài khoản',
  }),
  ...aliases(['withdrawals', 'pendingwithdrawals', 'pendingwithdrawalscount', 'withdrawalrequests'], {
    label: 'Rút tiền chờ xử lý', hint: 'Yêu cầu ADMIN duyệt',
  }),
  ...aliases(['projects', 'totalprojects', 'projectcount'], {
    label: 'Dự án', hint: 'Tổng dự án',
  }),
  ...aliases(['listings', 'totallistings', 'listingcount', 'marketplacelistings'], {
    label: 'Tin đăng', hint: 'Tổng tin trên sàn',
  }),
  ...aliases(['vehicles', 'vehiclecount', 'registeredvehicles'], {
    label: 'Xe điện đã đăng ký', hint: 'Phương tiện của tôi', unit: 'xe',
  }),
  ...aliases(['wallet', 'walletbalance', 'balance'], {
    label: 'Số dư ví', hint: 'Khả dụng để mua tín chỉ', unit: 'USD',
  }),
  ...aliases(['price', 'averageprice', 'pricepercredit'], {
    label: 'Giá tín chỉ TB', hint: 'Tham khảo marketplace', unit: 'USD',
  }),
  ...aliases(['formula', 'payoutformula', 'unitpricepercredit', 'payoutunitprice'], {
    label: 'Đơn giá chia chủ xe', hint: 'Theo chính sách công ty', unit: 'USD',
  }),
  ...aliases(['pendingreports', 'reportspending', 'pendingemissionreports', 'pendingreportcount'], {
    label: 'Báo cáo chờ thẩm định', hint: 'Cần CVA xử lý',
  }),
  ...aliases(['pendingapplications', 'pendingapplicationscount', 'applications'], {
    label: 'Đơn chờ duyệt', hint: 'Đơn đăng ký dự án',
  }),
  ...aliases(['pendingprojects', 'projectsunderreview'], {
    label: 'Dự án đang theo dõi', hint: 'Danh mục dự án',
  }),
  ...aliases(['issuedcredits', 'creditsissued', 'mintedcredits', 'totalmintedcredits'], {
    label: 'Tín chỉ đã cấp', hint: 'Lũy kế hệ thống', unit: 'tín chỉ',
  }),
  ...aliases(['retiredcredits', 'totalretiredcredits'], {
    label: 'Tín chỉ đã triệt tiêu', hint: 'Lũy kế hệ thống', unit: 'tín chỉ',
  }),
  ...aliases(['issuancequeue', 'level2issuancequeuecount', 'pendingissuance'], {
    label: 'Hồ sơ chờ phát hành', hint: 'Duyệt cấp 2',
  }),
  ...aliases(['outbox', 'deadletter'], {
    label: 'Outbox chờ xử lý', hint: 'Hàng đợi sự kiện',
  }),
  ...aliases(['orders', 'pendingorders', 'totalorders'], {
    label: 'Đơn hàng', hint: 'Đơn trên sàn',
  }),
  ...aliases(['gmv', 'marketplacegmv', 'totalmarketplacegmv'], {
    label: 'Tổng GMV sàn', hint: 'Tổng giao dịch', unit: 'USD',
  }),
  ...aliases(['platformfee', 'totalplatformfeecollected'], {
    label: 'Phí nền tảng', hint: 'Đã thu', unit: 'USD',
  }),
  ...aliases(['creditbatches', 'batches', 'batchcount'], {
    label: 'Lô tín chỉ', hint: 'Số lô đã phát hành', unit: 'lô',
  }),
  ...aliases(['aiscore', 'aiprescore', 'aiscoreavailable'], {
    label: 'Điểm AI', hint: 'Gợi ý thẩm định',
  }),
}

const LABEL_DEFINITIONS: Record<string, MetricDefinition> = Object.fromEntries(
  Object.values(METRIC_DEFINITIONS).map((definition) => [normalizeKey(definition.label), definition]),
)

/** `degraded` có thể là tên metric hoặc tên service phụ bị lỗi. */
const WIDGET_GROUPS: Record<string, string[]> = {
  ledger: ['wallet', 'walletbalance', 'balance', 'formula', 'payoutformula', 'withdrawals', 'pendingwithdrawals', 'platformfee', 'totalplatformfeecollected', 'gmv', 'marketplacegmv'],
  mrv: ['projects', 'totalprojects', 'pendingreports', 'pendingemissionreports', 'pendingapplications', 'applications'],
  trading: ['listings', 'totallistings', 'orders', 'pendingorders'],
  registry: ['issuedcredits', 'mintedcredits', 'totalmintedcredits', 'creditbatches', 'batches', 'retiredcredits'],
  ai: ['aiscore', 'aiprescore'],
}

function degradedTargets(degraded: readonly string[]): Set<string> {
  const targets = new Set<string>()
  for (const name of degraded) {
    const normalized = normalizeKey(name)
    if (!normalized) continue
    targets.add(normalized)
    for (const [group, keys] of Object.entries(WIDGET_GROUPS)) {
      if (normalized.includes(group) || group.includes(normalized)) {
        keys.forEach((key) => targets.add(key))
      }
    }
  }
  return targets
}

function bffMetrics(raw: unknown, degraded: readonly string[]): DashboardMetric[] {
  if (!Array.isArray(raw)) return []
  const degradedKeys = degradedTargets(degraded)
  return raw.filter(isRaw).map((item, index) => {
    const key = typeof item.key === 'string' && item.key.trim() ? item.key.trim() : `metric-${index + 1}`
    const normalizedKey = normalizeKey(key)
    const normalizedLabel = normalizeKey(item.label)
    const definition =
      METRIC_DEFINITIONS[normalizedKey] ??
      LABEL_DEFINITIONS[normalizedLabel] ??
      METRIC_DEFINITIONS[normalizedLabel]
    const normalizedDefinitionLabel = definition ? normalizeKey(definition.label) : ''
    const isDegraded =
      degradedKeys.has(normalizedKey) ||
      degradedKeys.has(normalizedLabel) ||
      degradedKeys.has(normalizedDefinitionLabel) ||
      (normalizedKey.length >= 3 && [...degradedKeys].some((name) => name.length >= 3 && normalizedKey.includes(name)))

    const parsed = toNumber(item.value, Number.NaN)
    const value = isDegraded || !Number.isFinite(parsed) ? null : parsed
    const label = definition?.label ?? (typeof item.label === 'string' && item.label.trim() ? item.label.trim() : key)
    const unit = typeof item.unit === 'string' && item.unit.trim() ? item.unit.trim() : definition?.unit
    return metric(key, label, value, isDegraded ? UNAVAILABLE_HINT : definition?.hint ?? '', unit)
  })
}

async function loadBffDashboard(role: BffRole): Promise<DashboardSnapshot> {
  // Route BFF là /api/web/**; api client có base /api/v1 nên phải override.
  const payload = await api.get<unknown>(`/api/web/dashboard/${role}`, undefined, { baseURL: '' })
  const raw = isRaw(payload) ? payload : {}
  const degraded = Array.isArray(raw.degraded)
    ? raw.degraded.filter((name): name is string => typeof name === 'string')
    : []
  return {
    metrics: bffMetrics(raw.metrics, degraded),
    trend: [],
    breakdown: [],
    recent: [],
  }
}

async function safeGet(url: string, config?: { baseURL?: string }): Promise<unknown> {
  try {
    return await api.get<unknown>(url, undefined, config)
  } catch {
    return null
  }
}

async function load(role: Role): Promise<DashboardSnapshot> {
  if (role === 'EV_OWNER') {
    const [vehicles, wallet, projects, listings] = await Promise.all([
      safeGet('/vehicles'),
      safeGet('/wallet'),
      safeGet('/projects'),
      safeGet('/marketplace'),
    ])
    const vehicleItems = itemsFrom(vehicles)
    const listingItems = itemsFrom(listings)
    return {
      metrics: [
        metric('vehicles', 'Xe điện đã đăng ký', vehicleItems.length, 'Phương tiện của tôi', 'xe'),
        metric('wallet', 'Số dư ví', numberFrom(wallet, ['balance']), 'Tiền nhận chia sẻ doanh thu', 'USD'),
        metric('projects', 'Dự án trên sàn', countOf(projects), 'Dự án đang mở'),
        metric('price', 'Giá tín chỉ TB', averagePrice(listingItems), 'Tham khảo marketplace', 'USD'),
      ],
      trend: buildTrend([vehicles, listings]),
      breakdown: groupByKey(vehicleItems, ['brand', 'model']),
      breakdownTitle: 'Phương tiện theo hãng xe',
      breakdownDescription: 'Phân bổ xe điện đã đăng ký của bạn',
      recent: vehicleItems.slice(0, 5).map((item, index) => mapActivity(item, index)),
    }
  }

  const bffRole: BffRole = role === 'ADMIN' ? 'admin' : role === 'CVA' ? 'cva' : 'company'
  return loadBffDashboard(bffRole)
}

export function useDashboardSnapshot(role: Role) {
  return useQuery({
    queryKey: queryKeys.dashboard[DASHBOARD_KEY[role]],
    queryFn: () => load(role),
  })
}
