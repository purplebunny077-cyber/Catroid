package org.catrobat.catroid.uwu;

import android.content.Context;
import android.content.SharedPreferences;

import org.catrobat.catroid.ProjectManager;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Plugins do uwucode: tudo o que está na pasta files/plugins do app. */
public final class UwuPlugins {

	public static final String FIM = ".uwuplugin";

	public static class Plugin {
		public String id;
		public String nome;
		public String efeito;
		public float forca = 1;
		/** só nos plugins .lua */
		public File arquivo;
	}

	/** Força de cada efeito ligado no projeto aberto */
	public static class Efeitos {
		public float gelatina;
		public float profundidade;
		public final List<File> lua = new ArrayList<>();
	}

	private static Efeitos guardados = new Efeitos();
	private static long lidoEm = 0;

	private UwuPlugins() {
	}

	/** Android/data/com.uwucode.app/files/plugins */
	public static File pasta(Context context) {
		File base = context.getExternalFilesDir(null);
		return new File(base != null ? base : context.getFilesDir(), "plugins");
	}

	/** Coloca na pasta os plugins que vêm no app, uma única vez cada */
	private static void criarDoApp(Context context) {
		criar(context, "gelatina", "Gelatina");
		criar(context, "profundidade", "Profundidade");
	}

	private static void criar(Context context, String id, String nome) {
		SharedPreferences prefs = context.getSharedPreferences("uwu_plugins", Context.MODE_PRIVATE);
		if (prefs.getBoolean(id, false)) {
			// já foi criado; se a pessoa apagou, continua apagado
			return;
		}
		pasta(context).mkdirs();
		try (ZipOutputStream zip = new ZipOutputStream(
				new FileOutputStream(new File(pasta(context), id + FIM)))) {
			zip.putNextEntry(new ZipEntry("plugin.json"));
			String json = "{\"nome\": \"" + nome + "\", \"efeito\": \"" + id + "\", \"forca\": 1}";
			zip.write(json.getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
		} catch (IOException e) {
			return;
		}
		prefs.edit().putBoolean(id, true).apply();
	}

	public static List<Plugin> todos(Context context) {
		criarDoApp(context);
		List<Plugin> lista = new ArrayList<>();
		File[] arquivos = pasta(context).listFiles();
		if (arquivos != null) {
			Arrays.sort(arquivos);
			for (File arquivo : arquivos) {
				String nome = arquivo.getName();
				if (nome.endsWith(".lua")) {
					Plugin p = new Plugin();
					p.id = nome;
					p.nome = nome.substring(0, nome.length() - 4) + " (Lua)";
					p.efeito = "lua";
					p.arquivo = arquivo;
					lista.add(p);
					continue;
				}
				if (!nome.endsWith(FIM)) {
					continue;
				}
				try (InputStream entrada = new FileInputStream(arquivo)) {
					Plugin p = ler(entrada);
					if (p != null) {
						p.id = nome.substring(0, nome.length() - FIM.length());
						lista.add(p);
					}
				} catch (IOException ignored) {
					// arquivo estragado não aparece
				}
			}
		}
		return lista;
	}

	/** null se não for um plugin válido */
	public static Plugin ler(InputStream entrada) {
		try {
			ZipInputStream zip = new ZipInputStream(entrada);
			ZipEntry item;
			while ((item = zip.getNextEntry()) != null) {
				if (!"plugin.json".equals(item.getName())) {
					continue;
				}
				ByteArrayOutputStream saida = new ByteArrayOutputStream();
				byte[] bloco = new byte[4096];
				int n;
				while ((n = zip.read(bloco)) > 0 && saida.size() < 65536) {
					saida.write(bloco, 0, n);
				}
				JSONObject json = new JSONObject(new String(saida.toByteArray(), StandardCharsets.UTF_8));
				Plugin p = new Plugin();
				p.nome = json.getString("nome");
				p.efeito = json.getString("efeito");
				p.forca = (float) Math.max(0, Math.min(5, json.optDouble("forca", 1)));
				boolean conhecido = "gelatina".equals(p.efeito) || "profundidade".equals(p.efeito);
				return conhecido ? p : null;
			}
		} catch (Exception e) {
			return null;
		}
		return null;
	}

	private static File arquivoDoProjeto() {
		return new File(ProjectManager.getInstance().getCurrentProject().getDirectory(),
				"uwu_plugins.txt");
	}

	public static Set<String> doProjeto() {
		Set<String> ids = new LinkedHashSet<>();
		try {
			File arquivo = arquivoDoProjeto();
			byte[] dados = new byte[(int) arquivo.length()];
			try (FileInputStream entrada = new FileInputStream(arquivo)) {
				int lido = entrada.read(dados);
				if (lido > 0) {
					for (String linha : new String(dados, 0, lido, StandardCharsets.UTF_8).split("\n")) {
						ids.add(linha);
					}
				}
			}
		} catch (Exception ignored) {
			// projeto sem plugins
		}
		return ids;
	}

	public static void salvarDoProjeto(Set<String> ids) {
		try (FileOutputStream saida = new FileOutputStream(arquivoDoProjeto())) {
			StringBuilder texto = new StringBuilder();
			for (String id : ids) {
				texto.append(id).append('\n');
			}
			saida.write(texto.toString().getBytes(StandardCharsets.UTF_8));
		} catch (IOException ignored) {
			// sem espaço ou sem projeto
		}
		lidoEm = 0;
	}

	/** Lê no máximo uma vez por segundo, porque é chamado a cada quadro */
	public static Efeitos ativos(Context context) {
		long agora = System.currentTimeMillis();
		if (agora - lidoEm > 1000) {
			Efeitos novos = new Efeitos();
			try {
				Set<String> ligados = doProjeto();
				for (Plugin p : todos(context)) {
					if (!ligados.contains(p.id)) {
						continue;
					}
					if ("lua".equals(p.efeito)) {
						novos.lua.add(p.arquivo);
					} else if ("gelatina".equals(p.efeito)) {
						novos.gelatina += p.forca;
					} else {
						novos.profundidade += p.forca;
					}
				}
			} catch (Exception ignored) {
				// sem plugins
			}
			guardados = novos;
			lidoEm = agora;
		}
		return guardados;
	}
}
