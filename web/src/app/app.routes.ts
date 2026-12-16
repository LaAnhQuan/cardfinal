import { Routes } from '@angular/router';
import { QuayComponent } from './quay/quay.component';
import { TramComponent } from './tram/tram.component';
import { AdminComponent } from './admin/admin.component';
import { DangNhapComponent } from './dang-nhap/dang-nhap.component';
import { canVaiTro } from './auth.service';

/** Phan quyen (TK tong muc 10): NHAN_VIEN -> quay, TRAM -> tram, ADMIN -> moi trang. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'quay' },
  { path: 'dang-nhap', component: DangNhapComponent, title: 'Đăng nhập – Thẻ sạc xe điện' },
  { path: 'quay', component: QuayComponent, title: 'Quầy – Thẻ sạc xe điện', canActivate: [canVaiTro('NHAN_VIEN', 'ADMIN')] },
  { path: 'tram', component: TramComponent, title: 'Trạm sạc – Thẻ sạc xe điện', canActivate: [canVaiTro('TRAM', 'ADMIN')] },
  { path: 'admin', component: AdminComponent, title: 'Admin – Thẻ sạc xe điện', canActivate: [canVaiTro('ADMIN')] },
  { path: '**', redirectTo: 'quay' },
];
