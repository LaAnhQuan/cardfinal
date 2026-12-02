package thesac;

import javacard.framework.*;

// Ho so khach hang 128 byte.
// Moc 1: luu ban ro. Moc 2: ma hoa AES bang khoa K.
public class HoSo
{
	private byte[] duLieu;

	HoSo()
	{
		duLieu = new byte[Ma.DAI_HO_SO];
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
