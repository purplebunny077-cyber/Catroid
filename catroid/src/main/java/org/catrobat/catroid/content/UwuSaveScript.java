package org.catrobat.catroid.content;

import org.catrobat.catroid.content.bricks.ScriptBrick;
import org.catrobat.catroid.content.bricks.UwuQuandoSaveBrick;

/** "Quando salvar" e "Quando carregar": uma condição que olha o save */
public class UwuSaveScript extends WhenConditionScript {

	private static final long serialVersionUID = 1L;

	/** 0 salvar, 1 salvar o save X, 2 carregar, 3 carregar o save X */
	private int tipo;
	private String nome = "";

	public UwuSaveScript() {
	}

	public UwuSaveScript(int tipo) {
		this.tipo = tipo;
		if (tipo == 1 || tipo == 3) {
			nome = "save 1";
		}
	}

	public int getTipo() {
		return tipo;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	@Override
	public ScriptBrick getScriptBrick() {
		if (scriptBrick == null) {
			scriptBrick = new UwuQuandoSaveBrick(this);
		}
		return scriptBrick;
	}
}
