package thesac.server.bao_mat;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import thesac.server.du_lieu.VaiTro;

/** Ten dang nhap cua nguoi dang goi API (de ghi nhat ky); ngoai request (khoi dong, test noi bo) = "he-thong". */
public final class NguoiGoiHienTai {
    private NguoiGoiHienTai() {}

    public static String ten() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a
            && a.getRequest().getAttribute(BoLocPhanQuyen.THUOC_TINH) instanceof MaJwt.NguoiGoi g)
            return g.tenDangNhap();
        return "he-thong";
    }

    /** Vai tro nguoi dang goi (null ngoai request). */
    public static VaiTro vaiTro() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a
            && a.getRequest().getAttribute(BoLocPhanQuyen.THUOC_TINH) instanceof MaJwt.NguoiGoi g)
            return g.vaiTro();
        return null;
    }
}
