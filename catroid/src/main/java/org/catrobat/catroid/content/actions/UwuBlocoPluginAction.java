package org.catrobat.catroid.content.actions;

import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.CatroidApplication;
import org.catrobat.catroid.content.Scope;
import org.catrobat.catroid.uwu.UwuMotorLua;
import org.catrobat.catroid.uwu.UwuPlugins;
import org.luaj.vm2.LuaValue;

import java.io.File;
import java.util.List;

/** Roda a função de um bloco criado por plugin. */
public class UwuBlocoPluginAction extends Action {

	private Scope scope;
	private String plugin;
	private String nome;
	private List<String> valores;
	private boolean quebrado;

	public void configurar(Scope scope, String plugin, String nome, List<String> valores) {
		this.scope = scope;
		this.plugin = plugin;
		this.nome = nome;
		this.valores = valores;
	}

	@Override
	public boolean act(float delta) {
		if (quebrado) {
			return true;
		}
		try {
			File arquivo = new File(UwuPlugins.pasta(CatroidApplication.getAppContext()), plugin);
			UwuMotorLua motor = UwuMotorLua.doArquivo(arquivo);
			UwuMotorLua.Bloco bloco = motor.blocos.get(nome);
			if (bloco == null) {
				throw new IllegalStateException("o bloco não existe mais no plugin");
			}
			motor.usar(scope);
			motor.reiniciarLimite();
			motor.g.set("dt", LuaValue.valueOf(delta));
			LuaValue[] args = new LuaValue[valores.size()];
			for (int i = 0; i < args.length; i++) {
				args[i] = converter(valores.get(i));
			}
			bloco.funcao.invoke(LuaValue.varargsOf(args));
		} catch (Throwable erro) {
			quebrado = true;
			UwuMotorLua.avisar(nome + ": " + erro.getMessage());
		}
		return true;
	}

	/** número, verdadeiro/falso ou texto */
	private static LuaValue converter(String texto) {
		String t = texto.trim();
		if ("true".equals(t) || "false".equals(t)) {
			return LuaValue.valueOf("true".equals(t));
		}
		try {
			return LuaValue.valueOf(Double.parseDouble(t.replace(',', '.')));
		} catch (NumberFormatException e) {
			return LuaValue.valueOf(texto);
		}
	}
}
