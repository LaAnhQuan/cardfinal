package thesac.server;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Vai tro CHU_THE: tao tai khoan o quay, chi xem the cua minh, bao mat the, quay mo lai. */
class CuaToiTest extends HoTroTest {
    private static final AtomicInteger SO = new AtomicInteger();

    @AfterEach
    void boToken() { token = null; }

    /** Quay (admin) tao tai khoan cho chu the cua the 'ma', roi dang nhap bang tai khoan do. */
    private String taiKhoanChuThe(String ma) throws Exception {
        token = null;
        String ten = "chuthe" + SO.incrementAndGet();
        goiPost("/api/the/" + ma + "/tai-khoan", Map.of("tenDangNhap", ten, "matKhau", "matkhau-chu"), 200);
        token = "";
        JsonNode kq = goiPost("/api/dang-nhap", Map.of("tenDangNhap", ten, "matKhau", "matkhau-chu"), 200);
        assertEquals("CHU_THE", kq.get("vaiTro").asText());
        assertEquals("Nguyễn Văn An", kq.get("hoTen").asText()); // lay tu ho so chu the
        return kq.get("token").asText();
    }

    @Test
    void chuTheXemTheVaLichSuCuaMinh() throws Exception {
        String ma = taoTheCoSoDu(800_000, 0, 0);
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 100_000, "hinhThuc", "QR"), 200);
        goiPost("/api/phien", Map.of("maThe", ma, "maTram", 2), 200);
        token = taiKhoanChuThe(ma);

        JsonNode the = goiGet("/api/cua-toi/the", 200);
        assertEquals("0912345678", the.get("hoSo").get("soDienThoai").asText());
        assertEquals(1, the.get("the").size());
        assertEquals(ma, the.get("the").get(0).get("maThe").asText());
        assertEquals(800_000, the.get("the").get(0).get("soDu").asLong());
        assertEquals("HOAT_DONG", the.get("the").get(0).get("trangThai").asText());

        JsonNode nap = goiGet("/api/cua-toi/nap", 200).get("nap");
        assertEquals(1, nap.size());
        assertEquals("QR", nap.get(0).get("hinhThuc").asText());
        JsonNode phien = goiGet("/api/cua-toi/phien", 200).get("phien");
        assertEquals(1, phien.size());
        assertEquals("Trạm sạc mẫu số 2 (AC)", phien.get(0).get("tenTram").asText());
    }

    @Test
    void chuTheKhongThayTheNguoiKhac() throws Exception {
        String cuaToi = taoThe();
        String nguoiKhac = taoTheCoSoDu(123_000, 0, 0);
        token = taiKhoanChuThe(cuaToi);
        JsonNode the = goiGet("/api/cua-toi/the", 200).get("the");
        assertEquals(1, the.size());
        assertEquals(cuaToi, the.get(0).get("maThe").asText());
        goiPost("/api/cua-toi/the/" + nguoiKhac + "/bao-mat", null, 404); // khong khoa duoc the nguoi khac
    }

    @Test
    void chuTheKhongDungChucNangNoiBo() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        token = taiKhoanChuThe(ma);
        goiGet("/api/tram/1", 200);
        goiGet("/api/toi", 200);
        goiGet("/api/the/" + ma, 403);
        goiGet("/api/the", 403);
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000, "hinhThuc", "TIEN_MAT"), 403);
        goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 403);
        goiPost("/api/bien-nhan", Map.of(), 403);
        goiPost("/api/the/" + ma + "/mo-khoa", null, 403);
        goiGet("/api/nguoi-dung", 403);
    }

    @Test
    void taiKhoanNoiBoKhongVaoTrangChuThe() throws Exception {
        goiGet("/api/cua-toi/the", 403); // admin
    }

    @Test
    void baoMatTheThiKhongNapKhongSacQuayMoLai() throws Exception {
        String ma = taoTheCoSoDu(500_000, 0, 0);
        token = taiKhoanChuThe(ma);
        goiPost("/api/cua-toi/the/" + ma + "/bao-mat", null, 200);
        assertEquals("BAO_MAT", goiGet("/api/cua-toi/the", 200).get("the").get(0).get("trangThai").asText());

        token = null; // quay / tram
        assertEquals("BAO_MAT", goiGet("/api/the/" + ma, 200).get("trangThai").asText());
        assertTrue(goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 409).get("loi").asText().contains("báo mất"));
        goiPost("/api/lenh-nap", Map.of("maThe", ma, "soTien", 1000, "hinhThuc", "TIEN_MAT"), 409);
        goiPost("/api/the/" + ma + "/mo-khoa", null, 200);
        goiPost("/api/phien", Map.of("maThe", ma, "maTram", 1), 200);
    }

    @Test
    void moiChuTheMotTaiKhoan() throws Exception {
        String ma = taoThe();
        taiKhoanChuThe(ma);
        token = null;
        goiPost("/api/the/" + ma + "/tai-khoan", Map.of("tenDangNhap", "trung" + SO.incrementAndGet(),
            "matKhau", "matkhau-chu"), 409);
        goiPost("/api/the/096999999996/tai-khoan", Map.of("tenDangNhap", "khong" + SO.incrementAndGet(),
            "matKhau", "matkhau-chu"), 404);
        goiPost("/api/nguoi-dung", Map.of("tenDangNhap", "thieuthe", "hoTen", "x", "matKhau", "12345678",
            "vaiTro", "CHU_THE"), 400);
    }
}
