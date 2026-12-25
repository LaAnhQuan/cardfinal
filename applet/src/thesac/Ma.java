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
	byte INS_AUTHENTICATE = (byte) 0x04; // moc 2: the ky so ngau nhien (TK moc 2 ghi 30, doi vi 30 la GET_BALANCE)
	byte INS_VERIFY_PIN    = (byte) 0x10;
	byte INS_CHANGE_PIN    = (byte) 0x11;
	// 0x12 (UNBLOCK_PIN bang PUK) da bo: the chi co PIN. Quen PIN -> admin khoi phuc (dot 2).
	byte INS_READ_PROFILE  = (byte) 0x20;
	byte INS_WRITE_PROFILE = (byte) 0x21;
	byte INS_WRITE_PHOTO   = (byte) 0x22; // P1P2 = vi tri
	byte INS_READ_PHOTO    = (byte) 0x23; // P1P2 = vi tri
	// Sau hop 16/12, dot 2: admin khoi phuc khi quen PIN (lay lai master key K tu ban du phong)
	byte INS_GET_RECOVERY  = (byte) 0x50; // -> nonce 16 | ban du phong 128 (K ma bang khoa server)
	byte INS_RESTORE_KEY   = (byte) 0x51; // P1=01: K ma bang khoa the 128; P1=02: chu ky server 128
	byte INS_GET_REVOKE_NONCE = (byte) 0x52; // -> nonce 16 (dung mot lan cho REVOKE)
	byte INS_REVOKE        = (byte) 0x53; // chu ky server 128 tren "EVX1" | ma the 12 | nonce 16 -> the trang
	// Moc 3 buoc 1: vi va phien sac (specs/002-vi-phien-sac/contracts/apdu.md)
	byte INS_GET_BALANCE      = (byte) 0x30;
	byte INS_TOPUP            = (byte) 0x32;
	byte INS_BEGIN_SESSION    = (byte) 0x40;
	byte INS_END_SESSION      = (byte) 0x41;
	byte INS_GET_SESSION      = (byte) 0x42;
	byte INS_GET_LAST_RECEIPT = (byte) 0x43;

	// Trang thai the
	byte CHUA_PHAT_HANH = (byte) 0x00;
	byte CHO_DOI_PIN    = (byte) 0x01;
	byte HOAT_DONG      = (byte) 0x02;
	byte KHOA           = (byte) 0x03;

	// Do dai (byte)
	short DAI_MA_THE   = 12;  // 12 chu so: tinh 3 | nam 2 | so thu tu 6 | kiem tra Luhn 1
	short DAI_NONCE    = 16;  // so ngau nhien cua lan khoi phuc
	short DAI_KHOI_PHUC = 144; // tra ve cua GET_RECOVERY: nonce 16 | ban du phong 128
	short DAI_KHOA_RSA = 128;
	short DAI_PIN      = 6;
	short DAI_ISSUE    = 140; // ma the 12 | khoa server 128 (PIN mac dinh do the tu dat)
	short DAI_STATUS   = 29;
	short DAI_HO_SO    = 128; // ho ten 64 | SDT 16 | bien so 16 | loai xe 16 | cong sac 16
	short DAI_ANH      = 8192; // anh dai dien JPEG toi da
	short DAI_THACH_THUC = 16; // so ngau nhien R cua AUTHENTICATE
	short DAI_SO         = 4;   // so tien, so du, counter, ma tram, thoi diem
	short DAI_MA         = 8;   // ma lenh nap, ma phien
	short DAI_BIEN_NHAN  = 50;
	short DAI_CHU_KY     = 128;
	short DAI_TRA_BIEN_NHAN = 178; // bien nhan 50 | chu ky 128
	short DAI_TOPUP      = 16;  // so tien 4 | ma lenh 8 | thoi diem 4 (buoc 2: + chu ky 128)
	short DAI_BEGIN      = 16;  // ma phien 8 | ma tram 4 | thoi diem 4
	short DAI_END        = 20;  // ma phien 8 | so tien 4 | Wh 4 | thoi diem 4
	short DAI_GET_SESSION = 17;
	short DAI_GET_BALANCE = 9;

	// Vi tri trong du lieu ISSUE
	short VT_MA_THE    = 0;
	short VT_KHOA_SV   = 12;

	// Ma loi rieng (cac ma khac lay tu ISO7816)
	short SW_SAI_TRANG_THAI = (short) 0x6985;
	short SW_DU_LIEU_SAI    = (short) 0x6A80;
	short SW_CHUA_XAC_THUC  = (short) 0x6982;
	short SW_DA_BI_KHOA     = (short) 0x6983;
	short SW_SAI_PIN        = (short) 0x63C0; // | so lan con lai
	short SW_SO_DU          = (short) 0x6A84; // khong du so du / vuot so du toi da (anh: het bo nho)
	short SW_DA_THUC_HIEN   = (short) 0x6A88; // lenh da lam, bien nhan gan nhat da thay
}
