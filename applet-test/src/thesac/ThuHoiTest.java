package thesac;

import static org.junit.jupiter.api.Assertions.*;

import java.security.Signature;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 7b: thu hoi the de tai su dung. Server ky "EVX1" | ma the 12 | nonce 16 -> the xoa sach ve the trang.
 * Test dong vai server bang cap khoa cua KhoiPhucTest.
 */
class ThuHoiTest {
    @BeforeAll
    static void khoa() throws Exception {
        if (KhoiPhucTest.server == null) KhoiPhucTest.taoKhoaServer();
    }

    static byte[] kyThuHoi(String maThe, byte[] nonce) throws Exception {
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(KhoiPhucTest.server.getPrivate());
        s.update("EVX1".getBytes());
        s.update(maThe.getBytes());
        s.update(nonce);
        return s.sign();
    }

    static byte[] nonce(TheGia the) {
        assertEquals(0x9000, the.gui(0x52, null, 16));
        assertEquals(16, the.duLieu().length);
        return the.duLieu().clone();
    }

    @Test
    void thuHoiDungChuKyThanhTheTrangRoiPhatHanhLai() throws Exception {
        TheGia the = KhoiPhucTest.theCoHoSo();
        assertEquals(0x9000, ViMau.nap(the, 300_000, 1));
        assertEquals(0x9000, the.gui(0x53, kyThuHoi(DuLieuMau.MA_THE, nonce(the)), -1));

        assertEquals(0x9000, the.gui(0x01, null, 29));
        assertArrayEquals(new byte[29], the.duLieu(), "the trang, khong con ma the");
        assertEquals(0x6985, the.gui(0x03, null, 0x80), "khong con khoa cong khai");
        assertEquals(0x6985, the.gui(0x10, DuLieuMau.PIN_MOI.getBytes(), -1));
        assertEquals(0x6985, the.gui(0x52, null, 16));

        // Phat hanh lai voi ma moi: vi, ho so, anh sach; khoa the moi
        assertEquals(0x9000, the.gui(0x02, DuLieuMau.issue("001260000029"), -1));
        the.gui(0x10, DuLieuMau.PIN_TAM.getBytes(), -1);
        assertEquals(0x9000, the.gui(0x11, (DuLieuMau.PIN_TAM + DuLieuMau.PIN_MOI).getBytes(), -1));
        assertEquals(0, ViMau.soDu(the));
        assertEquals(0, ViMau.counter(the));
        assertEquals(0x9000, the.gui(0x20, null, 128));
        assertArrayEquals(new byte[128], the.duLieu(), "ho so cu da xoa");
        assertEquals(0x9000, the.gui(0x43, null, 0xB2));
        assertArrayEquals(new byte[178], the.duLieu(), "bien nhan cu da xoa");
    }

    @Test
    void chuKySaiThiGiuNguyenVaNonceMat() throws Exception {
        TheGia the = KhoiPhucTest.theCoHoSo();
        byte[] n = nonce(the);
        byte[] ck = kyThuHoi(DuLieuMau.MA_THE, n);
        byte[] sai = ck.clone();
        sai[10] ^= 1;
        assertEquals(0x6982, the.gui(0x53, sai, -1));
        assertEquals(0x6985, the.gui(0x53, ck, -1), "nonce da dung, chu ky dung cung khong con gia tri");
        assertEquals(0x9000, the.gui(0x01, null, 29));
        assertEquals(2, the.duLieu()[0], "van hoat dong");
    }

    @Test
    void chuKyChoTheKhacHoacNonceCuBiTuChoi() throws Exception {
        TheGia the = KhoiPhucTest.theCoHoSo();
        byte[] n1 = nonce(the);
        byte[] n2 = nonce(the); // nonce moi thay nonce cu
        assertFalse(Arrays.equals(n1, n2));
        assertEquals(0x6982, the.gui(0x53, kyThuHoi(DuLieuMau.MA_THE, n1), -1));
        byte[] n3 = nonce(the);
        assertEquals(0x6982, the.gui(0x53, kyThuHoi("001260000029", n3), -1));
        // chu ky khoi phuc ("EVR1") khong dung duoc de thu hoi
        byte[] n4 = nonce(the);
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(KhoiPhucTest.server.getPrivate());
        s.update("EVR1".getBytes()); s.update(DuLieuMau.MA_THE.getBytes()); s.update(n4);
        assertEquals(0x6982, the.gui(0x53, s.sign(), -1));
    }

    @Test
    void khongXinNonceThi6985SaiDoDai6700KhongCanPin() throws Exception {
        TheGia the = KhoiPhucTest.theCoHoSo();
        assertEquals(0x6985, the.gui(0x53, new byte[128], -1));
        assertEquals(0x6700, the.gui(0x53, new byte[127], -1));
        KhoiPhucTest.khoaPin(the);                         // PIN da khoa van thu hoi duoc
        assertEquals(0x9000, the.gui(0x53, kyThuHoi(DuLieuMau.MA_THE, nonce(the)), -1));
        assertEquals(0x6985, new TheGia().gui(0x52, null, 16), "the trang khong cap nonce");
    }
}
