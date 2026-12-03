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
}
