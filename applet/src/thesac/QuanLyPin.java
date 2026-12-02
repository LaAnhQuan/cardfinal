package thesac;

import javacard.framework.*;

// PIN, PUK va khoa K da boc.
// K dung ma hoa ho so; K duoc boc 2 lan: bang khoa tu PIN va bang khoa tu PUK.
// PIN dung -> mo hopPin, K nam trong ram (tu xoa khi bo chon applet).
public class QuanLyPin
{
	private OwnerPIN pin;   // 5 lan thu, 6 chu so
	private OwnerPIN puk;   // 10 lan thu, 12 chu so
	private byte[] saltPin, saltPuk, hopPin, hopPuk;
	private MatMa matMa;

	QuanLyPin(MatMa matMa)
	{
		this.matMa = matMa;
		pin = new OwnerPIN((byte) 5, (byte) Ma.DAI_PIN);
		puk = new OwnerPIN((byte) 10, (byte) Ma.DAI_PUK);
		saltPin = new byte[16];
		saltPuk = new byte[16];
		hopPin = new byte[16];
		hopPuk = new byte[16];
	}

	// Dat PIN, PUK moi; sinh salt va K moi; boc K. Dung luc ISSUE.
	void khoiTao(byte[] buf, short vtPin, short vtPuk)
	{
		pin.update(buf, vtPin, (byte) Ma.DAI_PIN);  // update cung dat lai so lan thu
		puk.update(buf, vtPuk, (byte) Ma.DAI_PUK);
		matMa.ngauNhien(saltPin, (short) 0, (short) 16);
		matMa.ngauNhien(saltPuk, (short) 0, (short) 16);
		matMa.ngauNhien(matMa.ram, MatMa.VT_K, (short) 16);     // K
		matMa.bocK(buf, vtPin, Ma.DAI_PIN, saltPin, (short) 0, hopPin, (short) 0);
		matMa.bocK(buf, vtPuk, Ma.DAI_PUK, saltPuk, (short) 0, hopPuk, (short) 0);
		matMa.xoaRam();                                          // xoa K
	}

	// PIN dung: tra true va mo K vao ram. Sai: tru 1 lan thu, tra false.
	boolean kiemPin(byte[] buf, short vt)
	{
		if (!pin.check(buf, vt, (byte) Ma.DAI_PIN)) return false;
		matMa.moK(buf, vt, Ma.DAI_PIN, saltPin, hopPin);
		return true;
	}

	// PUK dung: tra true va mo K vao ram.
	boolean kiemPuk(byte[] buf, short vt)
	{
		if (!puk.check(buf, vt, (byte) Ma.DAI_PUK)) return false;
		matMa.moK(buf, vt, Ma.DAI_PUK, saltPuk, hopPuk);
		return true;
	}

	// Dat PIN moi. Can K dang nam trong ram (vua kiemPin hoac kiemPuk xong).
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
		puk.reset();
		matMa.xoaRam(); // xoa K
	}

	boolean daXacThuc() { return pin.isValidated(); }
	byte soLanPin() { return pin.getTriesRemaining(); }
	byte soLanPuk() { return puk.getTriesRemaining(); }

	// Chi gom chu so '0'..'9'
	static boolean laChuSo(byte[] buf, short vt, short dai)
	{
		for (short i = 0; i < dai; i++) {
			byte c = buf[(short) (vt + i)];
			if (c < (byte) '0' || c > (byte) '9') return false;
		}
		return true;
	}
}
