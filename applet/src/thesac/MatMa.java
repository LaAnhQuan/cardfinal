package thesac;

import javacard.framework.*;
import javacard.security.*;
import javacardx.crypto.Cipher;

// Moi doi tuong mat ma cua the. Tat ca tao MOT LAN trong constructor
// (tao lai luc chay se het RAM - da do o phan 0).
public class MatMa
{
	// Vung RAM dung chung, tu xoa khi bo chon applet.
	// Phan 1a dung: [0..28) dau vao bam, [32..64) ket qua bam, [64..80) khoa K
	byte[] ram;

	private MessageDigest sha;
	private AESKey khoaTam;      // khoa AES tam (KPIN, KPUK), nam trong RAM
	private Cipher aesEcb;
	private RandomData ngauNhien;
	private KeyPair khoaThe;     // cap khoa RSA-1024 cua the
	private RSAPublicKey khoaServer;

	MatMa()
	{
		ram = JCSystem.makeTransientByteArray((short) 128, JCSystem.CLEAR_ON_DESELECT);
		sha = MessageDigest.getInstance(MessageDigest.ALG_SHA_256, false);
		khoaTam = (AESKey) KeyBuilder.buildKey(KeyBuilder.TYPE_AES_TRANSIENT_DESELECT,
			KeyBuilder.LENGTH_AES_128, false);
		aesEcb = Cipher.getInstance(Cipher.ALG_AES_BLOCK_128_ECB_NOPAD, false);
		ngauNhien = RandomData.getInstance(RandomData.ALG_SECURE_RANDOM);
		khoaThe = new KeyPair(KeyPair.ALG_RSA, KeyBuilder.LENGTH_RSA_1024);
		khoaServer = (RSAPublicKey) KeyBuilder.buildKey(KeyBuilder.TYPE_RSA_PUBLIC,
			KeyBuilder.LENGTH_RSA_1024, false);
	}

	void ngauNhien(byte[] dich, short vt, short dai)
	{
		ngauNhien.generateData(dich, vt, dai);
	}

	// hop = AES-ECB(16 byte dau SHA-256(biMat | salt), K). K nam o ram[64..80).
	void bocK(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, byte[] hop)
	{
		Util.arrayCopyNonAtomic(biMat, vtBiMat, ram, (short) 0, daiBiMat);
		Util.arrayCopyNonAtomic(salt, (short) 0, ram, daiBiMat, (short) 16);
		sha.reset();
		sha.doFinal(ram, (short) 0, (short) (daiBiMat + 16), ram, (short) 32);
		khoaTam.setKey(ram, (short) 32);
		aesEcb.init(khoaTam, Cipher.MODE_ENCRYPT);
		aesEcb.doFinal(ram, (short) 64, (short) 16, hop, (short) 0);
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 64, (byte) 0); // xoa bi mat, giu K
		khoaTam.clearKey();
	}

	void xoaRam()
	{
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 128, (byte) 0);
	}

	void datKhoaServer(byte[] buf, short vt)
	{
		khoaServer.setModulus(buf, vt, Ma.DAI_KHOA_RSA);
		ram[0] = (byte) 0x01; // so mu 65537 = 01 00 01
		ram[1] = (byte) 0x00;
		ram[2] = (byte) 0x01;
		khoaServer.setExponent(ram, (short) 0, (short) 3);
		ram[0] = 0;
		ram[2] = 0;
	}

	void sinhKhoaThe()
	{
		khoaThe.genKeyPair();
	}

	// Ghi modulus khoa cong khai cua the vao buf, tra ve so byte
	short layKhoaCongKhai(byte[] buf, short vt)
	{
		return ((RSAPublicKey) khoaThe.getPublic()).getModulus(buf, vt);
	}
}
