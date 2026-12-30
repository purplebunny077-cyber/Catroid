package org.catrobat.catroid.uwu;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tela "Exportar APK". */
public final class UwuTelaExportar {

	public static final int SALVAR_APK = 31;
	public static final int SALVAR_CHAVE = 32;
	public static final int ABRIR_CHAVE = 33;

	/** Quem abre o seletor de arquivos do Android */
	public interface Abrir {
		void abrir(Intent intent, int pedido);
	}

	private static File apkPronto;

	private UwuTelaExportar() {
	}

	public static void mostrar(Context context, File projeto, String nomeProjeto, Abrir abrir) {
		File salvo = new File(projeto, "uwu_export.json");
		JSONObject antes = new JSONObject();
		try {
			antes = new JSONObject(new String(Files.readAllBytes(salvo.toPath()),
					StandardCharsets.UTF_8));
		} catch (Exception ignored) {
			// primeira exportação
		}
		LinearLayout coluna = new LinearLayout(context);
		coluna.setOrientation(LinearLayout.VERTICAL);
		coluna.setPadding(40, 20, 40, 20);

		EditText nome = campo(context, coluna, "Nome do jogo", antes.optString("nome", nomeProjeto));
		EditText pacote = campo(context, coluna, "Pacote (com.alguma.coisa)",
				antes.optString("pacote", "com.meu.jogo"));
		EditText versao = campo(context, coluna, "Versão", antes.optString("versaoBase", "v0.1"));
		EditText sufixo = campo(context, coluna, "Complemento (snapshot, bugfix...)",
				antes.optString("sufixo"));

		List<String> imagens = new ArrayList<>();
		imagens.add("(nenhuma)");
		File[] addons = new File(projeto, "addons").listFiles();
		if (addons != null) {
			for (File f : addons) {
				if (f.getName().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpg|jpeg|webp)")) {
					imagens.add(f.getName());
				}
			}
		}
		Spinner icone = lista(context, coluna, "Ícone (dos addons)", imagens,
				antes.optString("icone"));
		Spinner loading = lista(context, coluna, "Tela de loading (dos addons)", imagens,
				antes.optString("loading"));
		EditText cor = campo(context, coluna, "Cor do fundo do loading",
				antes.optString("cor", "#000000"));
		EditText segundos = campo(context, coluna, "Tempo mínimo do loading (s)",
				String.valueOf(antes.optDouble("segundos", 1)));

		ScrollView rolagem = new ScrollView(context);
		rolagem.addView(coluna);
		final int codigo = antes.optInt("codigo", 0) + 1;

		new AlertDialog.Builder(context)
				.setTitle("Exportar APK")
				.setView(rolagem)
				.setPositiveButton("Exportar", (d, w) -> {
					try {
						String p = pacote.getText().toString().trim();
						if (!p.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) {
							aviso(context, "Pacote inválido. Exemplo: com.meu.jogo");
							return;
						}
						String base = versao.getText().toString().trim();
						String extra = sufixo.getText().toString().trim();
						JSONObject o = new JSONObject()
								.put("nome", nome.getText().toString().trim())
								.put("pacote", p)
								.put("versaoBase", base)
								.put("sufixo", extra)
								.put("versao", (base + " " + extra).trim())
								.put("codigo", codigo)
								.put("icone", escolhido(icone))
								.put("loading", escolhido(loading))
								.put("cor", cor.getText().toString().trim())
								.put("segundos", Double.parseDouble(
										segundos.getText().toString().replace(',', '.')));
						Files.write(salvo.toPath(), o.toString().getBytes(StandardCharsets.UTF_8));
						montar(context, projeto, nomeProjeto, o, abrir);
					} catch (Exception e) {
						aviso(context, "Erro: " + e.getMessage());
					}
				})
				.setNeutralButton("Chave", (d, w) -> new AlertDialog.Builder(context)
						.setTitle("Chave de assinatura")
						.setMessage("Guarde uma cópia. Sem ela não dá para atualizar o jogo.")
						.setPositiveButton("Salvar cópia",
								(x, y) -> abrir.abrir(criar("uwu_chave.bin"), SALVAR_CHAVE))
						.setNeutralButton("Importar", (x, y) -> {
							Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
							i.addCategory(Intent.CATEGORY_OPENABLE);
							i.setType("*/*");
							abrir.abrir(i, ABRIR_CHAVE);
						})
						.show())
				.setNegativeButton("Cancelar", null)
				.show();
	}

	private static void montar(Context context, File projeto, String nomeProjeto, JSONObject o,
			Abrir abrir) {
		AlertDialog espera = new AlertDialog.Builder(context)
				.setMessage("Montando o APK... não feche o app.")
				.setCancelable(false)
				.show();
		Handler tela = new Handler(Looper.getMainLooper());
		new Thread(() -> {
			try {
				apkPronto = UwuExportador.exportar(context, projeto, nomeProjeto, o);
				tela.post(() -> {
					espera.dismiss();
					abrir.abrir(criar(o.optString("nome") + " " + o.optString("versao") + ".apk"),
							SALVAR_APK);
				});
			} catch (Throwable e) {
				tela.post(() -> {
					espera.dismiss();
					new AlertDialog.Builder(context).setTitle("Não consegui exportar")
							.setMessage(android.util.Log.getStackTraceString(e))
							.setPositiveButton("OK", null).show();
				});
			}
		}).start();
	}

	/** Chamado quando a pessoa escolhe onde salvar ou o que abrir */
	public static void resultado(Context context, int pedido, Uri destino) {
		try {
			if (pedido == ABRIR_CHAVE) {
				File nova = new File(context.getCacheDir(), "chave_nova");
				try (InputStream entrada = context.getContentResolver().openInputStream(destino);
						OutputStream saida = new FileOutputStream(nova)) {
					UwuExportador.copiar(entrada, saida);
				}
				UwuChave.ler(nova);
				Files.copy(nova.toPath(), UwuChave.arquivo(context).toPath(),
						java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				aviso(context, "Chave importada");
				return;
			}
			if (pedido == SALVAR_CHAVE) {
				UwuChave.carregar(context);
			}
			File origem = pedido == SALVAR_CHAVE ? UwuChave.arquivo(context) : apkPronto;
			try (InputStream entrada = new FileInputStream(origem);
					OutputStream saida = context.getContentResolver().openOutputStream(destino)) {
				UwuExportador.copiar(entrada, saida);
			}
			aviso(context, "Salvo");
		} catch (Exception e) {
			aviso(context, "Erro: " + e.getMessage());
		}
	}

	private static Intent criar(String nome) {
		Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
		i.addCategory(Intent.CATEGORY_OPENABLE);
		i.setType(nome.endsWith(".apk") ? "application/vnd.android.package-archive"
				: "application/octet-stream");
		i.putExtra(Intent.EXTRA_TITLE, nome);
		return i;
	}

	private static EditText campo(Context c, LinearLayout coluna, String titulo, String valor) {
		rotulo(c, coluna, titulo);
		EditText e = new EditText(c);
		e.setSingleLine(true);
		e.setText(valor);
		coluna.addView(e);
		return e;
	}

	private static Spinner lista(Context c, LinearLayout coluna, String titulo, List<String> itens,
			String atual) {
		rotulo(c, coluna, titulo);
		Spinner s = new Spinner(c);
		s.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, itens));
		s.setSelection(Math.max(0, itens.indexOf(atual)));
		coluna.addView(s);
		return s;
	}

	private static void rotulo(Context c, LinearLayout coluna, String titulo) {
		TextView t = new TextView(c);
		t.setText(titulo);
		coluna.addView(t);
	}

	private static String escolhido(Spinner s) {
		return s.getSelectedItemPosition() <= 0 ? "" : (String) s.getSelectedItem();
	}

	private static void aviso(Context c, String texto) {
		Toast.makeText(c, texto, Toast.LENGTH_LONG).show();
	}
}
