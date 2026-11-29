import { t as uiT } from '@/shared/i18n/vi'
import { adminPagesApi } from '@/shared/api/admin-pages.api';
import { useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, ClipboardCheck, ExternalLink, RefreshCw, X, XCircle } from 'lucide-react';
import { toast } from 'sonner';
import { errorMessage, mapApplication, mapList, type ProjectApplication } from '@/shared/api/phase3b';
import { Button } from '@/shared/components/Button';
import { EmptyState } from '@/shared/components/EmptyState';
import { StatusBadge } from '@/shared/components/StatusBadge';
import { formatDate } from '@/shared/lib/format';
import { PageIntro } from '@/pages/components/PageIntro';
import { QueryError, QueryLoading, SectionCard } from '@/pages/components/QueryState';
function AdminDecisionDialog({ application, approved, saving, onClose, onConfirm, }: {
    application: ProjectApplication;
    approved: boolean;
    saving: boolean;
    onClose: () => void;
    onConfirm: (note: string) => void;
}) {
    const [note, setNote] = useState(approved ? uiT("Phê duyệt cấp 2 — đủ điều kiện triển khai và nộp báo cáo phát thải.") : '');
    const [error, setError] = useState('');
    return (<div className="fixed inset-0 z-50 grid place-items-center bg-ink-950/50 p-4">
      <div role="dialog" aria-modal="true" aria-label={approved ? uiT("Phê duyệt hồ sơ dự án cấp 2") : uiT("Từ chối hồ sơ dự án")} className="w-full max-w-lg rounded-card bg-white p-5 shadow-float">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h3 className="text-base font-semibold text-ink-900">
              {approved ? uiT("Phê duyệt hồ sơ dự án (Cấp 2)") : uiT("Từ chối hồ sơ dự án")}
            </h3>
            <p className="mt-1 text-sm text-ink-500">
              {application.projectTitle || uiT("Dự án #{0}", application.projectId)} ·{' '}
              {application.companyName || uiT("Doanh nghiệp")}
            </p>
          </div>
          <button type="button" aria-label={uiT("Đóng")} onClick={onClose} className="grid size-8 place-items-center rounded-lg text-ink-500 hover:bg-ink-100">
            <X className="size-5"/>
          </button>
        </div>

        <div className="mt-4 space-y-4">
          {application.reviewNote && (<div className="rounded-xl border border-ink-200 bg-ink-50 p-3 text-xs text-ink-600">
              <p className="font-semibold text-ink-800">{uiT("Nhận xét từ CVA (vòng 1):")}</p>
              <p className="mt-1">{application.reviewNote}</p>
            </div>)}

          <div>
            <label htmlFor="admin-app-note" className="mb-1.5 block text-sm font-medium text-ink-700">{uiT("\n              Ghi chú phê duyệt của Quản trị viên\n            ")}</label>
            <textarea id="admin-app-note" rows={3} value={note} onChange={(event) => {
            setNote(event.target.value);
            if (event.target.value.trim())
                setError('');
        }} placeholder={uiT("Nhập lý do phê duyệt hoặc từ chối hồ sơ…")} className="w-full rounded-xl border border-ink-200 bg-white p-3 text-sm outline-none focus:border-brand-500 focus:ring-3 focus:ring-brand-500/15"/>
            {error && <p role="alert" className="mt-1 text-xs font-medium text-rose-600">{error}</p>}
          </div>

          <div className="flex justify-end gap-2 border-t border-ink-100 pt-4">
            <Button variant="outline" onClick={onClose} disabled={saving}>{uiT("\n              Huỷ\n            ")}</Button>
            <Button variant={approved ? 'primary' : 'danger'} loading={saving} onClick={() => {
            if (!note.trim()) {
                setError(uiT("Vui lòng nhập ghi chú phê duyệt"));
                return;
            }
            onConfirm(note.trim());
        }}>
              {approved ? uiT("Xác nhận phê duyệt cấp 2") : uiT("Xác nhận từ chối")}
            </Button>
          </div>
        </div>
      </div>
    </div>);
}
export function AdminApplicationsPage() {
    const queryClient = useQueryClient();
    const [statusFilter, setStatusFilter] = useState('ALL');
    const [target, setTarget] = useState<{
        application: ProjectApplication;
        approved: boolean;
    } | null>(null);
    const appsQuery = useQuery({
        queryKey: ['admin', 'project-applications'],
        queryFn: async () => mapList(await adminPagesApi.getProjectApplications<unknown>(), mapApplication),
    });
    const decisionMutation = useMutation({
        mutationFn: ({ id, approved, note }: {
            id: number;
            approved: boolean;
            note: string;
        }) => adminPagesApi.putProjectApplicationsAdminDecisionById<unknown>(id, null, {
            params: { approved, note },
        }),
        onSuccess: async (_data, variables) => {
            toast.success(variables.approved ? uiT("Đã phê duyệt hồ sơ dự án (cấp 2)") : uiT("Đã từ chối hồ sơ dự án"));
            setTarget(null);
            await queryClient.invalidateQueries({ queryKey: ['admin', 'project-applications'] });
        },
        onError: (error) => toast.error(uiT("Không lưu được quyết định"), { description: errorMessage(error) }),
    });
    const applications = appsQuery.data ?? [];
    const filtered = useMemo(() => statusFilter === 'ALL'
        ? applications
        : applications.filter((item) => item.status.toUpperCase() === statusFilter), [applications, statusFilter]);
    const pendingAdminCount = applications.filter((item) => item.status.toUpperCase() === 'CVA_APPROVED').length;
    return (<>
      <PageIntro eyebrow={uiT("Quản trị viên")} title={uiT("Duyệt hồ sơ dự án (Cấp 2)")} description={uiT("Phê duyệt cuối cùng các hồ sơ tham gia dự án đã vượt qua vòng thẩm định của đơn vị CVA.")} actions={<Button variant="outline" leftIcon={<RefreshCw className="size-4"/>} onClick={() => void appsQuery.refetch()}>{uiT("\n            Làm mới\n          ")}</Button>}/>

      {appsQuery.isPending ? (<QueryLoading />) : appsQuery.isError ? (<QueryError onRetry={() => void appsQuery.refetch()}/>) : (<SectionCard title={uiT("Danh sách hồ sơ tham gia dự án")} description={uiT("{0} hồ sơ · {1} chờ Admin duyệt cấp 2", applications.length, pendingAdminCount)} action={<select aria-label={uiT("Lọc theo trạng thái hồ sơ")} value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} className="h-9 rounded-xl border border-ink-200 bg-white px-3 text-xs font-medium text-ink-700">
              <option value="ALL">{uiT("Tất cả trạng thái")}</option>
              <option value="CVA_APPROVED">{uiT("CVA đã duyệt (chờ Admin)")}</option>
              <option value="ADMIN_APPROVED">{uiT("Admin đã duyệt")}</option>
              <option value="UNDER_REVIEW">{uiT("Đang thẩm định CVA")}</option>
              <option value="ADMIN_REJECTED">{uiT("Admin từ chối")}</option>
            </select>}>
          {filtered.length === 0 ? (<EmptyState icon={ClipboardCheck} title={uiT("Không có hồ sơ phù hợp")} description={uiT("Các hồ sơ tham gia dự án của doanh nghiệp sẽ hiển thị tại đây.")}/>) : (<div className="grid gap-4 p-5 lg:grid-cols-2">
              {filtered.map((app) => {
                    const canDecide = app.status.toUpperCase() === 'CVA_APPROVED';
                    return (<article key={app.id} className="rounded-xl border border-ink-200 p-4">
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <h3 className="text-base font-bold text-ink-900">
                          {app.projectTitle || uiT("Dự án #{0}", app.projectId)}
                        </h3>
                        <p className="mt-0.5 text-sm text-ink-600">{app.companyName || uiT("Doanh nghiệp")}</p>
                      </div>
                      <StatusBadge status={app.status} kind="application"/>
                    </div>

                    <dl className="mt-3 space-y-1.5 rounded-xl bg-ink-50 p-3 text-xs text-ink-600">
                      <div className="flex justify-between gap-3">
                        <dt>{uiT("Mã hồ sơ")}</dt>
                        <dd className="font-semibold text-ink-900">#{app.id}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt>{uiT("Ngày nộp")}</dt>
                        <dd className="font-medium text-ink-800">{formatDate(app.submittedAt)}</dd>
                      </div>
                      {app.reviewNote && (<div className="border-t border-ink-200 pt-1.5">
                          <dt className="font-semibold text-ink-700">{uiT("Ghi chú CVA:")}</dt>
                          <dd className="mt-0.5 text-ink-600">{app.reviewNote}</dd>
                        </div>)}
                      {app.finalReviewNote && (<div className="border-t border-ink-200 pt-1.5">
                          <dt className="font-semibold text-ink-700">{uiT("Ghi chú Admin:")}</dt>
                          <dd className="mt-0.5 text-ink-600">{app.finalReviewNote}</dd>
                        </div>)}
                    </dl>

                    <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-ink-100 pt-3">
                      {app.applicationDocsUrl && (<a href={app.applicationDocsUrl} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1.5 rounded-lg border border-ink-200 px-3 py-1.5 text-xs font-semibold text-ink-700 hover:bg-ink-50">
                          <ExternalLink className="size-3.5"/>{uiT("\n                          Tài liệu hồ sơ\n                        ")}</a>)}
                      {canDecide && (<>
                          <Button size="sm" leftIcon={<CheckCircle2 className="size-4"/>} onClick={() => setTarget({ application: app, approved: true })}>{uiT("\n                            Phê duyệt cấp 2\n                          ")}</Button>
                          <Button size="sm" variant="danger" leftIcon={<XCircle className="size-4"/>} onClick={() => setTarget({ application: app, approved: false })}>{uiT("\n                            Từ chối\n                          ")}</Button>
                        </>)}
                    </div>
                  </article>);
                })}
            </div>)}
        </SectionCard>)}

      {target && (<AdminDecisionDialog application={target.application} approved={target.approved} saving={decisionMutation.isPending} onClose={() => setTarget(null)} onConfirm={(note) => decisionMutation.mutate({
                id: target.application.id,
                approved: target.approved,
                note,
            })}/>)}
    </>);
}
