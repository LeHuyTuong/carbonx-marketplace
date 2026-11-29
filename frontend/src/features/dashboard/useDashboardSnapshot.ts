import { t as uiT } from '@/shared/i18n/vi'
import { dashboardApi } from '@/shared/api/dashboard.api';
import { useQuery } from '@tanstack/react-query';
import { mapActivity } from '@/shared/api/mappers';
import type { BreakdownPoint, DashboardMetric, DashboardSnapshot, TrendPoint } from '@/shared/api/types';
import { toNumber } from '@/shared/lib/format';
import { queryKeys } from '@/shared/lib/queryKeys';
import type { Role } from '@/shared/stores/auth.store';
type Raw = Record<string, unknown>;
const DASHBOARD_KEY = {
    EV_OWNER: 'ev',
    COMPANY: 'company',
    CVA: 'cva',
    ADMIN: 'admin',
} as const;
function isRaw(value: unknown): value is Raw {
    return value !== null && typeof value === 'object' && !Array.isArray(value);
}
function numberFrom(raw: unknown, keys: readonly string[], depth = 2): number | null {
    if (!isRaw(raw))
        return null;
    for (const key of keys) {
        const value = raw[key];
        if (value !== undefined && value !== null) {
            const parsed = toNumber(value, Number.NaN);
            if (Number.isFinite(parsed))
                return parsed;
        }
    }
    if (depth > 0) {
        for (const value of Object.values(raw)) {
            if (isRaw(value)) {
                const found = numberFrom(value, keys, depth - 1);
                if (found !== null)
                    return found;
            }
        }
    }
    return null;
}
function itemsFrom(raw: unknown): Raw[] {
    if (Array.isArray(raw))
        return raw.filter(isRaw);
    if (!isRaw(raw))
        return [];
    const preferred = ['items', 'rows', 'content', 'reports', 'list', 'applications', 'data'];
    for (const key of preferred) {
        const nested = itemsFrom(raw[key]);
        if (nested.length)
            return nested;
    }
    return [];
}
function countOf(raw: unknown): number | null {
    if (Array.isArray(raw))
        return raw.length;
    if (!isRaw(raw))
        return null;
    return numberFrom(raw, ['totalElements', 'totalCount', 'count', 'total']);
}
function averagePrice(listings: Raw[]): number | null {
    const prices = listings
        .map((item) => numberFrom(item, ['pricePerCredit'], 0))
        .filter((value): value is number => value !== null && value > 0);
    if (!prices.length)
        return null;
    return Math.round((prices.reduce((sum, value) => sum + value, 0) / prices.length) * 100) / 100;
}
function firstText(raw: Raw, keys: readonly string[]): string | null {
    for (const key of keys) {
        const value = raw[key];
        if (typeof value === 'string' && value)
            return value;
    }
    return null;
}
function buildTrend(sources: unknown[]): TrendPoint[] {
    const grouped = new Map<string, number>();
    for (const source of sources) {
        for (const item of itemsFrom(source)) {
            const rawDate = firstText(item, ['createdAt', 'submittedAt', 'requestedAt', 'requestDate', 'date', 'issueDate', 'issuedAt']);
            if (!rawDate)
                continue;
            const date = new Date(rawDate);
            if (Number.isNaN(date.getTime()))
                continue;
            const label = `${date.getMonth() + 1}/${String(date.getFullYear()).slice(-2)}`;
            grouped.set(label, (grouped.get(label) ?? 0) + 1);
        }
    }
    return [...grouped.entries()]
        .map(([label, value]) => ({ label, value }))
        .slice(-8);
}
function groupByKey(items: Raw[], keys: readonly string[], labelMap?: Record<string, string>): BreakdownPoint[] {
    const counts = new Map<string, number>();
    for (const item of items) {
        const rawVal = firstText(item, keys) ?? uiT("Khác");
        const label = labelMap?.[rawVal.toUpperCase()] ?? rawVal;
        counts.set(label, (counts.get(label) ?? 0) + 1);
    }
    return [...counts.entries()]
        .map(([name, value]) => ({ name, value }))
        .sort((a, b) => b.value - a.value)
        .slice(0, 5);
}
function metric(key: string, label: string, value: number | null, hint: string, unit?: string): DashboardMetric {
    return { key, label, value, hint, unit };
}
type BffRole = 'admin' | 'cva' | 'company';
const UNAVAILABLE_HINT = uiT("dữ liệu không sẵn");
interface MetricDefinition {
    label: string;
    hint: string;
    unit?: string;
}
function normalizeKey(value: unknown): string {
    if (typeof value !== 'string')
        return '';
    return value
        .normalize('NFD')
        .replace(/[̀-ͯ]/g, '')
        .toLowerCase()
        .replace(/[^a-z0-9]/g, '');
}
function aliases(keys: string[], definition: MetricDefinition): Record<string, MetricDefinition> {
    return Object.fromEntries(keys.map((key) => [key, definition]));
}
/** BFF trả key/label đa dạng; FE giữ lại nhãn tiếng Việt của từng màn. */
const METRIC_DEFINITIONS: Record<string, MetricDefinition> = {
    ...aliases(['users', 'totalusers', 'usercount', 'accounts', 'totalaccounts'], {
        label: uiT("Người dùng"), hint: uiT("Tổng tài khoản"),
    }),
    ...aliases(['withdrawals', 'pendingwithdrawals', 'pendingwithdrawalscount', 'withdrawalrequests'], {
        label: uiT("Rút tiền chờ xử lý"), hint: uiT("Yêu cầu ADMIN duyệt"),
    }),
    ...aliases(['projects', 'totalprojects', 'projectcount'], {
        label: uiT("Dự án"), hint: uiT("Tổng dự án"),
    }),
    ...aliases(['listings', 'totallistings', 'listingcount', 'marketplacelistings'], {
        label: uiT("Tin đăng"), hint: uiT("Tổng tin trên sàn"),
    }),
    ...aliases(['vehicles', 'vehiclecount', 'registeredvehicles'], {
        label: uiT("Xe điện đã đăng ký"), hint: uiT("Phương tiện của tôi"), unit: 'xe',
    }),
    ...aliases(['wallet', 'walletbalance', 'balance'], {
        label: uiT("Số dư ví"), hint: uiT("Khả dụng để mua tín chỉ"), unit: 'USD',
    }),
    ...aliases(['price', 'averageprice', 'pricepercredit'], {
        label: uiT("Giá tín chỉ TB"), hint: uiT("Tham khảo marketplace"), unit: 'USD',
    }),
    ...aliases(['formula', 'payoutformula', 'unitpricepercredit', 'payoutunitprice'], {
        label: uiT("Đơn giá chia chủ xe"), hint: uiT("Theo chính sách công ty"), unit: 'USD',
    }),
    ...aliases(['pendingreports', 'reportspending', 'pendingemissionreports', 'pendingreportcount'], {
        label: uiT("Báo cáo chờ thẩm định"), hint: uiT("Cần CVA xử lý"),
    }),
    ...aliases(['pendingapplications', 'pendingapplicationscount', 'applications'], {
        label: uiT("Đơn chờ duyệt"), hint: uiT("Đơn đăng ký dự án"),
    }),
    ...aliases(['pendingprojects', 'projectsunderreview'], {
        label: uiT("Dự án đang theo dõi"), hint: uiT("Danh mục dự án"),
    }),
    ...aliases(['issuedcredits', 'creditsissued', 'mintedcredits', 'totalmintedcredits'], {
        label: uiT("Tín chỉ đã cấp"), hint: uiT("Lũy kế hệ thống"), unit: uiT("tín chỉ"),
    }),
    ...aliases(['retiredcredits', 'totalretiredcredits'], {
        label: uiT("Tín chỉ đã triệt tiêu"), hint: uiT("Lũy kế hệ thống"), unit: uiT("tín chỉ"),
    }),
    ...aliases(['issuancequeue', 'level2issuancequeuecount', 'pendingissuance'], {
        label: uiT("Hồ sơ chờ phát hành"), hint: uiT("Duyệt cấp 2"),
    }),
    ...aliases(['outbox', 'deadletter'], {
        label: uiT("Outbox chờ xử lý"), hint: uiT("Hàng đợi sự kiện"),
    }),
    ...aliases(['orders', 'pendingorders', 'totalorders'], {
        label: uiT("Đơn hàng"), hint: uiT("Đơn trên sàn"),
    }),
    ...aliases(['gmv', 'marketplacegmv', 'totalmarketplacegmv'], {
        label: uiT("Tổng GMV sàn"), hint: uiT("Tổng giao dịch"), unit: 'USD',
    }),
    ...aliases(['platformfee', 'totalplatformfeecollected'], {
        label: uiT("Phí nền tảng"), hint: uiT("Đã thu"), unit: 'USD',
    }),
    ...aliases(['creditbatches', 'batches', 'batchcount'], {
        label: uiT("Lô tín chỉ"), hint: uiT("Số lô đã phát hành"), unit: uiT("lô"),
    }),
    ...aliases(['aiscore', 'aiprescore', 'aiscoreavailable'], {
        label: uiT("Điểm AI"), hint: uiT("Gợi ý thẩm định"),
    }),
};
const LABEL_DEFINITIONS: Record<string, MetricDefinition> = Object.fromEntries(Object.values(METRIC_DEFINITIONS).map((definition) => [normalizeKey(definition.label), definition]));
/** `degraded` có thể là tên metric hoặc tên service phụ bị lỗi. */
const WIDGET_GROUPS: Record<string, string[]> = {
    ledger: ['wallet', 'walletbalance', 'balance', 'formula', 'payoutformula', 'withdrawals', 'pendingwithdrawals', 'platformfee', 'totalplatformfeecollected', 'gmv', 'marketplacegmv'],
    mrv: ['projects', 'totalprojects', 'pendingreports', 'pendingemissionreports', 'pendingapplications', 'applications'],
    trading: ['listings', 'totallistings', 'orders', 'pendingorders'],
    registry: ['issuedcredits', 'mintedcredits', 'totalmintedcredits', 'creditbatches', 'batches', 'retiredcredits'],
    ai: ['aiscore', 'aiprescore'],
};
function degradedTargets(degraded: readonly string[]): Set<string> {
    const targets = new Set<string>();
    for (const name of degraded) {
        const normalized = normalizeKey(name);
        if (!normalized)
            continue;
        targets.add(normalized);
        for (const [group, keys] of Object.entries(WIDGET_GROUPS)) {
            if (normalized.includes(group) || group.includes(normalized)) {
                keys.forEach((key) => targets.add(key));
            }
        }
    }
    return targets;
}
function bffMetrics(raw: unknown, degraded: readonly string[]): DashboardMetric[] {
    if (!Array.isArray(raw))
        return [];
    const degradedKeys = degradedTargets(degraded);
    return raw.filter(isRaw).map((item, index) => {
        const key = typeof item.key === 'string' && item.key.trim() ? item.key.trim() : `metric-${index + 1}`;
        const normalizedKey = normalizeKey(key);
        const normalizedLabel = normalizeKey(item.label);
        const definition = METRIC_DEFINITIONS[normalizedKey] ??
            LABEL_DEFINITIONS[normalizedLabel] ??
            METRIC_DEFINITIONS[normalizedLabel];
        const normalizedDefinitionLabel = definition ? normalizeKey(definition.label) : '';
        const isDegraded = degradedKeys.has(normalizedKey) ||
            degradedKeys.has(normalizedLabel) ||
            degradedKeys.has(normalizedDefinitionLabel) ||
            (normalizedKey.length >= 3 && [...degradedKeys].some((name) => name.length >= 3 && normalizedKey.includes(name)));
        const parsed = toNumber(item.value, Number.NaN);
        const value = isDegraded || !Number.isFinite(parsed) ? null : parsed;
        const label = definition?.label ?? (typeof item.label === 'string' && item.label.trim() ? item.label.trim() : key);
        const unit = typeof item.unit === 'string' && item.unit.trim() ? item.unit.trim() : definition?.unit;
        return metric(key, label, value, isDegraded ? UNAVAILABLE_HINT : definition?.hint ?? '', unit);
    });
}
async function loadBffDashboard(role: BffRole): Promise<DashboardSnapshot> {
    // Route BFF là /api/web/**; api client có base /api/v1 nên phải override.
    const payload = await dashboardApi.getApiWebDashboardRoleByRole<unknown>(role, undefined, { baseURL: '' });
    const raw = isRaw(payload) ? payload : {};
    const degraded = Array.isArray(raw.degraded)
        ? raw.degraded.filter((name): name is string => typeof name === 'string')
        : [];
    return {
        metrics: bffMetrics(raw.metrics, degraded),
        trend: [],
        breakdown: [],
        recent: [],
    };
}
async function safeGet(fetcher: () => Promise<unknown>): Promise<unknown> {
    try {
        return await fetcher();
    }
    catch {
        return null;
    }
}
async function load(role: Role): Promise<DashboardSnapshot> {
    if (role === 'EV_OWNER') {
        const [vehicles, wallet, projects, listings] = await Promise.all([
            safeGet(() => dashboardApi.getLegacyVehicles()),
            safeGet(() => dashboardApi.getLegacyWallet()),
            safeGet(() => dashboardApi.getLegacyProjects()),
            safeGet(() => dashboardApi.getLegacyMarketplace()),
        ]);
        const vehicleItems = itemsFrom(vehicles);
        const listingItems = itemsFrom(listings);
        return {
            metrics: [
                metric('vehicles', uiT("Xe điện đã đăng ký"), vehicleItems.length, uiT("Phương tiện của tôi"), 'xe'),
                metric('wallet', uiT("Số dư ví"), numberFrom(wallet, ['balance']), uiT("Tiền nhận chia sẻ doanh thu"), 'USD'),
                metric('projects', uiT("Dự án trên sàn"), countOf(projects), uiT("Dự án đang mở")),
                metric('price', uiT("Giá tín chỉ TB"), averagePrice(listingItems), uiT("Tham khảo marketplace"), 'USD'),
            ],
            trend: buildTrend([vehicles, listings]),
            breakdown: groupByKey(vehicleItems, ['brand', 'model']),
            breakdownTitle: uiT("Phương tiện theo hãng xe"),
            breakdownDescription: uiT("Phân bổ xe điện đã đăng ký của bạn"),
            recent: vehicleItems.slice(0, 5).map((item, index) => mapActivity(item, index)),
        };
    }
    const bffRole: BffRole = role === 'ADMIN' ? 'admin' : role === 'CVA' ? 'cva' : 'company';
    return loadBffDashboard(bffRole);
}
export function useDashboardSnapshot(role: Role) {
    return useQuery({
        queryKey: queryKeys.dashboard[DASHBOARD_KEY[role]],
        queryFn: () => load(role),
    });
}
