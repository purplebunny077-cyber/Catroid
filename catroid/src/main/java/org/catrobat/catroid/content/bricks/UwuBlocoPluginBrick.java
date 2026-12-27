package org.catrobat.catroid.content.bricks;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.catrobat.catroid.CatroidApplication;
import org.catrobat.catroid.R;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;
import org.catrobat.catroid.uwu.UwuMotorLua;
import org.catrobat.catroid.uwu.UwuPlugins;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Bloco criado por um plugin Lua. */
public class UwuBlocoPluginBrick extends BrickBaseType {

	private static final long serialVersionUID = 1L;

	private String plugin = "";
	private String nome = "";
	private ArrayList<String> campos = new ArrayList<>();
	private ArrayList<String> valores = new ArrayList<>();

	public UwuBlocoPluginBrick() {
	}

	/** Os blocos dos plugins ligados neste projeto, para a lista */
	public static List<Brick> lista() {
		List<Brick> lista = new ArrayList<>();
		for (File arquivo : UwuPlugins.ativos(CatroidApplication.getAppContext()).lua) {
			for (UwuMotorLua.Bloco bloco : UwuMotorLua.doArquivo(arquivo).blocos.values()) {
				UwuBlocoPluginBrick brick = new UwuBlocoPluginBrick();
				brick.plugin = arquivo.getName();
				brick.nome = bloco.nome;
				for (String campo : bloco.campos) {
					brick.campos.add(campo);
					brick.valores.add("0");
				}
				lista.add(brick);
			}
		}
		return lista;
	}

	@Override
	public Brick clone() throws CloneNotSupportedException {
		UwuBlocoPluginBrick copia = (UwuBlocoPluginBrick) super.clone();
		copia.campos = new ArrayList<>(campos);
		copia.valores = new ArrayList<>(valores);
		return copia;
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_plugin;
	}

	private String resumo() {
		StringBuilder texto = new StringBuilder();
		for (int i = 0; i < campos.size(); i++) {
			texto.append(i > 0 ? "\n" : "").append(campos.get(i)).append(": ").append(valores.get(i));
		}
		return texto.toString();
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		((TextView) v.findViewById(R.id.brick_uwu_plugin_nome)).setText(nome);
		TextView campo = v.findViewById(R.id.brick_uwu_plugin_valores);
		campo.setText(resumo());
		campo.setVisibility(campos.isEmpty() ? View.GONE : View.VISIBLE);
		campo.setOnClickListener(view -> editar(context, campo));
		return v;
	}

	@Override
	public View getPrototypeView(Context context) {
		View v = super.getPrototypeView(context);
		View campo = v.findViewById(R.id.brick_uwu_plugin_valores);
		campo.setOnClickListener(null);
		campo.setClickable(false);
		return v;
	}

	private void editar(Context context, final TextView alvo) {
		LinearLayout coluna = new LinearLayout(context);
		coluna.setOrientation(LinearLayout.VERTICAL);
		final List<EditText> entradas = new ArrayList<>();
		for (int i = 0; i < campos.size(); i++) {
			TextView rotulo = new TextView(context);
			rotulo.setText(campos.get(i));
			coluna.addView(rotulo);
			EditText entrada = new EditText(context);
			entrada.setText(valores.get(i));
			coluna.addView(entrada);
			entradas.add(entrada);
		}
		new AlertDialog.Builder(context)
				.setTitle(nome)
				.setView(coluna)
				.setPositiveButton("OK", (d, w) -> {
					for (int i = 0; i < entradas.size(); i++) {
						valores.set(i, entradas.get(i).getText().toString());
					}
					alvo.setText(resumo());
				})
				.setNegativeButton("Cancelar", null)
				.show();
	}

	@Override
	public void addActionToSequence(Sprite sprite, ScriptSequenceAction sequence) {
		sequence.addAction(sprite.getActionFactory().createUwuBlocoPluginAction(sprite, sequence,
				plugin, nome, new ArrayList<>(valores)));
	}
}
