package org.catrobat.catroid.content.bricks;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import org.catrobat.catroid.R;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;
import org.catrobat.catroid.formulaeditor.Formula;

public class UwuDialogBrick extends FormulaBrick {

	private static final long serialVersionUID = 1L;

	/** 0 = por letra, 1 = por palavra */
	private int animacao = 0;

	public UwuDialogBrick() {
		addAllowedBrickField(BrickField.ASK_QUESTION, R.id.brick_uwu_dialog_texto);
		addAllowedBrickField(BrickField.TIME_TO_WAIT_IN_SECONDS, R.id.brick_uwu_dialog_velocidade);
	}

	public UwuDialogBrick(String texto) {
		this();
		setFormulaWithBrickField(BrickField.ASK_QUESTION, new Formula(texto));
		setFormulaWithBrickField(BrickField.TIME_TO_WAIT_IN_SECONDS, new Formula(15));
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_dialog;
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		Spinner spinner = v.findViewById(R.id.brick_uwu_dialog_animacao);
		ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
				android.R.layout.simple_spinner_item, new String[] {"por letra", "por palavra"});
		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
		spinner.setAdapter(adapter);
		spinner.setSelection(animacao);
		spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
			@Override
			public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
				animacao = position;
			}

			@Override
			public void onNothingSelected(AdapterView<?> parent) {
			}
		});
		return v;
	}

	@Override
	public void addActionToSequence(Sprite sprite, ScriptSequenceAction sequence) {
		sequence.addAction(sprite.getActionFactory().createUwuDialogAction(sprite, sequence,
				getFormulaWithBrickField(BrickField.ASK_QUESTION),
				getFormulaWithBrickField(BrickField.TIME_TO_WAIT_IN_SECONDS),
				animacao == 1));
	}
}
