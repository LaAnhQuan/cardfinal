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

	// Vi tri trong ram
	static final short VT_K        = 64; // khoa K, 16 byte
	static final short VT_SALT_MOI = 80; // salt moi khi doi PIN, 16 byte
	static final short VT_HOP_MOI  = 96; // hop moi khi doi PIN, 16 byte

	// hop = AES-ECB(16 byte dau SHA-256(biMat | salt), K). K nam o ram[64..80).
	void bocK(byte[] biMat, short vtBiMat, short daiBiMat,
		byte[] salt, short vtSalt, byte[] hop, short vtHop)
	{
		datKhoaTam(biMat, vtBiMat, daiBiMat, salt, vtSalt);
		aesEcb.init(khoaTam, Cipher.MODE_ENCRYPT);
		aesEcb.doFinal(ram, VT_K, (short) 16, hop, vtHop);
		khoaTam.clearKey();
	}

	// Nguoc lai bocK: giai hop, dat K vao ram[64..80).
	void moK(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, byte[] hop)
	{
		datKhoaTam(biMat, vtBiMat, daiBiMat, salt, (short) 0);
		aesEcb.init(khoaTam, Cipher.MODE_DECRYPT);
		aesEcb.doFinal(hop, (short) 0, (short) 16, ram, VT_K);
		khoaTam.clearKey();
	}

	// khoaTam = 16 byte dau SHA-256(biMat | salt). Xoa ram[0..64) sau khi dung.
	private void datKhoaTam(byte[] biMat, short vtBiMat, short daiBiMat, byte[] salt, short vtSalt)
	{
		Util.arrayCopyNonAtomic(biMat, vtBiMat, ram, (short) 0, daiBiMat);
		Util.arrayCopyNonAtomic(salt, vtSalt, ram, daiBiMat, (short) 16);
		sha.reset();
		sha.doFinal(ram, (short) 0, (short) (daiBiMat + 16), ram, (short) 32);
		khoaTam.setKey(ram, (short) 32);
		Util.arrayFillNonAtomic(ram, (short) 0, (short) 64, (byte) 0); // xoa bi mat, giu K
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
