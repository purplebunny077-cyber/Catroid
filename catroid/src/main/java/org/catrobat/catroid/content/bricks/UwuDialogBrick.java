package org.catrobat.catroid.content.bricks;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import org.catrobat.catroid.ProjectManager;
import org.catrobat.catroid.R;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;
import org.catrobat.catroid.formulaeditor.Formula;
import org.catrobat.catroid.uwu.UwuAnimacao;
import org.catrobat.catroid.uwu.UwuEditorAnimacao;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UwuDialogBrick extends FormulaBrick {

	private static final long serialVersionUID = 1L;

	/** "por letra", "por palavra" ou o nome de uma animação do Pocket Animate */
	private String estilo = "por letra";

	/** "padrão", "serifa", "máquina" ou o nome de um arquivo dos addons */
	private String fonte = "padrão";

	public UwuDialogBrick() {
		addAllowedBrickField(BrickField.ASK_QUESTION, R.id.brick_uwu_dialog_texto);
		addAllowedBrickField(BrickField.TIME_TO_WAIT_IN_SECONDS, R.id.brick_uwu_dialog_velocidade);
		addAllowedBrickField(BrickField.X_POSITION, R.id.brick_uwu_dialog_x);
		addAllowedBrickField(BrickField.Y_POSITION, R.id.brick_uwu_dialog_y);
		addAllowedBrickField(BrickField.X_DESTINATION, R.id.brick_uwu_dialog_largura);
		addAllowedBrickField(BrickField.Y_DESTINATION, R.id.brick_uwu_dialog_altura);
		addAllowedBrickField(BrickField.SIZE, R.id.brick_uwu_dialog_tamanho);
		addAllowedBrickField(BrickField.COLOR, R.id.brick_uwu_dialog_cor);
		addAllowedBrickField(BrickField.STEPS, R.id.brick_uwu_dialog_espaco);
	}

	public UwuDialogBrick(String texto) {
		this();
		setFormulaWithBrickField(BrickField.ASK_QUESTION, new Formula(texto));
		setFormulaWithBrickField(BrickField.TIME_TO_WAIT_IN_SECONDS, new Formula(2));
		setFormulaWithBrickField(BrickField.X_POSITION, new Formula(0));
		setFormulaWithBrickField(BrickField.Y_POSITION, new Formula(-200));
		setFormulaWithBrickField(BrickField.X_DESTINATION, new Formula(400));
		setFormulaWithBrickField(BrickField.Y_DESTINATION, new Formula(200));
		setFormulaWithBrickField(BrickField.SIZE, new Formula(100));
		setFormulaWithBrickField(BrickField.COLOR, new Formula("#FFFFFF"));
		setFormulaWithBrickField(BrickField.STEPS, new Formula(0));
	}

	/** Blocos salvos antes do espaçamento ganham o campo sem perder o resto */
	private void completarCampos() {
		try {
			getFormulaWithBrickField(BrickField.STEPS);
		} catch (IllegalArgumentException e) {
			addAllowedBrickField(BrickField.STEPS, R.id.brick_uwu_dialog_espaco);
		}
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_dialog;
	}

	@Override
	public View getView(Context context) {
		completarCampos();
		View v = super.getView(context);
		configurarEstilos(context, (Spinner) v.findViewById(R.id.brick_uwu_dialog_animacao));
		configurarFontes(context, (Spinner) v.findViewById(R.id.brick_uwu_dialog_fonte));
		return v;
	}

	private void configurarEstilos(final Context context, final Spinner spinner) {
		final String criar = "+ criar animação";
		final List<String> estilos = new ArrayList<>(Arrays.asList("por letra", "por palavra"));
		estilos.addAll(Arrays.asList(UwuAnimacao.PRONTAS));
		estilos.addAll(UwuAnimacao.listar());
		if (estilo == null) {
			estilo = "por letra";
		}
		if (!estilos.contains(estilo)) {
			estilos.add(estilo);
		}
		estilos.add(criar);
		ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
				android.R.layout.simple_spinner_item, estilos);
		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
		spinner.setAdapter(adapter);
		spinner.setSelection(estilos.indexOf(estilo));
		spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
			@Override
			public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
				if (!criar.equals(estilos.get(position))) {
					estilo = estilos.get(position);
					return;
				}
				spinner.setSelection(estilos.indexOf(estilo));
				UwuEditorAnimacao.abrir(context, nome -> {
					estilo = nome;
					configurarEstilos(context, spinner);
				});
			}

			@Override
			public void onNothingSelected(AdapterView<?> parent) {
			}
		});
	}

	private void configurarFontes(Context context, Spinner spinner) {
		final List<String> fontes = new ArrayList<>(Arrays.asList("padrão", "serifa", "máquina"));
		try {
			File pasta = new File(ProjectManager.getInstance().getCurrentProject().getDirectory(),
					"addons");
			File[] arquivos = pasta.listFiles();
			if (arquivos != null) {
				for (File arquivo : arquivos) {
					String nome = arquivo.getName().toLowerCase(java.util.Locale.ROOT);
					if (nome.endsWith(".ttf") || nome.endsWith(".otf")) {
						fontes.add(arquivo.getName());
					}
				}
			}
		} catch (Exception ignored) {
			// sem projeto aberto, ficam só as fontes do aparelho
		}
		if (fonte == null) {
			fonte = "padrão";
		}
		if (!fontes.contains(fonte)) {
			fontes.add(fonte);
		}
		ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
				android.R.layout.simple_spinner_item, fontes);
		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
		spinner.setAdapter(adapter);
		spinner.setSelection(fontes.indexOf(fonte));
		spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
			@Override
			public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
				fonte = fontes.get(position);
			}

			@Override
			public void onNothingSelected(AdapterView<?> parent) {
			}
		});
	}

	@Override
	public void addActionToSequence(Sprite sprite, ScriptSequenceAction sequence) {
		completarCampos();
		sequence.addAction(sprite.getActionFactory().createUwuDialogAction(sprite, sequence,
				getFormulaWithBrickField(BrickField.ASK_QUESTION),
				getFormulaWithBrickField(BrickField.TIME_TO_WAIT_IN_SECONDS),
				estilo, fonte, new Formula[] {
						getFormulaWithBrickField(BrickField.X_POSITION),
						getFormulaWithBrickField(BrickField.Y_POSITION),
						getFormulaWithBrickField(BrickField.X_DESTINATION),
						getFormulaWithBrickField(BrickField.Y_DESTINATION),
						getFormulaWithBrickField(BrickField.SIZE),
						getFormulaWithBrickField(BrickField.COLOR),
						getFormulaWithBrickField(BrickField.STEPS)}));
	}
}
