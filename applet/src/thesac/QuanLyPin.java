package thesac;

import javacard.framework.*;

// PIN va khoa K da boc. The CHI co PIN (khong co PUK).
// K (master key) dung ma hoa ho so; K duoc boc bang khoa dan xuat tu PIN.
// PIN dung -> mo hopPin, K nam trong ram (tu xoa khi bo chon applet).
public class QuanLyPin
{
	// PIN mac dinh khi phat hanh: "111111". Lan dau dung bat buoc doi (trang thai CHO_DOI_PIN).
	static final byte[] PIN_MAC_DINH = { '1', '1', '1', '1', '1', '1' };

	private OwnerPIN pin;   // 5 lan thu, 6 chu so
	private byte[] saltPin, hopPin;
	private MatMa matMa;
	// Dot 2: ban du phong K = RSA(khoa cong khai server, K), tao luc ISSUE. Chi server mo duoc.
	private byte[] duPhong;
	// Dot 2, RAM (xoa khi bo chon): [0] buoc (0 chua, 1 da cap nonce, 2 da nhan K moi) | nonce 16 | K moi 128
	private byte[] khoiPhuc;
	private static final short VT_KP_NONCE = 1;
	private static final short VT_KP_KHOA = 17;
	// REVOKE, RAM: [0] 1 = da cap nonce | nonce 16. Moi nonce thu mot lan.
	private byte[] thuHoi;

	QuanLyPin(MatMa matMa)
	{
		this.matMa = matMa;
		pin = new OwnerPIN((byte) 5, (byte) Ma.DAI_PIN);
		saltPin = new byte[16];
		hopPin = new byte[16];
		duPhong = new byte[Ma.DAI_KHOA_RSA];
		khoiPhuc = JCSystem.makeTransientByteArray((short) 145, JCSystem.CLEAR_ON_DESELECT);
		thuHoi = JCSystem.makeTransientByteArray((short) 17, JCSystem.CLEAR_ON_DESELECT);
	}

	// ===== Thu hoi the de tai su dung (REVOKE) =====

	// GET_REVOKE_NONCE: nonce moi vao buf[0..16).
	short layNonceThuHoi(byte[] buf)
	{
		matMa.ngauNhien(thuHoi, (short) 1, Ma.DAI_NONCE);
		thuHoi[0] = 1;
		Util.arrayCopyNonAtomic(thuHoi, (short) 1, buf, (short) 0, Ma.DAI_NONCE);
		return Ma.DAI_NONCE;
	}

	// REVOKE: kiem chu ky server tren "EVX1" | ma the | nonce. Chua cap nonce -> 6985; sai -> 6982.
	// Nonce bi xoa du dung hay sai: thu lai phai xin nonce moi.
	void kiemThuHoi(byte[] maThe, byte[] buf, short vtChuKy)
	{
		if (thuHoi[0] != 1) ISOException.throwIt(Ma.SW_SAI_TRANG_THAI);
		thuHoi[0] = 0;
		boolean dung = matMa.kiemChuKyServer(MatMa.NHAN_THU_HOI, maThe, thuHoi, (short) 1, Ma.DAI_NONCE, buf, vtChuKy);
		Util.arrayFillNonAtomic(thuHoi, (short) 0, (short) 17, (byte) 0);
		if (!dung) ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
	}

	// Xoa hop K va ban du phong: K mat vinh vien, ho so va anh da ma khong con mo duoc ("xoa bang mat ma").
	// Goi SAU khi trang thai da ve CHUA_PHAT_HANH.
	void xoaKhoa()
	{
		Util.arrayFillNonAtomic(hopPin, (short) 0, (short) 16, (byte) 0);
		Util.arrayFillNonAtomic(saltPin, (short) 0, (short) 16, (byte) 0);
		Util.arrayFillNonAtomic(duPhong, (short) 0, Ma.DAI_KHOA_RSA, (byte) 0);
		pin.reset();
	}

	// Dat PIN mac dinh 111111; sinh salt va K moi; boc K bang khoa tu PIN. Dung luc ISSUE.
	void khoiTao()
	{
		pin.update(PIN_MAC_DINH, (short) 0, (byte) Ma.DAI_PIN);  // update cung dat lai so lan thu
		matMa.ngauNhien(saltPin, (short) 0, (short) 16);
		matMa.ngauNhien(matMa.ram, MatMa.VT_K, (short) 16);     // K
		matMa.bocK(PIN_MAC_DINH, (short) 0, Ma.DAI_PIN, saltPin, (short) 0, hopPin, (short) 0);
		matMa.maDuPhong(duPhong, (short) 0);                     // ban du phong cho admin khoi phuc
		matMa.xoaRam();                                          // xoa K
	}

	// ===== Dot 2: admin khoi phuc khi quen PIN =====

	// GET_RECOVERY: sinh nonce moi, ghi nonce 16 | ban du phong 128 vao buf[0..144). Moi nonce dung mot lan.
	short layDuPhong(byte[] buf)
	{
		matMa.ngauNhien(khoiPhuc, VT_KP_NONCE, Ma.DAI_NONCE);
		khoiPhuc[0] = 1;
		Util.arrayCopyNonAtomic(khoiPhuc, VT_KP_NONCE, buf, (short) 0, Ma.DAI_NONCE);
		Util.arrayCopyNonAtomic(duPhong, (short) 0, buf, Ma.DAI_NONCE, Ma.DAI_KHOA_RSA);
		return Ma.DAI_KHOI_PHUC;
	}

	// RESTORE_KEY phan 1: nhan "K ma bang khoa cong khai cua the" (128 byte). Can da GET_RECOVERY.
	void nhanKhoaMoi(byte[] buf, short vt)
	{
		if (khoiPhuc[0] != 1) ISOException.throwIt(Ma.SW_SAI_TRANG_THAI);
		Util.arrayCopyNonAtomic(buf, vt, khoiPhuc, VT_KP_KHOA, Ma.DAI_KHOA_RSA);
		khoiPhuc[0] = 2;
	}

	// RESTORE_KEY phan 2: kiem chu ky server, giai K, boc K bang PIN 111111 (salt moi) vao ram.
	// Chi thu MOT lan cho moi nonce: sai la phai GET_RECOVERY lai. Chua ghi gi vao EEPROM.
	void chuanBiKhoiPhuc(byte[] maThe, byte[] buf, short vtChuKy)
	{
		if (khoiPhuc[0] != 2) ISOException.throwIt(Ma.SW_SAI_TRANG_THAI);
		khoiPhuc[0] = 0;
		if (!matMa.kiemChuKyServer(MatMa.NHAN_KHOI_PHUC, maThe, khoiPhuc, VT_KP_NONCE,
				(short) (Ma.DAI_NONCE + Ma.DAI_KHOA_RSA), buf, vtChuKy)
			|| !matMa.giaiKhoaMoi(khoiPhuc, VT_KP_KHOA)) {
			Util.arrayFillNonAtomic(khoiPhuc, (short) 0, (short) 145, (byte) 0);
			ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
		}
		Util.arrayFillNonAtomic(khoiPhuc, (short) 0, (short) 145, (byte) 0);
		byte[] ram = matMa.ram;
		matMa.ngauNhien(ram, MatMa.VT_SALT_MOI, (short) 16);
		matMa.bocK(PIN_MAC_DINH, (short) 0, Ma.DAI_PIN, ram, MatMa.VT_SALT_MOI, ram, MatMa.VT_HOP_MOI);
	}

	// Ghi ket qua khoi phuc. Goi TRONG giao dich cua applet (cung luc doi trang thai sang CHO_DOI_PIN).
	// pin.update dat lai PIN 111111 va mo khoa (so lan thu ve 5).
	void ghiKhoiPhuc()
	{
		byte[] ram = matMa.ram;
		Util.arrayCopy(ram, MatMa.VT_SALT_MOI, saltPin, (short) 0, (short) 16);
		Util.arrayCopy(ram, MatMa.VT_HOP_MOI, hopPin, (short) 0, (short) 16);
		pin.update(PIN_MAC_DINH, (short) 0, (byte) Ma.DAI_PIN);
	}

	// PIN dung: tra true va mo K vao ram. Sai: tru 1 lan thu, tra false.
	boolean kiemPin(byte[] buf, short vt)
	{
		if (!pin.check(buf, vt, (byte) Ma.DAI_PIN)) return false;
		matMa.moK(buf, vt, Ma.DAI_PIN, saltPin, hopPin);
		return true;
	}

	// Dat PIN moi. Can K dang nam trong ram (vua kiemPin xong).
	// Salt moi va hop moi tinh truoc trong ram, roi ghi ca 3 thu trong MOT giao dich:
	// mat dien giua chung thi giu nguyen PIN cu, khong mat K.
	void datPinMoi(byte[] buf, short vt)
	{
		byte[] ram = matMa.ram;
		matMa.ngauNhien(ram, MatMa.VT_SALT_MOI, (short) 16);
		matMa.bocK(buf, vt, Ma.DAI_PIN, ram, MatMa.VT_SALT_MOI, ram, MatMa.VT_HOP_MOI);

		JCSystem.beginTransaction();
		Util.arrayCopy(ram, MatMa.VT_SALT_MOI, saltPin, (short) 0, (short) 16);
		Util.arrayCopy(ram, MatMa.VT_HOP_MOI, hopPin, (short) 0, (short) 16);
		pin.update(buf, vt, (byte) Ma.DAI_PIN);
		JCSystem.commitTransaction();

		Util.arrayFillNonAtomic(ram, MatMa.VT_SALT_MOI, (short) 32, (byte) 0);
		pin.check(buf, vt, (byte) Ma.DAI_PIN); // coi nhu da xac thuc bang PIN moi
	}

	// Quen PIN da nhap. OwnerPIN chi tu quen khi reset the, khong tu quen khi SELECT lai,
	// nen applet goi ham nay trong select() va deselect().
	void dangXuat()
	{
		pin.reset();
		matMa.xoaRam(); // xoa K
	}

	boolean daXacThuc() { return pin.isValidated(); }
	byte soLanPin() { return pin.getTriesRemaining(); }

	// Chi gom chu so '0'..'9'
	// Ma the: 12 chu so va chu so cuoi la so kiem tra Luhn (tu phai sang, nhan doi cac chu so o vi tri chan).
	static boolean laMaThe(byte[] buf, short vt)
	{
		if (!laChuSo(buf, vt, Ma.DAI_MA_THE)) return false;
		short tong = 0;
		for (short i = 0; i < Ma.DAI_MA_THE; i++) {
			short c = (short) (buf[(short) (vt + Ma.DAI_MA_THE - 1 - i)] - (byte) '0');
			if ((short) (i & 1) == 1) {
				c = (short) (c * 2);
				if (c > 9) c = (short) (c - 9);
			}
			tong = (short) (tong + c);
		}
		return (short) (tong % 10) == 0;
	}

	static boolean laChuSo(byte[] buf, short vt, short dai)
	{
		for (short i = 0; i < dai; i++) {
			byte c = buf[(short) (vt + i)];
			if (c < (byte) '0' || c > (byte) '9') return false;
		}
		return true;
	}
}
