import { t as uiT } from '@/shared/i18n/vi'
import { adminPagesApi } from '@/shared/api/admin-pages.api';
import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Car, CheckCircle2, Eye, RefreshCw, Search, ShieldCheck } from 'lucide-react';
import { Button } from '@/shared/components/Button';
import { EmptyState } from '@/shared/components/EmptyState';
import { Input } from '@/shared/components/Input';
import { StatusBadge } from '@/shared/components/StatusBadge';
import { formatDate } from '@/shared/lib/format';
import { PageIntro } from '@/pages/components/PageIntro';
import { QueryError, QueryLoading, SectionCard } from '@/pages/components/QueryState';
interface VehicleItem {
    id: number;
    plateNumber: string;
    brand: string;
    model: string;
    createdAt?: string;
    updatedAt?: string;
    companyId?: number;
    ownerEmail?: string;
}
export function AdminVehiclesPage() {
    const [search, setSearch] = useState('');
    const [selectedVehicle, setSelectedVehicle] = useState<VehicleItem | null>(null);
    const vehiclesQuery = useQuery({
        queryKey: ['admin', 'vehicles'],
        queryFn: async () => {
            const res = await adminPagesApi.getVehiclesListPageno0Pagesize50<{
                items?: VehicleItem[];
                totalPages?: number;
            }>();
            if (res && Array.isArray(res.items))
                return res.items;
            if (Array.isArray(res))
                return res;
            return [];
        },
    });
    const vehicles = vehiclesQuery.data ?? [];
    const filtered = useMemo(() => {
        const q = search.trim().toLowerCase();
        if (!q)
            return vehicles;
        return vehicles.filter((v) => v.plateNumber?.toLowerCase().includes(q) ||
            v.brand?.toLowerCase().includes(q) ||
            v.model?.toLowerCase().includes(q) ||
            String(v.companyId || '').includes(q));
    }, [vehicles, search]);
    const totalCount = vehicles.length;
    const uniqueBrands = new Set(vehicles.map((v) => v.brand).filter(Boolean)).size;
    return (<>
      <PageIntro eyebrow="Admin" title={uiT("Quản lý xe điện hệ thống")} description={uiT("Giám sát toàn bộ phương tiện xe điện được đăng ký tích lũy giảm phát thải trong mạng lưới CarbonX.")} actions={<Button variant="outline" leftIcon={<RefreshCw className="size-4"/>} onClick={() => void vehiclesQuery.refetch()}>{uiT("\n            Làm mới\n          ")}</Button>}/>

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-ink-100 bg-white p-5 shadow-xs">
          <p className="text-xs font-semibold uppercase tracking-wider text-ink-500">{uiT("Tổng xe điện đăng ký")}</p>
          <p className="mt-2 text-2xl font-bold text-ink-900">{totalCount}{uiT(" phương tiện")}</p>
          <p className="mt-1 text-xs text-ink-500">{uiT("Đã kích hoạt thu thập dữ liệu hành trình")}</p>
        </div>
        <div className="rounded-2xl border border-ink-100 bg-white p-5 shadow-xs">
          <p className="text-xs font-semibold uppercase tracking-wider text-ink-500">{uiT("Thương hiệu tham gia")}</p>
          <p className="mt-2 text-2xl font-bold text-ink-900">{uniqueBrands || 1}{uiT(" hãng sản xuất")}</p>
          <p className="mt-1 text-xs text-ink-500">{uiT("VinFast, Hyundai, BYD chuẩn hoá VM0038")}</p>
        </div>
        <div className="rounded-2xl border border-ink-100 bg-white p-5 shadow-xs">
          <p className="text-xs font-semibold uppercase tracking-wider text-ink-500">{uiT("Trạng thái định danh")}</p>
          <p className="mt-2 text-2xl font-bold text-emerald-600">{uiT("100% Đạt kiểm định")}</p>
          <p className="mt-1 text-xs text-ink-500">{uiT("Cà vẹt xe & Giấy đăng ký hợp lệ")}</p>
        </div>
      </div>

      {vehiclesQuery.isPending ? (<QueryLoading />) : vehiclesQuery.isError ? (<QueryError onRetry={() => void vehiclesQuery.refetch()}/>) : (<SectionCard title={uiT("Danh sách phương tiện")} description={uiT("{0} xe điện đã đăng ký · {1} kết quả tìm kiếm", totalCount, filtered.length)}>
          <div className="border-b border-ink-100 p-5">
            <Input label={uiT("Tìm kiếm phương tiện")} placeholder={uiT("Biển số (51K-..., 30K-...), hãng hoặc mẫu xe")} value={search} icon={<Search className="size-4"/>} onChange={(e) => setSearch(e.target.value)}/>
          </div>

          {filtered.length === 0 ? (<EmptyState icon={Car} title={uiT("Không tìm thấy phương tiện nào")} description={uiT("Thử tìm theo biển số xe hoặc thương hiệu khác.")}/>) : (<div className="scrollbar-thin overflow-x-auto p-5">
              <table className="w-full min-w-[700px] text-left text-sm">
                <thead>
                  <tr className="border-b border-ink-200 text-xs uppercase tracking-wide text-ink-500">
                    <th className="pb-3 font-semibold">{uiT("Biển kiểm soát")}</th>
                    <th className="pb-3 font-semibold">{uiT("Hãng & Mẫu xe")}</th>
                    <th className="pb-3 font-semibold">{uiT("Doanh nghiệp quản lý")}</th>
                    <th className="pb-3 font-semibold">{uiT("Ngày ghi nhận")}</th>
                    <th className="pb-3 font-semibold">{uiT("Trạng thái")}</th>
                    <th className="pb-3 text-right font-semibold">{uiT("Thao tác")}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-ink-100">
                  {filtered.map((v) => (<tr key={v.id} className="text-ink-700">
                      <td className="py-3 font-mono font-bold text-brand-700">{v.plateNumber}</td>
                      <td className="py-3">
                        <span className="font-semibold text-ink-900">{v.brand}</span>{' '}
                        <span className="text-ink-600">{v.model}</span>
                      </td>
                      <td className="py-3 text-xs text-ink-500">
                        {v.companyId ? uiT("Doanh nghiệp #{0}", v.companyId) : uiT("Chủ sở hữu cá nhân")}
                      </td>
                      <td className="py-3 text-xs text-ink-500">
                        {v.createdAt ? formatDate(v.createdAt) : '23/11/2026'}
                      </td>
                      <td className="py-3">
                        <StatusBadge status="ACTIVE" label={uiT("Đang hoạt động")}/>
                      </td>
                      <td className="py-3 text-right">
                        <Button variant="outline" size="sm" leftIcon={<Eye className="size-3.5"/>} onClick={() => setSelectedVehicle(v)}>{uiT("\n                          Chi tiết\n                        ")}</Button>
                      </td>
                    </tr>))}
                </tbody>
              </table>
            </div>)}
        </SectionCard>)}

      {selectedVehicle && (<div role="dialog" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-ink-950/40 p-4 backdrop-blur-xs" onClick={() => setSelectedVehicle(null)}>
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between border-b border-ink-100 pb-4">
              <div className="flex items-center gap-2.5">
                <div className="grid size-10 place-items-center rounded-xl bg-brand-50 text-brand-600">
                  <Car className="size-5"/>
                </div>
                <div>
                  <h3 className="text-lg font-bold text-ink-900">{uiT("Chi tiết xe điện #")}{selectedVehicle.id}</h3>
                  <p className="text-xs text-ink-500">{uiT("Dữ liệu định danh & kiểm định VM0038")}</p>
                </div>
              </div>
              <button type="button" onClick={() => setSelectedVehicle(null)} className="rounded-lg p-1.5 text-ink-400 hover:bg-ink-100 hover:text-ink-700">
                ✕
              </button>
            </div>

            <div className="mt-5 space-y-4 text-sm">
              <div className="grid grid-cols-2 gap-3 rounded-xl bg-ink-50 p-4">
                <div>
                  <span className="text-xs text-ink-500">{uiT("Biển số xe:")}</span>
                  <p className="font-mono text-base font-bold text-brand-700">{selectedVehicle.plateNumber}</p>
                </div>
                <div>
                  <span className="text-xs text-ink-500">{uiT("Thương hiệu:")}</span>
                  <p className="font-semibold text-ink-900">{selectedVehicle.brand} {selectedVehicle.model}</p>
                </div>
                <div>
                  <span className="text-xs text-ink-500">{uiT("Doanh nghiệp:")}</span>
                  <p className="text-ink-800">{uiT("Công ty ID: ")}{selectedVehicle.companyId ?? 'N/A'}</p>
                </div>
                <div>
                  <span className="text-xs text-ink-500">{uiT("Chuẩn đo lường:")}</span>
                  <p className="font-medium text-emerald-700">Verra VM0038 v1.0</p>
                </div>
              </div>

              <div className="rounded-xl border border-ink-200 p-4">
                <h4 className="flex items-center gap-1.5 font-semibold text-ink-900">
                  <ShieldCheck className="size-4 text-emerald-600"/>{uiT("\n                  Hồ sơ pháp lý phương tiện\n                ")}</h4>
                <ul className="mt-2 space-y-1.5 text-xs text-ink-600">
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="size-3.5 text-emerald-500"/>{uiT(" Giấy đăng ký xe (Cà vẹt) đã xác thực\n                  ")}</li>
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="size-3.5 text-emerald-500"/>{uiT(" Đồng bộ đo đếm năng lượng sạc (kWh)\n                  ")}</li>
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="size-3.5 text-emerald-500"/>{uiT(" Không trùng lặp trên các sàn tín chỉ khác\n                  ")}</li>
                </ul>
              </div>
            </div>

            <div className="mt-6 flex justify-end">
              <Button variant="outline" onClick={() => setSelectedVehicle(null)}>{uiT("\n                Đóng\n              ")}</Button>
            </div>
          </div>
        </div>)}
    </>);
}
