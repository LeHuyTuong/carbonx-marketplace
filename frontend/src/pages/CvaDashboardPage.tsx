import { t as uiT } from '@/shared/i18n/vi'
import { DashboardView } from './components/DashboardView';
export function CvaDashboardPage() {
    return (<DashboardView role="CVA" eyebrow={uiT("Thẩm định")} title={uiT("Tổng quan thẩm định")} description={uiT("Cập nhật báo cáo phát thải và đơn đăng ký đang chờ CVA xem xét.")}/>);
}
