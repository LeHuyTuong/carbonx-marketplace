import { t as uiT } from '@/shared/i18n/vi'
import { DashboardView } from './components/DashboardView';
export function CompanyDashboardPage() {
    return (<DashboardView role="COMPANY" eyebrow={uiT("Doanh nghiệp")} title={uiT("Tổng quan thị trường")} description={uiT("Xem tin đăng tín chỉ, số dư ví và chính sách thanh toán của doanh nghiệp bạn.")}/>);
}
