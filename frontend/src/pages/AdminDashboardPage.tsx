import { t as uiT } from '@/shared/i18n/vi'
import { DashboardView } from './components/DashboardView';
export function AdminDashboardPage() {
    return (<DashboardView role="ADMIN" eyebrow={uiT("Quản trị")} title={uiT("Tổng quan hệ thống")} description={uiT("Giám sát người dùng, dự án, tin đăng và các yêu cầu rút tiền chờ xử lý.")}/>);
}
