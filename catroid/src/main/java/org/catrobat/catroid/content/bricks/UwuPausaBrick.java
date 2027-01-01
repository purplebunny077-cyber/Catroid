package org.catrobat.catroid.content.bricks;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import org.catrobat.catroid.R;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;
import org.catrobat.catroid.uwu.UwuPausa;

public class UwuPausaBrick extends BrickBaseType {

	private static final long serialVersionUID = 1L;

	private static final String[] TITULOS = {"Pausar jogo", "Play", "Congelar", "Descongelar"};

	private int tipo;

	public UwuPausaBrick() {
	}

	public UwuPausaBrick(int tipo) {
		this.tipo = tipo;
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_pausa;
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		((TextView) v.findViewById(R.id.brick_uwu_pausa_titulo)).setText(TITULOS[tipo]);
		return v;
	}

	@Override
	public void addActionToSequence(Sprite sprite, ScriptSequenceAction sequence) {
		if (tipo == 1 || tipo == 3) {
			UwuPausa.liberar(sequence.getScript());
		}
		sequence.addAction(sprite.getActionFactory().createUwuPausaAction(sprite, tipo));
	}
}
