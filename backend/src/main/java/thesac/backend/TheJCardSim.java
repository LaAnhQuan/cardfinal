package thesac.backend;

import java.util.List;
import java.util.Map;

/**
 * Mot dau doc gia lap. The nam trong KhoTheGia dung chung, nen cac dau doc (cong) cua cung mot bridge
 * chuyen the qua lai duoc. Moi luc cam toi da mot the.
 */
final class TheJCardSim implements KetNoiThe {
    private final KhoTheGia kho;
    private final int dauDoc;

    /** Dau doc rieng le voi kho rieng (dung trong test): tao san mot the trang va cam vao. */
    TheJCardSim() { this(new KhoTheGia(), 0); theMoi(); }

    TheJCardSim(KhoTheGia kho, int dauDoc) {
        this.kho = kho;
        this.dauDoc = dauDoc;
    }

    /** Tao the trang moi va cam vao dau doc nay (the dang cam truoc do duoc rut ra, van giu). */
    @Override
    public void theMoi() { kho.cam(kho.taoThe(), dauDoc); }

    @Override
    public byte[] truyen(byte[] apdu) { return kho.truyen(dauDoc, apdu); }

    /** Rut ra cam lai cung the: the reset, phai nhap lai PIN. */
    @Override
    public void rutThe() {
        Integer so = kho.theTrong(dauDoc);
        if (so != null) kho.cam(so, dauDoc);
    }

    @Override
    public void camThe(int so) { kho.cam(so, dauDoc); }

    @Override
    public void rutRa() { kho.rut(dauDoc); }

    @Override
    public List<Map<String, Object>> danhSachThe() { return kho.danhSach(dauDoc); }

    @Override
    public String moTa() {
        Integer so = kho.theTrong(dauDoc);
        return "jCardSim (thẻ giả lập" + (so == null ? ", chưa cắm thẻ" : " số " + so) + ")";
    }
}
