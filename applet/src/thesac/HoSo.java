package thesac;

import javacard.framework.*;

// Ho so khach hang 128 byte.
// Moc 1: luu ban ro. Moc 2: ma hoa AES bang khoa K.
public class HoSo
{
	private byte[] duLieu;
	private byte[] anh;      // anh dai dien JPEG
	private short doDaiAnh;  // so byte anh dang co

	HoSo()
	{
		duLieu = new byte[Ma.DAI_HO_SO];
		anh = new byte[Ma.DAI_ANH];
	}

	short doDaiAnh()
	{
		return doDaiAnh;
	}

	// Ghi mot goi anh tai vi tri vt. vt = 0 la bat dau anh moi.
	// Goi phai noi tiep phan da co (vt <= doDaiAnh), khong de lo hong.
	// Kiem tra vt, n o noi goi.
	void ghiAnh(short vt, byte[] buf, short tu, short n)
	{
		if (vt == 0) doDaiAnh = 0;
		Util.arrayCopyNonAtomic(buf, tu, anh, vt, n);
		short cuoi = (short) (vt + n);
		if (cuoi > doDaiAnh) doDaiAnh = cuoi;
	}

	// Doc toi da 'toiDa' byte anh tu vi tri vt. Tra ve so byte da chep (0 neu het anh).
	short docAnh(short vt, byte[] buf, short tu, short toiDa)
	{
		if (vt >= doDaiAnh) return 0;
		short n = (short) (doDaiAnh - vt);
		if (n > toiDa) n = toiDa;
		Util.arrayCopyNonAtomic(anh, vt, buf, tu, n);
		return n;
	}

	// Ghi nguyen khoi: Util.arrayCopy co giao dich, mat dien giua chung thi giu ban cu
	void ghi(byte[] buf, short vt)
	{
		Util.arrayCopy(buf, vt, duLieu, (short) 0, Ma.DAI_HO_SO);
	}

	short doc(byte[] buf, short vt)
	{
		Util.arrayCopyNonAtomic(duLieu, (short) 0, buf, vt, Ma.DAI_HO_SO);
		return Ma.DAI_HO_SO;
	}
}
