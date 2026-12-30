package org.catrobat.catroid.uwu;

import android.content.Context;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;

/** A chave que assina os jogos. Sem ela não dá para atualizar um jogo já instalado. */
public final class UwuChave {

	public final PrivateKey privada;
	public final X509Certificate certificado;

	private UwuChave(PrivateKey privada, X509Certificate certificado) {
		this.privada = privada;
		this.certificado = certificado;
	}

	public static File arquivo(Context context) {
		return new File(context.getFilesDir(), "uwu_chave.bin");
	}

	public static UwuChave carregar(Context context)
			throws IOException, GeneralSecurityException {
		File arquivo = arquivo(context);
		if (!arquivo.exists()) {
			criar(arquivo);
		}
		return ler(arquivo);
	}

	/** Falha se o arquivo não for uma chave do uwucode */
	public static UwuChave ler(File arquivo) throws IOException, GeneralSecurityException {
		try (DataInputStream entrada = new DataInputStream(new FileInputStream(arquivo))) {
			byte[] chave = new byte[entrada.readInt()];
			entrada.readFully(chave);
			byte[] cert = new byte[entrada.readInt()];
			entrada.readFully(cert);
			return new UwuChave(
					KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(chave)),
					(X509Certificate) CertificateFactory.getInstance("X.509")
							.generateCertificate(new ByteArrayInputStream(cert)));
		}
	}

	private static void criar(File arquivo) throws IOException, GeneralSecurityException {
		KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
		gerador.initialize(2048);
		KeyPair par = gerador.generateKeyPair();

		// certificado X.509 montado à mão, no formato DER
		byte[] algoritmo = der(0x30, new byte[] {6, 9, 0x2a, (byte) 0x86, 0x48, (byte) 0x86,
				(byte) 0xf7, 0x0d, 1, 1, 11, 5, 0});
		byte[] nome = der(0x30, der(0x31, der(0x30, new byte[] {6, 3, 0x55, 4, 3},
				der(0x0c, "uwucode".getBytes(StandardCharsets.UTF_8)))));
		byte[] validade = der(0x30, der(0x17, "200101000000Z".getBytes(StandardCharsets.US_ASCII)),
				der(0x18, "20700101000000Z".getBytes(StandardCharsets.US_ASCII)));
		byte[] corpo = der(0x30, der(0xa0, der(0x02, new byte[] {2})),
				der(0x02, BigInteger.valueOf(System.currentTimeMillis()).toByteArray()),
				algoritmo, nome, validade, nome, par.getPublic().getEncoded());
		Signature assinatura = Signature.getInstance("SHA256withRSA");
		assinatura.initSign(par.getPrivate());
		assinatura.update(corpo);
		byte[] cert = der(0x30, corpo, algoritmo, der(0x03, new byte[] {0}, assinatura.sign()));

		try (DataOutputStream saida = new DataOutputStream(new FileOutputStream(arquivo))) {
			byte[] chave = par.getPrivate().getEncoded();
			saida.writeInt(chave.length);
			saida.write(chave);
			saida.writeInt(cert.length);
			saida.write(cert);
		}
	}

	private static byte[] der(int tipo, byte[]... partes) throws IOException {
		ByteArrayOutputStream corpo = new ByteArrayOutputStream();
		for (byte[] parte : partes) {
			corpo.write(parte);
		}
		ByteArrayOutputStream saida = new ByteArrayOutputStream();
		saida.write(tipo);
		int n = corpo.size();
		if (n < 128) {
			saida.write(n);
		} else if (n < 256) {
			saida.write(0x81);
			saida.write(n);
		} else {
			saida.write(0x82);
			saida.write(n >> 8);
			saida.write(n & 0xff);
		}
		saida.write(corpo.toByteArray());
		return saida.toByteArray();
	}
}
