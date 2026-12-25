package org.catrobat.catroid.uwu;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.Fragment;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.preference.Preference;
import android.util.AttributeSet;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Item "Plugins" das configurações: lista, importa e apaga. */
public class UwuPluginsPreference extends Preference {

	private LinearLayout lista;

	public UwuPluginsPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
	}

	private Activity activity() {
		Context c = getContext();
		while (c instanceof ContextWrapper) {
			if (c instanceof Activity) {
				return (Activity) c;
			}
			c = ((ContextWrapper) c).getBaseContext();
		}
		return null;
	}

	@Override
	protected void onClick() {
		try {
			abrir();
		} catch (Throwable erro) {
			new AlertDialog.Builder(getContext())
					.setTitle("Erro nos plugins")
					.setMessage(android.util.Log.getStackTraceString(erro))
					.setPositiveButton("OK", null)
					.show();
		}
	}

	private void abrir() {
		final Activity activity = activity();
		if (activity == null) {
			return;
		}
		Dialog janela = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		LinearLayout raiz = new LinearLayout(activity);
		raiz.setOrientation(LinearLayout.VERTICAL);
		raiz.setBackgroundColor(Color.parseColor("#121018"));
		raiz.setFitsSystemWindows(true);

		LinearLayout topo = new LinearLayout(activity);
		topo.setBackgroundColor(Color.parseColor("#1E1926"));
		TextView titulo = texto(activity, "Plugins");
		topo.addView(titulo, new LinearLayout.LayoutParams(0, -2, 1));
		Button mais = new Button(activity);
		mais.setText("+");
		mais.setTextSize(22);
		mais.setOnClickListener(v -> escolherArquivo(activity));
		topo.addView(mais);
		raiz.addView(topo);

		lista = new LinearLayout(activity);
		lista.setOrientation(LinearLayout.VERTICAL);
		ScrollView rolagem = new ScrollView(activity);
		rolagem.addView(lista);
		raiz.addView(rolagem);

		janela.setContentView(raiz);
		janela.show();
		atualizar(activity);
	}

	private TextView texto(Context context, String valor) {
		TextView t = new TextView(context);
		t.setText(valor);
		t.setTextColor(Color.parseColor("#F2E9F0"));
		t.setTextSize(20);
		t.setPadding(40, 36, 40, 36);
		return t;
	}

	private void atualizar(final Activity activity) {
		lista.removeAllViews();
		for (UwuPlugins.Plugin p : UwuPlugins.todos(activity)) {
			TextView item = texto(activity, p.nome + (p.doApp ? "  (vem no app)" : "  (toque para apagar)"));
			if (!p.doApp) {
				item.setOnClickListener(v -> new AlertDialog.Builder(activity)
						.setTitle("Apagar " + p.nome + "?")
						.setPositiveButton("Apagar", (d, w) -> {
							new File(UwuPlugins.pasta(activity), p.id).delete();
							atualizar(activity);
						})
						.setNegativeButton("Cancelar", null)
						.show());
			}
			lista.addView(item);
		}
	}

	private void escolherArquivo(final Activity activity) {
		Seletor seletor = new Seletor();
		seletor.aoEscolher = uri -> importar(activity, uri);
		activity.getFragmentManager().beginTransaction().add(seletor, "uwu_seletor").commit();
		activity.getFragmentManager().executePendingTransactions();
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.setType("*/*");
		seletor.startActivityForResult(intent, 1);
	}

	private void importar(Activity activity, Uri origem) {
		File pasta = UwuPlugins.pasta(activity);
		pasta.mkdirs();
		File destino = new File(pasta, "p" + System.currentTimeMillis() + UwuPlugins.FIM);
		boolean valido = false;
		try (InputStream teste = activity.getContentResolver().openInputStream(origem)) {
			valido = UwuPlugins.ler(teste) != null;
			if (valido) {
				try (InputStream entrada = activity.getContentResolver().openInputStream(origem);
						OutputStream saida = new FileOutputStream(destino)) {
					byte[] bloco = new byte[8192];
					int n;
					while ((n = entrada.read(bloco)) > 0) {
						saida.write(bloco, 0, n);
					}
				}
			}
		} catch (Exception e) {
			valido = false;
			destino.delete();
		}
		Toast.makeText(activity, valido ? "Plugin importado" : "Não é um plugin válido",
				Toast.LENGTH_SHORT).show();
		atualizar(activity);
	}

	public interface AoEscolher {
		void escolheu(Uri uri);
	}

	/** Pedaço invisível de tela só para receber o arquivo escolhido */
	public static class Seletor extends Fragment {
		AoEscolher aoEscolher;

		@Override
		public void onCreate(Bundle estado) {
			super.onCreate(estado);
		}

		@Override
		public void onActivityResult(int pedido, int resultado, Intent dados) {
			if (resultado == Activity.RESULT_OK && dados != null && dados.getData() != null
					&& aoEscolher != null) {
				aoEscolher.escolheu(dados.getData());
			}
			getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
		}
	}
}
