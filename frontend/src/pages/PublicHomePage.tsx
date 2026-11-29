import { t as uiT } from '@/shared/i18n/vi'
import { Link } from 'react-router-dom';
import { ArrowRight, ArrowUpRight, CheckCircle2, FileCheck2, ShieldCheck } from 'lucide-react';
import { ListingCard } from '@/features/marketplace/components/ListingCard';
import { useMarketplace } from '@/features/marketplace/useMarketplace';
import { useProjects } from '@/features/projects/useProjects';
import { Card } from '@/shared/components/Card';
import { EmptyState } from '@/shared/components/EmptyState';
import { formatNumber, formatUsd } from '@/shared/lib/format';
import { QueryError, QueryLoading } from './components/QueryState';
const FALLBACK_PROJECT_IMAGES = [
    '/images/project1.jpg',
    '/images/project2.jpg',
    '/images/project3.jpg',
];
const REGISTRY_STEPS = [
    {
        code: '01',
        title: uiT("Dữ liệu sạc xe điện (kWh)"),
        detail: uiT("Doanh nghiệp tải báo cáo CSV theo biển số xe, tự động băm SHA-256 lưu dấu vết kiểm toán."),
    },
    {
        code: '02',
        title: uiT("Thẩm định 2 cấp CVA & Admin"),
        detail: uiT("8 luật phát hiện bất thường dữ liệu kết hợp gợi ý AI giúp CVA thẩm định trước khi Admin chốt."),
    },
    {
        code: '03',
        title: uiT("Phát hành Serial & Giao dịch"),
        detail: uiT("Cấp mã serial duy nhất theo năm–công ty–dự án, khấu trừ buffer/leakage và giao dịch nguyên tử."),
    },
    {
        code: '04',
        title: uiT("Triệt tiêu PDF & Chia lợi nhuận"),
        detail: uiT("Khóa vĩnh viễn tín chỉ chống tính trùng, xuất chứng chỉ PDF và chi trả doanh thu về ví chủ xe."),
    },
];
export function PublicHomePage() {
    const marketplace = useMarketplace();
    const projects = useProjects();
    const listings = marketplace.data ?? [];
    const projectList = projects.data ?? [];
    const averagePrice = listings.length
        ? listings.reduce((sum, item) => sum + item.pricePerCredit, 0) / listings.length
        : null;
    const totalCredits = listings.reduce((sum, item) => sum + item.availableQuantity, 0);
    return (<div className="bg-transparent">
      {/* Clean Climate-Exchange Hero */}
      <section className="relative border-b border-ink-200 bg-gradient-to-b from-brand-50/90 via-brand-50/35 to-ink-100">
        <div aria-hidden className="pointer-events-none absolute inset-0 bg-[radial-gradient(#cbd5e1_1px,transparent_1px)] [background-size:28px_28px] opacity-35"/>
        <div className="relative mx-auto grid min-w-0 w-full max-w-[1680px] gap-10 px-4 py-12 sm:px-6 sm:py-16 lg:grid-cols-12 lg:items-center lg:gap-12 lg:px-8">
          <div className="min-w-0 lg:col-span-7">
            <p className="animate-fade-up inline-flex items-center gap-2 rounded-full border border-brand-200 bg-brand-50 px-3 py-1 font-mono text-xs font-semibold uppercase tracking-[0.12em] text-brand-700">
              <span className="size-2 rounded-full bg-brand-500 motion-safe:animate-pulse"/>{uiT("\n              Sổ đăng ký &amp; Sàn giao dịch tín chỉ carbon xe điện · Việt Nam\n            ")}</p>
            <h1 className="animate-fade-up-delay-1 mt-4 text-balance break-words font-extrabold text-4xl leading-[1.3] tracking-tight text-ink-900 sm:text-5xl lg:text-6xl">{uiT("\n              Thị trường tín chỉ carbon xe điện")}{' '}
              <span className="text-brand-600">{uiT("đo lường &amp; kiểm chứng.")}</span>
            </h1>
            <p className="animate-fade-up-delay-2 mt-5 max-w-xl text-base leading-relaxed text-ink-600 sm:text-lg">{uiT("\n              Nền tảng đăng ký, thẩm định độc lập hai cấp (CVA &amp; Admin), giao dịch và triệt tiêu tín\n              chỉ carbon gắn trực tiếp với dữ liệu sạc xe điện thực tế.\n            ")}</p>

            <div className="animate-fade-up-delay-3 mt-8 flex flex-wrap items-center gap-3">
              <Link to="/marketplace" className="inline-flex h-12 items-center gap-2 rounded-lg bg-brand-600 px-6 text-sm font-semibold text-white shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:bg-brand-700 hover:shadow-md">{uiT("\n                Khám phá sàn giao dịch\n                ")}<ArrowRight aria-hidden className="size-4"/>
              </Link>
              <Link to="/register" className="inline-flex h-12 items-center gap-2 rounded-lg border border-ink-300 bg-white px-6 text-sm font-semibold text-ink-900 transition-all duration-200 hover:-translate-y-0.5 hover:border-ink-900 hover:bg-ink-50">{uiT("\n                Mở tài khoản doanh nghiệp\n              ")}</Link>
            </div>

            {/* Market Ticker Bar */}
            <dl className="mt-10 grid grid-cols-2 gap-x-6 gap-y-5 border-t border-ink-200 pt-6 sm:grid-cols-4">
              {[
            { label: uiT("Tin đang niêm yết"), value: marketplace.isPending ? '—' : formatNumber(listings.length) },
            { label: uiT("Dự án mở"), value: projects.isPending ? '—' : formatNumber(projectList.length) },
            { label: uiT("Khối lượng (tCO2e)"), value: marketplace.isPending ? '—' : formatNumber(totalCredits) },
            { label: uiT("Giá TB / tín chỉ"), value: averagePrice === null ? '—' : formatUsd(averagePrice) },
        ].map((stat) => (<div key={stat.label} className="min-w-0">
                  <dt className="text-xs font-medium text-ink-500">{stat.label}</dt>
                  <dd className="mt-1 break-words font-mono text-xl font-semibold tabular-nums text-ink-900 sm:text-2xl">
                    {stat.value}
                  </dd>
                </div>))}
            </dl>
          </div>

          {/* Grounded Real Photography Visual */}
          <div className="min-w-0 lg:col-span-5">
            <div className="overflow-hidden rounded-xl border border-ink-200 bg-white shadow-card">
              <div className="relative aspect-[4/3] overflow-hidden bg-ink-100">
                <img src="/images/project1.jpg" alt={uiT("Hạ tầng trạm sạc và dự án giảm phát thải xe điện CarbonX")} className="size-full object-cover"/>
                <div className="absolute left-3 top-3 inline-flex items-center gap-1.5 rounded-md bg-white/95 px-2.5 py-1 text-xs font-semibold text-brand-700 shadow-sm">
                  <ShieldCheck aria-hidden className="size-3.5"/>{uiT("\n                  1 tín chỉ = 1 tCO₂e · Đã thẩm định CVA\n                ")}</div>
              </div>
              <div className="grid grid-cols-2 divide-x divide-ink-200 border-t border-ink-200 bg-white">
                <div className="flex items-center gap-3 p-4">
                  <img src="/images/vinfast-vfe34.png" alt={uiT("Xe điện tham gia hệ sinh thái CarbonX")} className="h-10 w-14 shrink-0 rounded object-contain bg-ink-50 p-1"/>
                  <div className="min-w-0">
                    <p className="font-mono text-xs font-semibold text-brand-600">{uiT("CHỦ XE ĐIỆN")}</p>
                    <p className="truncate text-xs font-medium text-ink-700">{uiT("Nhận chia sẻ doanh thu")}</p>
                  </div>
                </div>
                <div className="flex items-center gap-3 p-4">
                  <img src="/images/charging-station.png" alt={uiT("Trạm sạc điện đo lường kWh")} className="size-10 shrink-0 rounded object-contain bg-ink-50 p-1"/>
                  <div className="min-w-0">
                    <p className="font-mono text-xs font-semibold text-brand-600">{uiT("TRUY VẾT KIỂM TOÁN")}</p>
                    <p className="truncate text-xs font-medium text-ink-700">{uiT("Mã băm SHA-256 &amp; Chứng chỉ PDF")}</p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Live Carbon Ticker */}
      {listings.length > 0 && (<div aria-label={uiT("Bảng giá tín chỉ carbon trực tiếp")} className="overflow-x-auto border-b border-ink-200 bg-ink-900 py-2.5 text-white">
          <div className="mx-auto flex w-max items-center gap-8 px-4 font-mono text-xs">
            {listings.map((item) => (<div key={item.listingId} className="flex shrink-0 items-center gap-2.5">
                <span className="size-1.5 rounded-full bg-brand-400"/>
                <span className="font-semibold text-white">{item.projectTitle}</span>
                <span className="text-brand-300">{formatUsd(item.pricePerCredit)}/tCO₂e</span>
                <span className="text-ink-400">· {formatNumber(item.availableQuantity)}{uiT(" khả dụng")}</span>
              </div>))}
          </div>
        </div>)}

      {/* 4-Step Registry Pipeline */}
      <section className="border-b border-ink-200 bg-ink-100/80">
        <div className="mx-auto min-w-0 w-full max-w-[1680px] px-4 py-12 sm:px-6 lg:px-8">
          <div className="mb-8 flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="font-mono text-xs font-semibold uppercase tracking-widest text-brand-600">{uiT("\n                Quy trình chuẩn sổ đăng ký\n              ")}</p>
              <h2 className="mt-1 text-2xl font-bold tracking-tight text-ink-900">{uiT("\n                Từ dữ liệu sạc xe điện đến chứng chỉ bù trừ phát thải\n              ")}</h2>
            </div>
            <span className="inline-flex items-center gap-1.5 font-mono text-xs text-ink-500">
              <FileCheck2 aria-hidden className="size-4 text-brand-600"/>{uiT("\n              Chống tính trùng (phát hành trùng &amp; sử dụng trùng) · Phí sàn minh bạch 5%\n            ")}</span>
          </div>

          <div className="grid gap-px overflow-hidden rounded-xl border border-ink-200 bg-ink-200 sm:grid-cols-2 lg:grid-cols-4">
            {REGISTRY_STEPS.map((step) => (<div key={step.code} className="bg-white p-5">
                <p className="font-mono text-xs font-semibold text-brand-600">{uiT("BƯỚC ")}{step.code}</p>
                <h3 className="mt-2 text-base font-bold text-ink-900">{step.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-ink-600">{step.detail}</p>
              </div>))}
          </div>
        </div>
      </section>

      {/* Live Marketplace Listings */}
      <section className="mx-auto min-w-0 w-full max-w-[1680px] px-4 py-14 sm:px-6 lg:px-8">
        <div className="mb-6 flex min-w-0 flex-wrap items-end justify-between gap-3">
          <div className="min-w-0">
            <p className="font-mono text-xs font-semibold uppercase tracking-widest text-brand-600">{uiT("\n              Đang giao dịch\n            ")}</p>
            <h2 className="mt-1 text-2xl font-bold tracking-tight text-ink-900">{uiT("Tin đăng mới nhất")}</h2>
          </div>
          <Link to="/marketplace" className="inline-flex min-h-10 items-center gap-1.5 px-2 text-sm font-semibold text-brand-600 hover:text-brand-700">{uiT("\n            Xem tất cả ")}<ArrowRight aria-hidden className="size-4"/>
          </Link>
        </div>

        {marketplace.isPending ? (<QueryLoading />) : marketplace.isError ? (<QueryError title={uiT("Chưa kết nối được máy chủ dữ liệu")} description={uiT("Khởi động Backend tại cổng 8082 để tải danh sách tin đăng bán trực tiếp từ cơ sở dữ liệu.")} onRetry={() => void marketplace.refetch()}/>) : listings.length === 0 ? (<Card>
            <EmptyState title={uiT("Chưa có tin đăng nào")} description={uiT("Các doanh nghiệp sẽ sớm niêm yết tín chỉ trên sàn CarbonX.")}/>
          </Card>) : (<div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {listings.slice(0, 3).map((listing) => (<ListingCard key={listing.listingId} listing={listing}/>))}
          </div>)}
      </section>

      {/* Live Carbon Projects */}
      <section id="du-an" className="scroll-mt-20 border-t border-ink-200 bg-ink-100">
        <div className="mx-auto min-w-0 w-full max-w-[1680px] px-4 py-14 sm:px-6 lg:px-8">
          <div className="mb-6 min-w-0">
            <p className="font-mono text-xs font-semibold uppercase tracking-widest text-brand-600">{uiT("\n              Danh mục chương trình\n            ")}</p>
            <h2 className="mt-1 text-2xl font-bold tracking-tight text-ink-900">{uiT("Dự án giảm phát thải")}</h2>
          </div>

          {projects.isPending ? (<QueryLoading />) : projects.isError ? (<QueryError title={uiT("Chưa tải được danh sách dự án")} description={uiT("Khởi động Backend tại cổng 8082 để hiển thị các dự án giảm phát thải đang mở.")} onRetry={() => void projects.refetch()}/>) : projectList.length === 0 ? (<Card>
              <EmptyState title={uiT("Chưa có dự án công khai")} description={uiT("Dự án mới sẽ xuất hiện tại đây.")}/>
            </Card>) : (<div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {projectList.slice(0, 6).map((project, idx) => (<Card key={project.id} className="group overflow-hidden transition-all duration-300 hover:-translate-y-1 hover:border-brand-300 hover:shadow-float">
                  <div className="aspect-[16/9] overflow-hidden bg-ink-100">
                    <img src={FALLBACK_PROJECT_IMAGES[idx % FALLBACK_PROJECT_IMAGES.length]} alt={project.title} className="size-full object-cover transition-transform duration-500 ease-out group-hover:scale-105"/>
                  </div>
                  <div className="p-5">
                    <div className="flex items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1 font-mono text-xs font-semibold text-brand-600">
                        <CheckCircle2 aria-hidden className="size-3.5"/>
                        {project.status}
                      </span>
                      <span className="font-mono text-xs text-ink-500">PRJ-{project.id}</span>
                    </div>
                    <h3 className="mt-2 text-base font-bold leading-snug text-ink-900">{project.title}</h3>
                    <p className="mt-1.5 text-sm leading-relaxed text-ink-600">
                      {project.description || uiT("Dự án giảm phát thải xe điện đã được kiểm chứng trên CarbonX.")}
                    </p>
                  </div>
                </Card>))}
            </div>)}
        </div>
      </section>

      {/* Editorial Footer CTA */}
      <section className="mx-auto min-w-0 w-full max-w-[1680px] px-4 py-14 sm:px-6 lg:px-8">
        <div className="flex flex-col items-start justify-between gap-6 rounded-xl border border-brand-800 bg-brand-700 p-8 text-white sm:flex-row sm:items-center sm:p-10">
          <div className="max-w-xl">
            <p className="font-mono text-xs font-semibold uppercase tracking-widest text-brand-100">{uiT("\n              Sổ đăng ký CarbonX\n            ")}</p>
            <h2 className="mt-2 text-balance font-bold text-3xl leading-[1.3] tracking-tight text-white">{uiT("\n              Sẵn sàng tham gia thị trường tín chỉ carbon minh bạch?\n            ")}</h2>
            <p className="mt-2 text-sm text-white/90">{uiT("\n              Đăng ký tài khoản chủ xe điện hoặc doanh nghiệp để theo dõi phát thải, giao dịch và nhận\n              chứng chỉ triệt tiêu PDF.\n            ")}</p>
          </div>
          <Link to="/register" className="inline-flex h-12 shrink-0 items-center gap-2 rounded-lg bg-white px-6 text-sm font-semibold text-brand-800 transition hover:bg-ink-50">{uiT("\n            Bắt đầu ngay\n            ")}<ArrowUpRight aria-hidden className="size-4"/>
          </Link>
        </div>
      </section>
    </div>);
}
