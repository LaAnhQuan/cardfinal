package thesac;

// Cac hang so dung chung: ma lenh, trang thai, do dai, ma loi.
// Bang day du: specs/001-phat-hanh-the/contracts/apdu.md
public interface Ma
{
	byte CLA = (byte) 0x80;

	// Ma lenh (INS)
	byte INS_GET_STATUS = (byte) 0x01;
	byte INS_ISSUE      = (byte) 0x02;
	byte INS_GET_PUBKEY = (byte) 0x03;
	byte INS_VERIFY_PIN    = (byte) 0x10;
	byte INS_CHANGE_PIN    = (byte) 0x11;
	byte INS_UNBLOCK_PIN   = (byte) 0x12;
	byte INS_READ_PROFILE  = (byte) 0x20;
	byte INS_WRITE_PROFILE = (byte) 0x21;
	byte INS_WRITE_PHOTO   = (byte) 0x22; // P1P2 = vi tri
	byte INS_READ_PHOTO    = (byte) 0x23; // P1P2 = vi tri

	// Trang thai the
	byte CHUA_PHAT_HANH = (byte) 0x00;
	byte CHO_DOI_PIN    = (byte) 0x01;
	byte HOAT_DONG      = (byte) 0x02;
	byte KHOA           = (byte) 0x03;
	byte KHOA_HAN       = (byte) 0x04;

	// Do dai (byte)
	short DAI_MA_THE   = 8;
	short DAI_KHOA_RSA = 128;
	short DAI_PIN      = 6;
	short DAI_PUK      = 12;
	short DAI_ISSUE    = 154; // ma the 8 | khoa server 128 | PIN 6 | PUK 12
	short DAI_STATUS   = 25;
	short DAI_HO_SO    = 128; // ho ten 64 | SDT 16 | bien so 16 | loai xe 16 | cong sac 16
	short DAI_ANH      = 8192; // anh dai dien JPEG toi da

	// Vi tri trong du lieu ISSUE
	short VT_MA_THE    = 0;
	short VT_KHOA_SV   = 8;
	short VT_PIN       = 136;
	short VT_PUK       = 142;

	// Ma loi rieng (cac ma khac lay tu ISO7816)
	short SW_SAI_TRANG_THAI = (short) 0x6985;
	short SW_DU_LIEU_SAI    = (short) 0x6A80;
	short SW_CHUA_XAC_THUC  = (short) 0x6982;
	short SW_DA_BI_KHOA     = (short) 0x6983;
	short SW_SAI_PIN        = (short) 0x63C0; // | so lan con lai
}
