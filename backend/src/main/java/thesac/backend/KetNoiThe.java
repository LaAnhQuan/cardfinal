package thesac.backend;

/** Duong gui APDU xuong the: jCardSim (gia lap) hoac PC/SC (dau doc that / JCIDE). */
interface KetNoiThe {
    /** Gui 1 APDU, tra ve phan hoi gom ca SW 2 byte cuoi. */
    byte[] truyen(byte[] apdu);

    /** Rut the ra cam lai: the reset, phai nhap lai PIN. */
    void rutThe();

    /** Doi sang the trang khac (chi gia lap). */
    void theMoi();

    String moTa();

    // ---- Chi che do gia lap (jCardSim): dau doc giu nhieu the ----
    String CHI_GIA_LAP = "Chỉ dùng được với thẻ giả lập (jCardSim)";

    /** Danh sach the gia lap: so, maThe, dangCam. */
    default java.util.List<java.util.Map<String, Object>> danhSachThe() { throw new LoiThe(400, CHI_GIA_LAP); }

    /** Cam the gia lap so 'so' (the dang cam duoc rut ra, van giu du lieu). */
    default void camThe(int so) { throw new LoiThe(400, CHI_GIA_LAP); }

    /** Rut the ra, dau doc trong. */
    default void rutRa() { throw new LoiThe(400, CHI_GIA_LAP); }
}
