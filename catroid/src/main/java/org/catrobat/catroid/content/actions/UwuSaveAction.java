package org.catrobat.catroid.content.actions;

import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.uwu.UwuSave;

/** Os blocos de comando do save */
public class UwuSaveAction extends Action {

	private int tipo;
	private String nome;

	public void configurar(int tipo, String nome) {
		this.tipo = tipo;
		this.nome = nome;
	}

	@Override
	public boolean act(float delta) {
		switch (tipo) {
			case 0:
				UwuSave.salvar("");
				break;
			case 1:
				UwuSave.salvar(nome);
				break;
			case 2:
				UwuSave.carregar("");
				break;
			case 3:
				UwuSave.carregar(nome);
				break;
			case 4:
				UwuSave.criarPasta(nome);
				break;
			case 5:
				UwuSave.usarPasta(nome);
				break;
			case 6:
				UwuSave.excluir(nome);
				break;
			default:
				UwuSave.formatar(nome);
		}
		return true;
	}
}
