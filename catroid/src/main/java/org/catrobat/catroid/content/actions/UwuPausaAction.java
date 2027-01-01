package org.catrobat.catroid.content.actions;

import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.uwu.UwuPausa;

/** 0 pausar, 1 play, 2 congelar, 3 descongelar */
public class UwuPausaAction extends Action {

	private Sprite sprite;
	private int tipo;

	public void configurar(Sprite sprite, int tipo) {
		this.sprite = sprite;
		this.tipo = tipo;
	}

	@Override
	public boolean act(float delta) {
		if (tipo == 0) {
			UwuPausa.pausar();
		} else if (tipo == 1) {
			UwuPausa.play();
		} else if (tipo == 2) {
			UwuPausa.congelar(sprite.look);
		} else {
			UwuPausa.descongelar(sprite.look);
		}
		return true;
	}
}
