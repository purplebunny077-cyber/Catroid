package org.catrobat.catroid.content;

import org.catrobat.catroid.content.bricks.ScriptBrick;
import org.catrobat.catroid.content.bricks.UwuTeclaBrick;

/** Um "Quando for verdadeiro" cuja condição olha o teclado. */
public class UwuTeclaScript extends WhenConditionScript {

	private static final long serialVersionUID = 1L;

	public static final int UMA_VEZ = 0;
	public static final int REPETINDO = 1;
	public static final int SEQUENCIA = 2;
	public static final int JUNTAS = 3;

	private int tipo;
	private String teclas = "w";
	private String segundos = "1";

	public UwuTeclaScript() {
	}

	public UwuTeclaScript(int tipo) {
		this.tipo = tipo;
		if (tipo == SEQUENCIA) {
			teclas = "s, s, d";
		} else if (tipo == JUNTAS) {
			teclas = "a, d";
		}
	}

	public int getTipo() {
		return tipo;
	}

	public String getTeclas() {
		return teclas;
	}

	public void setTeclas(String teclas) {
		this.teclas = teclas;
	}

	public String getSegundos() {
		return segundos;
	}

	public void setSegundos(String segundos) {
		this.segundos = segundos;
	}

	@Override
	public ScriptBrick getScriptBrick() {
		if (scriptBrick == null) {
			scriptBrick = new UwuTeclaBrick(this);
		}
		return scriptBrick;
	}
}
