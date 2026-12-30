package org.catrobat.catroid.uwu;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Troca pacote, nome e versão no AndroidManifest.xml binário de um APK. */
final class UwuManifesto {

	private static final int LABEL = 0x01010001;
	private static final int VERSION_CODE = 0x0101021b;
	private static final int VERSION_NAME = 0x0101021c;

	private UwuManifesto() {
	}

	static byte[] editar(byte[] xml, String pacote, String nome, int numero, String versao)
			throws IOException {
		ByteBuffer b = ByteBuffer.wrap(xml).order(ByteOrder.LITTLE_ENDIAN);
		int inicio = 8;
		if (b.getShort(inicio) != 0x0001) {
			throw new IOException("manifesto inesperado");
		}
		int tamanhoPool = b.getInt(inicio + 4);
		int quantos = b.getInt(inicio + 8);
		boolean utf8 = (b.getInt(inicio + 16) & 0x100) != 0;
		int dados = inicio + b.getInt(inicio + 20);
		List<String> textos = new ArrayList<>();
		for (int i = 0; i < quantos; i++) {
			int p = dados + b.getInt(inicio + 28 + i * 4);
			if (utf8) {
				p += (xml[p] & 0x80) != 0 ? 2 : 1;
				int n = xml[p] & 0xff;
				if ((n & 0x80) != 0) {
					n = ((n & 0x7f) << 8) | (xml[++p] & 0xff);
				}
				textos.add(new String(xml, p + 1, n, StandardCharsets.UTF_8));
			} else {
				int n = b.getShort(p) & 0xffff;
				textos.add(new String(xml, p + 2, n * 2, StandardCharsets.UTF_16LE));
			}
		}

		byte[] resto = new byte[xml.length - inicio - tamanhoPool];
		System.arraycopy(xml, inicio + tamanhoPool, resto, 0, resto.length);
		ByteBuffer r = ByteBuffer.wrap(resto).order(ByteOrder.LITTLE_ENDIAN);

		int[] ids = new int[0];
		String antigo = null;
		int p = 0;
		while (p < resto.length) {
			int tipo = r.getShort(p) & 0xffff;
			int tamanho = r.getInt(p + 4);
			if (tipo == 0x0180) {
				ids = new int[(tamanho - 8) / 4];
				for (int i = 0; i < ids.length; i++) {
					ids[i] = r.getInt(p + 8 + i * 4);
				}
			} else if (tipo == 0x0102) {
				String elemento = textos.get(r.getInt(p + 20));
				int base = p + 16 + (r.getShort(p + 24) & 0xffff);
				int passo = r.getShort(p + 26) & 0xffff;
				int total = r.getShort(p + 28) & 0xffff;
				boolean principal = false;
				for (int i = 0; i < total; i++) {
					int a = base + i * passo;
					if ("name".equals(textos.get(r.getInt(a + 4))) && r.getInt(a + 8) >= 0
							&& textos.get(r.getInt(a + 8)).endsWith(".MainMenuActivity")) {
						principal = true;
					}
				}
				for (int i = 0; i < total; i++) {
					int a = base + i * passo;
					int indice = r.getInt(a + 4);
					int id = indice < ids.length ? ids[indice] : 0;
					if ("manifest".equals(elemento) && "package".equals(textos.get(indice))) {
						antigo = textos.get(r.getInt(a + 8));
					} else if (id == VERSION_CODE) {
						r.putInt(a + 8, -1);
						r.put(a + 15, (byte) 0x10);
						r.putInt(a + 16, numero);
					} else if (id == VERSION_NAME) {
						texto(r, a, textos, versao);
					} else if (id == LABEL && ("application".equals(elemento) || principal)) {
						texto(r, a, textos, nome);
					}
				}
			}
			p += tamanho;
		}
		if (antigo == null) {
			throw new IOException("pacote do modelo não encontrado");
		}
		for (int i = 0; i < textos.size(); i++) {
			String t = textos.get(i);
			if (t.equals(antigo) || t.startsWith(antigo + ".")) {
				textos.set(i, pacote + t.substring(antigo.length()));
			}
		}

		byte[] pool = montarPool(textos, utf8);
		ByteBuffer saida = ByteBuffer.allocate(8 + pool.length + resto.length)
				.order(ByteOrder.LITTLE_ENDIAN);
		saida.put(xml, 0, 4).putInt(8 + pool.length + resto.length).put(pool).put(resto);
		return saida.array();
	}

	private static void texto(ByteBuffer r, int atributo, List<String> textos, String valor) {
		int indice = textos.size();
		textos.add(valor);
		r.putInt(atributo + 8, indice);
		r.put(atributo + 15, (byte) 0x03);
		r.putInt(atributo + 16, indice);
	}

	private static byte[] montarPool(List<String> textos, boolean utf8) throws IOException {
		ByteArrayOutputStream dados = new ByteArrayOutputStream();
		int[] posicoes = new int[textos.size()];
		for (int i = 0; i < textos.size(); i++) {
			posicoes[i] = dados.size();
			String t = textos.get(i);
			if (utf8) {
				byte[] bytes = t.getBytes(StandardCharsets.UTF_8);
				tamanho8(dados, t.length());
				tamanho8(dados, bytes.length);
				dados.write(bytes);
				dados.write(0);
			} else {
				dados.write(t.length() & 0xff);
				dados.write((t.length() >> 8) & 0xff);
				dados.write(t.getBytes(StandardCharsets.UTF_16LE));
				dados.write(0);
				dados.write(0);
			}
		}
		while (dados.size() % 4 != 0) {
			dados.write(0);
		}
		int cabecalho = 28 + textos.size() * 4;
		ByteBuffer b = ByteBuffer.allocate(cabecalho + dados.size()).order(ByteOrder.LITTLE_ENDIAN);
		b.putShort((short) 1).putShort((short) 28).putInt(cabecalho + dados.size());
		b.putInt(textos.size()).putInt(0).putInt(utf8 ? 0x100 : 0).putInt(cabecalho).putInt(0);
		for (int posicao : posicoes) {
			b.putInt(posicao);
		}
		b.put(dados.toByteArray());
		return b.array();
	}

	private static void tamanho8(ByteArrayOutputStream saida, int n) {
		if (n > 127) {
			saida.write((n >> 8) | 0x80);
		}
		saida.write(n & 0xff);
	}
}
