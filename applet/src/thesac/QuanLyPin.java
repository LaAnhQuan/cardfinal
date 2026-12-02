package thesac;

import javacard.framework.*;

// PIN, PUK va khoa K da boc.
// K dung ma hoa ho so; K duoc boc 2 lan: bang khoa tu PIN va bang khoa tu PUK.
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
		matMa.ngauNhien(matMa.ram, (short) 64, (short) 16);     // K
		matMa.bocK(buf, vtPin, Ma.DAI_PIN, saltPin, hopPin);
		matMa.bocK(buf, vtPuk, Ma.DAI_PUK, saltPuk, hopPuk);
		matMa.xoaRam();                                          // xoa K
	}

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
