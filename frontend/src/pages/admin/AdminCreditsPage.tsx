import { t as uiT } from '@/shared/i18n/vi'
import { adminPagesApi } from '@/shared/api/admin-pages.api';
import { useQuery } from '@tanstack/react-query';
import { Building2, Coins, Landmark, Layers3, RefreshCw, ShieldCheck } from 'lucide-react';
import { useMarketplace } from '@/features/marketplace/useMarketplace';
import { mapCreditBatch, pageOf } from '@/shared/api/phase3b';
import { Button } from '@/shared/components/Button';
import { EmptyState } from '@/shared/components/EmptyState';
import { StatCard } from '@/shared/components/StatCard';
import { StatusBadge } from '@/shared/components/StatusBadge';
import { formatDate, formatNumber, formatUsd } from '@/shared/lib/format';
import { PageIntro } from '@/pages/components/PageIntro';
import { QueryError, QueryLoading, SectionCard } from '@/pages/components/QueryState';
export function AdminCreditsPage() {
    const batchesQuery = useQuery({
        queryKey: ['admin', 'all-credit-batches'],
        queryFn: async () => pageOf(await adminPagesApi.getCreditsBatches<unknown>({ page: 0, size: 50 })).items.map(mapCreditBatch),
    });
    const marketplaceQuery = useMarketplace();
    const companiesQuery = useQuery({
        queryKey: ['admin', 'kyc-companies'],
        queryFn: async () => {
            const data = await adminPagesApi.getKycCompanyListkyccompany<unknown>();
            return Array.isArray(data) ? data : [];
        },
        retry: false,
    });
    const txnCountQuery = useQuery({
        queryKey: ['admin', 'txn-count'],
        queryFn: async () => {
            const data = await adminPagesApi.getWalletTransactionsCount<unknown>();
            if (typeof data === 'number')
                return data;
            if (data && typeof data === 'object' && 'count' in data) {
                return Number((data as {
                    count?: unknown;
                }).count ?? 0);
            }
            return Number(data ?? 0);
        },
        retry: false,
    });
    const batches = batchesQuery.data ?? [];
    const listings = marketplaceQuery.data ?? [];
    const totalIssuedCredits = batches.reduce((sum, item) => sum + item.creditsCount, 0);
    const totalListedVolume = listings.reduce((sum, item) => sum + item.availableQuantity, 0);
    const totalMarketValue = listings.reduce((sum, item) => sum + item.availableQuantity * item.pricePerCredit, 0);
    const refreshAll = () => {
        void batchesQuery.refetch();
        void marketplaceQuery.refetch();
        void companiesQuery.refetch();
        void txnCountQuery.refetch();
    };
    return (<>
      <PageIntro eyebrow={uiT("Quản trị viên")} title={uiT("Giám sát tín chỉ & Sàn giao dịch")} description={uiT("Theo dõi tổng lượng tín chỉ phát hành trên sổ đăng ký, tin niêm yết toàn sàn, doanh nghiệp KYC và chính sách phí sàn 5%.")} actions={<Button variant="outline" leftIcon={<RefreshCw className="size-4"/>} onClick={refreshAll}>{uiT("\n            Làm mới\n          ")}</Button>}/>

      <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard title={uiT("Tổng tín chỉ đã phát hành")} value={totalIssuedCredits} icon={Coins} hint={uiT("{0} lô trên sổ đăng ký", batches.length)} tone="brand"/>
        <StatCard title={uiT("Đang niêm yết trên sàn")} value={totalListedVolume} icon={Layers3} hint={uiT("{0} tin · giá trị {1}", listings.length, formatUsd(totalMarketValue))} tone="slate"/>
        <StatCard title={uiT("Doanh nghiệp đã định danh")} value={(companiesQuery.data ?? []).length} icon={Building2} hint={uiT("Hồ sơ doanh nghiệp KYC hợp lệ")} tone="slate"/>
        <StatCard title={uiT("Giao dịch ví toàn hệ thống")} value={txnCountQuery.data ?? 0} icon={Landmark} hint={uiT("Phí sàn giao dịch cố định: 5% về ví Admin")} tone="brand"/>
      </div>

      {batchesQuery.isPending ? (<QueryLoading />) : batchesQuery.isError ? (<QueryError onRetry={() => void batchesQuery.refetch()}/>) : (<div className="space-y-6">
          <SectionCard title={uiT("Sổ đăng ký lô tín chỉ đã phát hành")} description={uiT("{0} lô tín chỉ có mã serial duy nhất", batches.length)}>
            {batches.length === 0 ? (<EmptyState icon={ShieldCheck} title={uiT("Chưa có lô tín chỉ nào")} description={uiT("Lô tín chỉ xuất hiện sau khi Admin cấp phát.")}/>) : (<div className="scrollbar-thin overflow-x-auto p-5">
                <table className="w-full min-w-[780px] text-left text-sm">
                  <thead>
                    <tr className="border-b border-ink-200 text-xs uppercase tracking-wide text-ink-500">
                      <th className="pb-3 font-semibold">{uiT("Mã lô")}</th>
                      <th className="pb-3 font-semibold">{uiT("Dự án")}</th>
                      <th className="pb-3 font-semibold">{uiT("Số tín chỉ")}</th>
                      <th className="pb-3 font-semibold">{uiT("Tổng tCO₂e")}</th>
                      <th className="pb-3 font-semibold">{uiT("Niên vụ")}</th>
                      <th className="pb-3 font-semibold">{uiT("Hạn dùng")}</th>
                      <th className="pb-3 font-semibold">{uiT("Trạng thái")}</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-ink-100">
                    {batches.map((batch) => (<tr key={batch.id} className="text-ink-700">
                        <td className="py-3 font-mono text-xs font-semibold text-ink-900">
                          {batch.batchCode || `#${batch.id}`}
                        </td>
                        <td className="py-3">{batch.projectTitle || '—'}</td>
                        <td className="py-3 font-semibold text-ink-900">{formatNumber(batch.creditsCount)}</td>
                        <td className="py-3">{formatNumber(batch.totalTco2e)}</td>
                        <td className="py-3">{batch.vintageYear || '—'}</td>
                        <td className="py-3">{formatDate(batch.expiresAt)}</td>
                        <td className="py-3">
                          <StatusBadge status={batch.status} kind="credit"/>
                        </td>
                      </tr>))}
                  </tbody>
                </table>
              </div>)}
          </SectionCard>

          <SectionCard title={uiT("Tin niêm yết đang giao dịch trên sàn")} description={uiT("{0} tin đăng · Phí sàn 5% hạch toán tự động về ví Admin khi hoàn tất đơn", listings.length)}>
            {listings.length === 0 ? (<EmptyState icon={Layers3} title={uiT("Chưa có tin niêm yết")} description={uiT("Doanh nghiệp niêm yết tín chỉ sẽ hiển thị tại đây.")}/>) : (<div className="scrollbar-thin overflow-x-auto p-5">
                <table className="w-full min-w-[780px] text-left text-sm">
                  <thead>
                    <tr className="border-b border-ink-200 text-xs uppercase tracking-wide text-ink-500">
                      <th className="pb-3 font-semibold">{uiT("Mã tin")}</th>
                      <th className="pb-3 font-semibold">{uiT("Dự án")}</th>
                      <th className="pb-3 font-semibold">{uiT("Doanh nghiệp bán")}</th>
                      <th className="pb-3 font-semibold">{uiT("Còn lại / Tổng")}</th>
                      <th className="pb-3 font-semibold">{uiT("Đơn giá")}</th>
                      <th className="pb-3 font-semibold">{uiT("Phí sàn (5%)")}</th>
                      <th className="pb-3 font-semibold">{uiT("Hạn niêm yết")}</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-ink-100">
                    {listings.map((item) => (<tr key={item.listingId} className="text-ink-700">
                        <td className="py-3 font-mono text-xs font-semibold text-ink-900">#{item.listingId}</td>
                        <td className="py-3 font-medium text-ink-900">{item.projectTitle}</td>
                        <td className="py-3">{item.sellerCompanyName}</td>
                        <td className="py-3">
                          {formatNumber(item.availableQuantity)} / {formatNumber(item.quantity)}
                        </td>
                        <td className="py-3 font-semibold text-ink-900">{formatUsd(item.pricePerCredit)}</td>
                        <td className="py-3 font-mono text-xs text-brand-700">
                          {formatUsd(item.pricePerCredit * 0.05)}
                        </td>
                        <td className="py-3">{formatDate(item.expiresAt)}</td>
                      </tr>))}
                  </tbody>
                </table>
              </div>)}
          </SectionCard>
        </div>)}
    </>);
}
