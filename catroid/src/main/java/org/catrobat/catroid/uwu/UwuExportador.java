package org.catrobat.catroid.uwu;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.android.apksig.ApkSigner;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Monta e assina o APK de um jogo dentro do celular. */
public final class UwuExportador {

	private static final class Contador extends FilterOutputStream {
		long total;

		Contador(OutputStream saida) {
			super(saida);
		}

		@Override
		public void write(int b) throws IOException {
			out.write(b);
			total++;
		}

		@Override
		public void write(byte[] b, int de, int n) throws IOException {
			out.write(b, de, n);
			total += n;
		}
	}

	private UwuExportador() {
	}

	/** opcoes: nome, pacote, versao, codigo, cor, segundos, icone, loading */
	public static File exportar(Context context, File projeto, String nomeProjeto,
			JSONObject opcoes) throws Exception {
		File modelo = new File(context.getCacheDir(), "modelo.apk");
		try (InputStream entrada = context.getAssets().open("uwu_modelo.apk");
				OutputStream saida = new FileOutputStream(modelo)) {
			copiar(entrada, saida);
		}
		File jogo = new File(context.getCacheDir(), "jogo.zip");
		try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(jogo))) {
			compactar(zip, projeto, "");
		}
		File addons = new File(projeto, "addons");
		byte[] icone = null;
		String nomeIcone = opcoes.optString("icone");
		if (!nomeIcone.isEmpty()) {
			Bitmap b = BitmapFactory.decodeFile(new File(addons, nomeIcone).getPath());
			if (b == null) {
				throw new IOException("o ícone não é uma imagem");
			}
			ByteArrayOutputStream png = new ByteArrayOutputStream();
			Bitmap.createScaledBitmap(b, 432, 432, true).compress(Bitmap.CompressFormat.PNG, 100, png);
			icone = png.toByteArray();
		}

		File semAssinar = new File(context.getCacheDir(), "sem_assinar.apk");
		try (ZipFile origem = new ZipFile(modelo);
				Contador contador = new Contador(new FileOutputStream(semAssinar));
				ZipOutputStream zip = new ZipOutputStream(contador)) {
			Enumeration<? extends ZipEntry> entradas = origem.entries();
			while (entradas.hasMoreElements()) {
				ZipEntry e = entradas.nextElement();
				String n = e.getName();
				if (n.matches("META-INF/[^/]*\\.(SF|RSA|DSA|EC|MF)") || n.startsWith("assets/uwu_")) {
					continue;
				}
				byte[] dados = ler(origem.getInputStream(e));
				if ("AndroidManifest.xml".equals(n)) {
					dados = UwuManifesto.editar(dados, opcoes.getString("pacote"),
							opcoes.getString("nome"), opcoes.getInt("codigo"),
							opcoes.getString("versao"));
				} else if (icone != null && n.matches(
						"res/mipmap[^/]*/(uwu_icone|ic_launcher|ic_launcher_round)\\.png")) {
					dados = icone;
				}
				gravar(zip, contador, n, dados, e.getMethod() == ZipEntry.STORED);
			}
			gravar(zip, contador, "assets/uwu_jogo.zip", ler(new FileInputStream(jogo)), false);
			JSONObject info = new JSONObject().put("projeto", nomeProjeto)
					.put("cor", opcoes.optString("cor", "#000000"))
					.put("segundos", opcoes.optDouble("segundos", 0))
					.put("luaLivre", UwuMotorLua.modoLivre());
			gravar(zip, contador, "assets/uwu_jogo.json",
					info.toString().getBytes(StandardCharsets.UTF_8), false);
			String loading = opcoes.optString("loading");
			if (!loading.isEmpty()) {
				gravar(zip, contador, "assets/uwu_loading",
						ler(new FileInputStream(new File(addons, loading))), false);
			}
			File[] plugins = UwuPlugins.pasta(context).listFiles();
			if (plugins != null) {
				for (File plugin : plugins) {
					if (plugin.isFile()) {
						gravar(zip, contador, "assets/uwu_plugins/" + plugin.getName(),
								ler(new FileInputStream(plugin)), false);
					}
				}
			}
		}

		UwuChave chave = UwuChave.carregar(context);
		File pronto = new File(context.getCacheDir(), "jogo.apk");
		pronto.delete();
		ApkSigner.SignerConfig assinante = new ApkSigner.SignerConfig.Builder("uwu", chave.privada,
				Collections.singletonList(chave.certificado)).build();
		new ApkSigner.Builder(Collections.singletonList(assinante))
				.setInputApk(semAssinar)
				.setOutputApk(pronto)
				.setMinSdkVersion(28)
				.setV1SigningEnabled(false)
				.setV2SigningEnabled(true)
				.build()
				.sign();
		semAssinar.delete();
		modelo.delete();
		jogo.delete();
		return pronto;
	}

	/** Arquivos sem compressão precisam começar em posição alinhada */
	private static void gravar(ZipOutputStream zip, Contador contador, String nome, byte[] dados,
			boolean semCompressao) throws IOException {
		ZipEntry e = new ZipEntry(nome);
		if (semCompressao) {
			CRC32 crc = new CRC32();
			crc.update(dados);
			e.setMethod(ZipEntry.STORED);
			e.setSize(dados.length);
			e.setCompressedSize(dados.length);
			e.setCrc(crc.getValue());
			zip.flush();
			int alinhar = nome.endsWith(".so") ? 16384 : 4;
			long inicio = contador.total + 30 + nome.getBytes(StandardCharsets.UTF_8).length;
			int falta = (int) ((alinhar - inicio % alinhar) % alinhar);
			if (falta > 0) {
				while (falta < 6) {
					falta += alinhar;
				}
				byte[] extra = new byte[falta];
				extra[0] = 0x35;
				extra[1] = (byte) 0xd9;
				extra[2] = (byte) ((falta - 4) & 0xff);
				extra[3] = (byte) ((falta - 4) >> 8);
				extra[4] = (byte) (alinhar & 0xff);
				extra[5] = (byte) (alinhar >> 8);
				e.setExtra(extra);
			}
		}
		zip.putNextEntry(e);
		zip.write(dados);
		zip.closeEntry();
	}

	private static void compactar(ZipOutputStream zip, File pasta, String caminho)
			throws IOException {
		File[] arquivos = pasta.listFiles();
		if (arquivos == null) {
			return;
		}
		for (File f : arquivos) {
			if (f.isDirectory()) {
				compactar(zip, f, caminho + f.getName() + "/");
			} else {
				zip.putNextEntry(new ZipEntry(caminho + f.getName()));
				try (InputStream entrada = new FileInputStream(f)) {
					copiar(entrada, zip);
				}
				zip.closeEntry();
			}
		}
	}

	private static byte[] ler(InputStream entrada) throws IOException {
		try (InputStream fechar = entrada) {
			ByteArrayOutputStream saida = new ByteArrayOutputStream();
			copiar(fechar, saida);
			return saida.toByteArray();
		}
	}

	public static void copiar(InputStream entrada, OutputStream saida) throws IOException {
		byte[] bloco = new byte[65536];
		int n;
		while ((n = entrada.read(bloco)) > 0) {
			saida.write(bloco, 0, n);
		}
	}
}
