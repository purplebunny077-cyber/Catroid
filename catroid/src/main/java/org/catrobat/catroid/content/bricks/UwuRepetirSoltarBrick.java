package org.catrobat.catroid.content.bricks;

import org.catrobat.catroid.R;
import org.catrobat.catroid.formulaeditor.Formula;

/** "Repetir até a tecla ser solta": só existe dentro do bloco de tecla, sem nada para editar. */
public class UwuRepetirSoltarBrick extends RepeatUntilBrick {

	private static final long serialVersionUID = 1L;

	public UwuRepetirSoltarBrick() {
	}

	public UwuRepetirSoltarBrick(Formula condicao) {
		super(condicao);
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_repetir;
	}
}
