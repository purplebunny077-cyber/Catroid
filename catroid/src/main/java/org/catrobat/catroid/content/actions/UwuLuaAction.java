package org.catrobat.catroid.content.actions;

import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.content.Scope;
import org.catrobat.catroid.uwu.UwuMotorLua;
import org.luaj.vm2.LuaValue;

/** Bloco "Rodar Lua": o código mexe no objeto e no jogo. */
public class UwuLuaAction extends Action {

	private Scope scope;
	private String codigo;
	/** ficam vivos entre execuções: variáveis globais do Lua são lembradas */
	private UwuMotorLua motor;
	private LuaValue programa;
	private boolean quebrado;

	public void configurar(Scope scope, String codigo) {
		this.scope = scope;
		this.codigo = codigo;
	}

	@Override
	public boolean act(float delta) {
		if (quebrado) {
			return true;
		}
		try {
			if (motor == null) {
				motor = new UwuMotorLua();
				programa = motor.g.load(codigo, "bloco");
			}
			motor.usar(scope);
			motor.reiniciarLimite();
			motor.g.set("dt", LuaValue.valueOf(delta));
			programa.call();
		} catch (Throwable erro) {
			quebrado = true;
			UwuMotorLua.avisar("Lua: " + erro.getMessage());
		}
		return true;
	}
}
