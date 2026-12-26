package org.catrobat.catroid.uwu;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.Fragment;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.preference.PreferenceManager;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.graphics.Color;
import android.net.Uri;
import android.preference.Preference;
import android.util.AttributeSet;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.catrobat.catroid.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Item "Plugins" das configurações: lista, importa e apaga. */
public class UwuPluginsPreference extends Preference {

	private static final int PEDIDO = 4711;
	private static final String CHAVE_PASTA = "uwu_pasta_plugins";

	/** Atualiza a lista da janela aberta */
	private static Runnable aoImportar;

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
		aoImportar = () -> atualizar(activity);
		janela.setOnDismissListener(d -> aoImportar = null);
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

	private void escolherArquivo(Activity activity) {
		String salva = PreferenceManager.getDefaultSharedPreferences(activity)
				.getString(CHAVE_PASTA, null);
		if (salva == null) {
			pedirPasta(activity);
			return;
		}
		Uri arvore = Uri.parse(salva);
		mostrarPainel(activity, arvore, DocumentsContract.getTreeDocumentId(arvore));
	}

	/** A pessoa libera a pasta uma única vez */
	private static void pedirPasta(Activity activity) {
		Toast.makeText(activity, "Escolha a pasta Download/uwucode", Toast.LENGTH_LONG).show();
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
		Fragment tela = activity.getFragmentManager().findFragmentById(R.id.content_frame);
		if (tela != null) {
			tela.startActivityForResult(intent, PEDIDO);
		} else {
			activity.startActivityForResult(intent, PEDIDO);
		}
	}

	/** Chamado pelo SettingsFragment quando a pasta é escolhida */
	public static void receber(Activity activity, int pedido, int resultado, Intent dados) {
		if (pedido != PEDIDO || resultado != Activity.RESULT_OK || activity == null
				|| dados == null || dados.getData() == null) {
			return;
		}
		Uri arvore = dados.getData();
		activity.getContentResolver().takePersistableUriPermission(arvore,
				Intent.FLAG_GRANT_READ_URI_PERMISSION);
		PreferenceManager.getDefaultSharedPreferences(activity).edit()
				.putString(CHAVE_PASTA, arvore.toString()).apply();
		mostrarPainel(activity, arvore, DocumentsContract.getTreeDocumentId(arvore));
	}

	/** Painel que sobe de baixo com o que há na pasta */
	private static void mostrarPainel(final Activity activity, final Uri arvore, final String pasta) {
		final List<String[]> itens = new ArrayList<>();
		Uri filhos = DocumentsContract.buildChildDocumentsUriUsingTree(arvore, pasta);
		String[] colunas = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
				Document.COLUMN_MIME_TYPE};
		try (Cursor c = activity.getContentResolver().query(filhos, colunas, null, null, null)) {
			while (c != null && c.moveToNext()) {
				itens.add(new String[] {c.getString(0), c.getString(1), c.getString(2)});
			}
		} catch (Exception e) {
			// a pasta sumiu ou perdeu a permissão
			pedirPasta(activity);
			return;
		}
		// pastas primeiro, depois por nome
		Collections.sort(itens, (a, b) -> {
			boolean pa = Document.MIME_TYPE_DIR.equals(a[2]);
			boolean pb = Document.MIME_TYPE_DIR.equals(b[2]);
			return pa != pb ? (pa ? -1 : 1) : a[1].compareToIgnoreCase(b[1]);
		});

		float d = activity.getResources().getDisplayMetrics().density;
		final Dialog painel = new Dialog(activity);
		painel.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout raiz = new LinearLayout(activity);
		raiz.setOrientation(LinearLayout.VERTICAL);
		GradientDrawable fundo = new GradientDrawable();
		fundo.setColor(Color.parseColor("#1E1926"));
		fundo.setCornerRadii(new float[] {28 * d, 28 * d, 28 * d, 28 * d, 0, 0, 0, 0});
		raiz.setBackground(fundo);

		View alca = new View(activity);
		alca.setBackgroundColor(Color.LTGRAY);
		LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		ap.gravity = Gravity.CENTER_HORIZONTAL;
		ap.setMargins(0, (int) (12 * d), 0, (int) (8 * d));
		raiz.addView(alca, ap);

		Button trocar = new Button(activity);
		trocar.setText("Trocar pasta");
		trocar.setOnClickListener(v -> {
			painel.dismiss();
			pedirPasta(activity);
		});
		raiz.addView(trocar);

		if (itens.isEmpty()) {
			TextView vazio = new TextView(activity);
			vazio.setText("Pasta vazia");
			vazio.setTextColor(Color.WHITE);
			vazio.setGravity(Gravity.CENTER);
			raiz.addView(vazio);
		}

		GridView grade = new GridView(activity);
		grade.setNumColumns(3);
		grade.setAdapter(new BaseAdapter() {
			@Override
			public int getCount() {
				return itens.size();
			}

			@Override
			public Object getItem(int posicao) {
				return itens.get(posicao);
			}

			@Override
			public long getItemId(int posicao) {
				return posicao;
			}

			@Override
			public View getView(int posicao, View velha, ViewGroup pai) {
				TextView bloco = velha == null ? new TextView(activity) : (TextView) velha;
				String[] item = itens.get(posicao);
				String icone = Document.MIME_TYPE_DIR.equals(item[2]) ? "📁"
						: item[1].endsWith(UwuPlugins.FIM) ? "🧩" : "📄";
				bloco.setText(icone + "\n" + item[1]);
				bloco.setTextColor(Color.parseColor("#F2E9F0"));
				bloco.setTextSize(14);
				bloco.setGravity(Gravity.CENTER);
				bloco.setMaxLines(4);
				bloco.setMinHeight((int) (110 * d));
				bloco.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
				return bloco;
			}
		});
		grade.setOnItemClickListener((lista, view, posicao, id) -> {
			String[] item = itens.get(posicao);
			painel.dismiss();
			if (Document.MIME_TYPE_DIR.equals(item[2])) {
				mostrarPainel(activity, arvore, item[0]);
			} else {
				importar(activity, DocumentsContract.buildDocumentUriUsingTree(arvore, item[0]));
			}
		});
		raiz.addView(grade, new LinearLayout.LayoutParams(-1, 0, 1));

		painel.setContentView(raiz);
		painel.show();
		Window janela = painel.getWindow();
		janela.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
		janela.setGravity(Gravity.BOTTOM);
		janela.setLayout(-1, (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.65f));
		janela.setWindowAnimations(android.R.style.Animation_InputMethod);
	}

	private static void importar(Activity activity, Uri origem) {
		File pasta = UwuPlugins.pasta(activity);
		pasta.mkdirs();
		File destino = new File(pasta, "p" + System.currentTimeMillis() + UwuPlugins.FIM);
		boolean valido = false;
		try (InputStream entrada = activity.getContentResolver().openInputStream(origem);
				OutputStream saida = new FileOutputStream(destino)) {
			byte[] bloco = new byte[8192];
			long total = 0;
			int n;
			// plugin é pequeno: acima de 1 MB nem continua
			while ((n = entrada.read(bloco)) > 0 && total < 1048576) {
				saida.write(bloco, 0, n);
				total += n;
			}
		} catch (Exception e) {
			destino.delete();
		}
		try (InputStream teste = new FileInputStream(destino)) {
			valido = UwuPlugins.ler(teste) != null;
		} catch (Exception e) {
			valido = false;
		}
		if (!valido) {
			destino.delete();
		}
		Toast.makeText(activity, valido ? "Plugin importado" : "Não é um arquivo de plugin",
				Toast.LENGTH_SHORT).show();
		if (aoImportar != null) {
			aoImportar.run();
		}
	}
}
