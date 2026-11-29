import { t as uiT } from '@/shared/i18n/vi'
import { DashboardView } from './components/DashboardView';
export function EvDashboardPage() {
    return (<DashboardView role="EV_OWNER" eyebrow="EV Owner" title={uiT("Tổng quan chủ xe điện")} description={uiT("Theo dõi tín chỉ carbon, báo cáo phát thải và giá trị ví của bạn trên một màn hình.")}/>);
}
