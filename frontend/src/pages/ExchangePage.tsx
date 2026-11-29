import { t as uiT } from '@/shared/i18n/vi'
import { useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { ArrowDownRight, ArrowUpRight, RefreshCw } from 'lucide-react';
import { CandleChart } from '@/features/exchange/CandleChart';
import { MARKET, type ExchangeOrderView } from '@/features/exchange/api';
import { useCancelOrder, useExchangeData, usePlaceOrder } from '@/features/exchange/useExchange';
import { Button } from '@/shared/components/Button';
import { ConfirmDialog } from '@/shared/components/ConfirmDialog';
import { EmptyState } from '@/shared/components/EmptyState';
import { Input } from '@/shared/components/Input';
import { formatNumber, formatUsd } from '@/shared/lib/format';
import { DataTable } from './components/DataTable';
import { PageIntro } from './components/PageIntro';
import { QueryError, QueryLoading, SectionCard } from './components/QueryState';
const INTERVALS = ['1m', '5m', '1h'] as const;
type Side = 'BUY' | 'SELL';
type OrderType = 'LIMIT' | 'MARKET';
export function ExchangePage() {
    const [interval, setInterval] = useState<(typeof INTERVALS)[number]>('5m');
    const [side, setSide] = useState<Side>('BUY');
    const [type, setType] = useState<OrderType>('LIMIT');
    const [price, setPrice] = useState('');
    const [quantity, setQuantity] = useState('');
    const [holdingId, setHoldingId] = useState('');
    const [errors, setErrors] = useState<Record<string, string>>({});
    const [pendingCancel, setPendingCancel] = useState<ExchangeOrderView | null>(null);
    const client = useQueryClient();
    const { book, candles, trades, orders, holdings } = useExchangeData(interval);
    const place = usePlaceOrder();
    const cancel = useCancelOrder();
    const busy = book.isPending || candles.isPending || trades.isPending || orders.isPending;
    function submit() {
        const next: Record<string, string> = {};
        const qty = Number(quantity);
        if (!Number.isFinite(qty) || qty <= 0)
            next.quantity = uiT("Số lượng phải lớn hơn 0");
        if (type === 'LIMIT' && !(Number(price) > 0))
            next.price = uiT("Nhập giá lớn hơn 0");
        if (side === 'SELL' && !holdingId)
            next.holdingId = uiT("Chọn lô tín chỉ để bán");
        setErrors(next);
        if (Object.keys(next).length > 0)
            return;
        place.mutate({
            side,
            type,
            price: type === 'LIMIT' ? price : undefined,
            quantity: qty,
            holdingId: side === 'SELL' ? Number(holdingId) : undefined,
            idempotencyKey: crypto.randomUUID(),
        });
    }
    return (<>
      <PageIntro eyebrow={uiT("Sàn giao dịch")} title={uiT("Sàn tín chỉ CarbonX")} description={uiT("Thị trường {0} · khớp lệnh price-time, tài sản được giữ ngay khi đặt lệnh.", MARKET)} actions={<Button variant="outline" size="sm" leftIcon={<RefreshCw className="size-4"/>} onClick={() => void client.invalidateQueries({ queryKey: ['exchange'] })}>{uiT("\n            Làm mới\n          ")}</Button>}/>

      {busy ? (<QueryLoading />) : book.isError || candles.isError || trades.isError || orders.isError ? (<QueryError onRetry={() => void client.invalidateQueries({ queryKey: ['exchange'] })}/>) : (<div className="grid gap-4 xl:grid-cols-[220px_minmax(0,1fr)_320px]">
          <SectionCard title={uiT("Thị trường")} description={uiT("Tín chỉ carbon")}>
            <div className="p-4">
              <div className="rounded-xl border border-brand-200 bg-brand-50 px-3 py-2 text-sm font-semibold text-brand-700">
                {MARKET}
              </div>
              <p className="mt-3 text-xs text-ink-500">{uiT("Giá hiển thị theo USD/tín chỉ. Dữ liệu từ lệnh khớp thật.")}</p>
            </div>
          </SectionCard>

          <div className="min-w-0 space-y-4">
            <SectionCard title={uiT("Biểu đồ giá")} description={uiT("Nến theo khung thời gian")}>
              <div className="flex gap-2 border-b border-ink-100 px-5 py-3">
                {INTERVALS.map((item) => (<button key={item} type="button" onClick={() => setInterval(item)} className={`rounded-lg px-3 py-1.5 text-xs font-semibold ${interval === item ? 'bg-brand-600 text-white' : 'bg-ink-100 text-ink-600'}`}>
                    {item}
                  </button>))}
              </div>
              <CandleChart candles={candles.data ?? []}/>
            </SectionCard>

            <SectionCard title={uiT("Đặt lệnh")} description={uiT("Lệnh limit hoặc market, áp dụng ngay khi gửi")}>
              <div className="space-y-4 p-5">
                <div className="flex gap-2">
                  {(['BUY', 'SELL'] as const).map((value) => (<button key={value} type="button" onClick={() => setSide(value)} className={`inline-flex items-center gap-1.5 rounded-xl border px-4 py-2 text-sm font-semibold ${side === value
                    ? value === 'BUY'
                        ? 'border-brand-600 bg-brand-50 text-brand-700'
                        : 'border-rose-500 bg-rose-50 text-rose-700'
                    : 'border-ink-200 text-ink-600'}`}>
                      {value === 'BUY' ? <ArrowUpRight className="size-4"/> : <ArrowDownRight className="size-4"/>}
                      {value === 'BUY' ? 'Mua' : uiT("Bán")}
                    </button>))}
                  {(['LIMIT', 'MARKET'] as const).map((value) => (<button key={value} type="button" onClick={() => setType(value)} className={`rounded-xl border px-3 py-2 text-xs font-semibold ${type === value ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-ink-200 text-ink-600'}`}>
                      {value === 'LIMIT' ? 'Limit' : 'Market'}
                    </button>))}
                </div>
                {type === 'LIMIT' && (<Input label={uiT("Giá (USD/tín chỉ)")} type="number" min="0" step="0.01" value={price} error={errors.price} onChange={(e) => setPrice(e.target.value)}/>)}
                <Input label={uiT("Số lượng tín chỉ")} type="number" min="1" step="1" value={quantity} error={errors.quantity} onChange={(e) => setQuantity(e.target.value)}/>
                {side === 'SELL' && (<div>
                    <label htmlFor="exchange-holding" className="mb-1.5 block text-sm font-medium text-ink-700">{uiT("\n                      Lô tín chỉ\n                    ")}</label>
                    <select id="exchange-holding" value={holdingId} onChange={(e) => setHoldingId(e.target.value)} className="h-11 w-full rounded-xl border border-ink-200 bg-white px-3.5 text-sm" aria-invalid={Boolean(errors.holdingId)}>
                      <option value="">{uiT("Chọn lô của doanh nghiệp")}</option>
                      {(holdings.data ?? []).map((h) => (<option key={h.id} value={h.id}>
                          {h.batchCode ?? uiT("Lô {0}", h.id)}{uiT(" · khả dụng ")}{formatNumber(h.availableQty ?? 0)}
                        </option>))}
                    </select>
                    {errors.holdingId && <p className="mt-1 text-xs text-rose-600">{errors.holdingId}</p>}
                  </div>)}
                <Button type="button" size="lg" fullWidth loading={place.isPending} onClick={submit}>
                  {side === 'BUY' ? uiT("Đặt lệnh mua") : uiT("Đặt lệnh bán")}
                </Button>
              </div>
            </SectionCard>

            <SectionCard title={uiT("Lệnh của tôi")} description={uiT("{0} lệnh gần đây", (orders.data ?? []).length)}>
              {(orders.data ?? []).length === 0 ? (<EmptyState icon={RefreshCw} title={uiT("Chưa có lệnh")} description={uiT("Lệnh bạn đặt sẽ hiện ở đây.")}/>) : (<div className="p-4">
                  <DataTable label={uiT("Lệnh giao dịch của tôi")} rows={orders.data ?? []} rowKey={(o) => o.id} columns={[
                    { key: 'id', label: uiT("Mã"), render: (o) => <span className="font-mono text-xs">#{o.id}</span> },
                    { key: 'side', label: uiT("Chiều"), render: (o) => `${o.side} · ${o.type}` },
                    { key: 'qty', label: uiT("Số lượng"), align: 'right', render: (o) => `${o.filledQuantity}/${o.quantity}` },
                    { key: 'status', label: uiT("Trạng thái"), render: (o) => o.status },
                    {
                        key: 'actions',
                        label: uiT("Thao tác"),
                        align: 'right',
                        render: (o) => (o.status === 'OPEN' || o.status === 'PARTIAL') ? (<Button variant="outline" size="sm" onClick={() => setPendingCancel(o)}>{uiT("Huỷ lệnh #")}{o.id}</Button>) : null,
                    },
                ]}/>
                </div>)}
            </SectionCard>
          </div>

          <div className="space-y-4">
            <SectionCard title="Order book" description={uiT("20 mức giá tốt nhất")}>
              <div className="grid grid-cols-2 gap-3 p-4 text-xs">
                <div>
                  <p className="mb-2 font-semibold text-brand-700">Mua (bid)</p>
                  {(book.data?.bids ?? []).map((l, i) => (<p key={`b-${i}`} className="flex justify-between font-mono tabular-nums">
                      <span>{formatUsd(Number(l.price))}</span><span>{formatNumber(l.quantity)}</span>
                    </p>))}
                  {(book.data?.bids ?? []).length === 0 && <p className="text-ink-500">{uiT("Chưa có lệnh mua")}</p>}
                </div>
                <div>
                  <p className="mb-2 font-semibold text-rose-700">{uiT("Bán (ask)")}</p>
                  {(book.data?.asks ?? []).map((l, i) => (<p key={`a-${i}`} className="flex justify-between font-mono tabular-nums">
                      <span>{formatUsd(Number(l.price))}</span><span>{formatNumber(l.quantity)}</span>
                    </p>))}
                  {(book.data?.asks ?? []).length === 0 && <p className="text-ink-500">{uiT("Chưa có lệnh bán")}</p>}
                </div>
              </div>
            </SectionCard>
            <SectionCard title={uiT("Giao dịch gần nhất")} description={uiT("Từ lệnh khớp thật")}>
              {(trades.data ?? []).length === 0 ? (<EmptyState icon={RefreshCw} title={uiT("Chưa có giao dịch")} description={uiT("Giao dịch sẽ hiện khi lệnh khớp.")}/>) : (<div className="divide-y divide-ink-100 p-4 text-xs">
                  {(trades.data ?? []).map((t, i) => (<p key={`t-${i}`} className="flex justify-between py-1.5 font-mono tabular-nums">
                      <span>{formatUsd(Number(t.price))}</span><span>{formatNumber(t.quantity)}</span>
                    </p>))}
                </div>)}
            </SectionCard>
          </div>
        </div>)}

      <ConfirmDialog open={pendingCancel !== null} title={uiT("Huỷ lệnh #{0}?", pendingCancel?.id ?? '')} description={uiT("Phần tín chỉ hoặc tiền đang giữ sẽ được hoàn lại. Lệnh đã khớp không huỷ được.")} confirmLabel={uiT("Huỷ lệnh")} variant="danger" loading={cancel.isPending} onCancel={() => setPendingCancel(null)} onConfirm={() => {
            if (pendingCancel)
                cancel.mutate(pendingCancel.id, { onSettled: () => setPendingCancel(null) });
        }}/>
    </>);
}
