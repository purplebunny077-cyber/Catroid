package org.catrobat.catroid.content.bricks;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import org.catrobat.catroid.R;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;
import org.catrobat.catroid.uwu.UwuSave;

import java.util.List;

public class UwuSaveBrick extends BrickBaseType {

	private static final long serialVersionUID = 1L;

	private static final String[] TITULOS = {"Salvar", "Salvar no save", "Carregar",
			"Carregar o save", "Criar pasta do save", "Local de save", "Excluir save",
			"Formatar save"};

	private int tipo;
	private String nome = "";

	public UwuSaveBrick() {
	}

	public UwuSaveBrick(int tipo) {
		this.tipo = tipo;
		nome = tipo == 4 || tipo == 5 ? "minha pasta" : tipo == 0 || tipo == 2 ? "" : "save 1";
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_save;
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		((TextView) v.findViewById(R.id.brick_uwu_save_titulo)).setText(TITULOS[tipo]);
		TextView campo = v.findViewById(R.id.brick_uwu_save_nome);
		campo.setVisibility(tipo == 0 || tipo == 2 ? View.GONE : View.VISIBLE);
		campo.setText(nome);
		campo.setOnClickListener(view -> escolher(context, campo));
		return v;
	}

	@Override
	public View getPrototypeView(Context context) {
		View v = super.getPrototypeView(context);
		View campo = v.findViewById(R.id.brick_uwu_save_nome);
		campo.setOnClickListener(null);
		campo.setClickable(false);
		return v;
	}

	/** Para saves: os que já existem ou um novo. Para pastas: digitar */
	private void escolher(final Context context, final TextView alvo) {
		if (tipo == 4 || tipo == 5) {
			digitar(context, alvo);
			return;
		}
		final List<String> nomes = UwuSave.nomes();
		if (!nome.isEmpty() && !nomes.contains(nome)) {
			nomes.add(nome);
		}
		nomes.add("+ novo…");
		new AlertDialog.Builder(context)
				.setItems(nomes.toArray(new String[0]), (d, qual) -> {
					if (qual == nomes.size() - 1) {
						digitar(context, alvo);
					} else {
						nome = nomes.get(qual);
						alvo.setText(nome);
					}
				})
				.show();
	}

	private void digitar(Context context, final TextView alvo) {
		final EditText entrada = new EditText(context);
		entrada.setText(nome);
		new AlertDialog.Builder(context)
				.setTitle(TITULOS[tipo])
				.setView(entrada)
				.setPositiveButton("OK", (d, w) -> {
					nome = entrada.getText().toString().trim();
					alvo.setText(nome);
				})
				.setNegativeButton("Cancelar", null)
				.show();
	}

	@Override
	public void addActionToSequence(Sprite sprite, ScriptSequenceAction sequence) {
		sequence.addAction(sprite.getActionFactory().createUwuSaveAction(tipo, nome));
	}
}
