import { t as uiT } from '@/shared/i18n/vi'
import { companyPagesApi } from '@/shared/api/company-pages.api';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, ShoppingCart, XCircle } from 'lucide-react';
import { toast } from 'sonner';
import { errorMessage, mapCreditOrder } from '@/shared/api/phase3b';
import { Button } from '@/shared/components/Button';
import { ConfirmDialog } from '@/shared/components/ConfirmDialog';
import { EmptyState } from '@/shared/components/EmptyState';
import { StatusBadge } from '@/shared/components/StatusBadge';
import { formatDate, formatNumber, formatUsd } from '@/shared/lib/format';
import { queryKeys } from '@/shared/lib/queryKeys';
import { PageIntro } from '@/pages/components/PageIntro';
import { QueryError, QueryLoading, SectionCard } from '@/pages/components/QueryState';
export function CompanyOrdersPage() {
    const queryClient = useQueryClient();
    const [cancelOrderId, setCancelOrderId] = useState<number | null>(null);
    const ordersQuery = useQuery({
        queryKey: queryKeys.phase3b.orders,
        queryFn: async () => {
            const data = await companyPagesApi.getOrders<unknown>();
            return Array.isArray(data) ? data.map(mapCreditOrder) : [];
        },
    });
    const completeMutation = useMutation({
        mutationFn: (orderId: number) => companyPagesApi.postOrdersCompleteByOrderId<unknown>(orderId),
        onSuccess: async () => {
            toast.success(uiT("Đơn hàng đã hoàn tất"));
            await Promise.all([
                queryClient.invalidateQueries({ queryKey: queryKeys.phase3b.orders }),
                queryClient.invalidateQueries({ queryKey: queryKeys.wallet }),
                queryClient.invalidateQueries({ queryKey: queryKeys.walletTransactions }),
            ]);
        },
        onError: (error) => toast.error(uiT("Không hoàn tất được đơn hàng"), { description: errorMessage(error) }),
    });
    const cancelMutation = useMutation({
        mutationFn: (orderId: number) => companyPagesApi.deleteOrdersByOrderId<unknown>(orderId),
        onSuccess: async () => {
            toast.success(uiT("Đã huỷ đơn hàng"));
            await queryClient.invalidateQueries({ queryKey: queryKeys.phase3b.orders });
        },
        onError: (error) => toast.error(uiT("Không huỷ được đơn hàng"), { description: errorMessage(error) }),
    });
    const orders = ordersQuery.data ?? [];
    return (<>
      <PageIntro eyebrow={uiT("Doanh nghiệp")} title={uiT("Đơn mua tín chỉ")} description={uiT("Lịch sử giao dịch mua tín chỉ carbon của doanh nghiệp (thanh toán tự động từ ví, phí sàn cố định 5%).")}/>

      {ordersQuery.isPending ? (<QueryLoading />) : ordersQuery.isError ? (<QueryError onRetry={() => void ordersQuery.refetch()}/>) : (<SectionCard title={uiT("Lịch sử đơn hàng")} description={uiT("{0} đơn hàng", orders.length)}>
          {orders.length === 0 ? (<EmptyState icon={ShoppingCart} title={uiT("Chưa có đơn hàng")} description={uiT("Các đơn mua tín chỉ sẽ hiển thị tại đây.")}/>) : (<div className="scrollbar-thin overflow-x-auto p-5">
              <table className="w-full min-w-[760px] text-left text-sm">
                <thead>
                  <tr className="border-b border-ink-200 text-xs uppercase tracking-wide text-ink-500">
                    <th className="pb-3 font-semibold">{uiT("Đơn hàng")}</th>
                    <th className="pb-3 font-semibold">{uiT("Ngày tạo")}</th>
                    <th className="pb-3 font-semibold">{uiT("Số tín chỉ")}</th>
                    <th className="pb-3 font-semibold">{uiT("Tổng tiền")}</th>
                    <th className="pb-3 font-semibold">{uiT("Phí sàn (5%)")}</th>
                    <th className="pb-3 font-semibold">{uiT("Trạng thái")}</th>
                    <th className="pb-3 text-right font-semibold">{uiT("Thao tác")}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-ink-100">
                  {orders.map((order) => {
                    const pending = order.status.toUpperCase() === 'PENDING';
                    return (<tr key={order.id} className="text-ink-700">
                        <td className="py-3 font-semibold text-ink-900">#{order.id}</td>
                        <td className="py-3">{formatDate(order.createAt)}</td>
                        <td className="py-3">{formatNumber(order.creditAmount)}</td>
                        <td className="py-3">{formatUsd(order.totalAmount)}</td>
                        <td className="py-3 font-mono text-xs text-ink-600">{formatUsd(order.totalAmount * 0.05)}</td>
                        <td className="py-3"><StatusBadge status={order.status} kind="order"/></td>
                        <td className="py-3">
                          <div className="flex justify-end gap-2">
                            {pending ? (<>
                                <Button size="sm" leftIcon={<CheckCircle2 className="size-4"/>} loading={completeMutation.isPending && completeMutation.variables === order.id} onClick={() => completeMutation.mutate(order.id)}>{uiT("\n                                  Thanh toán lại\n                                ")}</Button>
                                <Button size="sm" variant="outline" leftIcon={<XCircle className="size-4"/>} disabled={cancelMutation.isPending} onClick={() => setCancelOrderId(order.id)}>{uiT("\n                                  Huỷ đơn\n                                ")}</Button>
                              </>) : (<span className="text-xs text-ink-400">{uiT("Không có thao tác")}</span>)}
                          </div>
                        </td>
                      </tr>);
                })}
                </tbody>
              </table>
            </div>)}
        </SectionCard>)}

      <ConfirmDialog open={cancelOrderId !== null} title={uiT("Huỷ đơn hàng #{0}?", cancelOrderId ?? '')} description={uiT("Đơn hàng đang chờ thanh toán sẽ bị huỷ và giải phóng số lượng tín chỉ trên sàn.")} confirmLabel={uiT("Huỷ đơn hàng")} variant="danger" loading={cancelMutation.isPending} onCancel={() => setCancelOrderId(null)} onConfirm={() => {
            if (cancelOrderId !== null) {
                cancelMutation.mutate(cancelOrderId, {
                    onSettled: () => setCancelOrderId(null),
                });
            }
        }}/>
    </>);
}
