package org.catrobat.catroid.content.actions;

import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.CatroidApplication;
import org.catrobat.catroid.content.Scope;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.formulaeditor.UserDataWrapper;
import org.catrobat.catroid.formulaeditor.UserVariable;
import org.catrobat.catroid.utils.TouchUtil;
import org.catrobat.catroid.uwu.UwuTeclado;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseMathLib;

/** Bloco "Rodar Lua": o código mexe no objeto e no jogo. */
public class UwuLuaAction extends Action {

	/** Evita que um loop sem fim trave o jogo */
	private static final class Limite extends DebugLib {
		int passos;

		@Override
		public void onInstruction(int pc, Varargs v, int top) {
			if (++passos > 300000) {
				throw new LuaError("o código demorou demais (loop sem fim?)");
			}
			super.onInstruction(pc, v, top);
		}
	}

	private interface Funcao {
		LuaValue rodar(Varargs a);
	}

	private Scope scope;
	private String codigo;
	/** ficam vivos entre execuções: variáveis globais do Lua são lembradas */
	private Globals g;
	private LuaValue programa;
	private final Limite limite = new Limite();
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
			if (programa == null) {
				preparar();
				programa = g.load(codigo, "bloco");
			}
			g.set("dt", LuaValue.valueOf(delta));
			limite.passos = 0;
			programa.call();
		} catch (Throwable erro) {
			quebrado = true;
			final String texto = "Lua: " + erro.getMessage();
			new Handler(Looper.getMainLooper()).post(() -> Toast
					.makeText(CatroidApplication.getAppContext(), texto, Toast.LENGTH_LONG).show());
		}
		return true;
	}

	private void preparar() {
		g = new Globals();
		g.load(new JseBaseLib());
		g.load(new PackageLib());
		g.load(new Bit32Lib());
		g.load(new TableLib());
		g.load(new StringLib());
		g.load(new JseMathLib());
		g.load(limite);
		LoadState.install(g);
		LuaC.install(g);
		for (String nome : new String[] {"package", "require", "dofile", "loadfile", "debug"}) {
			g.set(nome, LuaValue.NIL);
		}
		final Sprite eu = scope.getSprite();

		funcao("x", a -> LuaValue.valueOf(eu.look.getXInUserInterfaceDimensionUnit()));
		funcao("y", a -> LuaValue.valueOf(eu.look.getYInUserInterfaceDimensionUnit()));
		funcao("mover", a -> {
			eu.look.setPositionInUserInterfaceDimensionUnit(numero(a, 1), numero(a, 2));
			return LuaValue.NIL;
		});
		funcao("mudar", a -> {
			eu.look.setPositionInUserInterfaceDimensionUnit(
					eu.look.getXInUserInterfaceDimensionUnit() + numero(a, 1),
					eu.look.getYInUserInterfaceDimensionUnit() + numero(a, 2));
			return LuaValue.NIL;
		});
		funcao("apontar", a -> {
			eu.look.setMotionDirectionInUserInterfaceDimensionUnit(numero(a, 1));
			return LuaValue.NIL;
		});
		funcao("direcao", a -> LuaValue.valueOf(
				eu.look.getMotionDirectionInUserInterfaceDimensionUnit()));
		funcao("tamanho", a -> {
			if (a.narg() > 0) {
				eu.look.setSizeInUserInterfaceDimensionUnit(numero(a, 1));
			}
			return LuaValue.valueOf(eu.look.getSizeInUserInterfaceDimensionUnit());
		});
		funcao("transparencia", a -> {
			eu.look.setTransparencyInUserInterfaceDimensionUnit(numero(a, 1));
			return LuaValue.NIL;
		});
		funcao("visivel", a -> {
			eu.look.setLookVisible(a.arg1().toboolean());
			return LuaValue.NIL;
		});
		funcao("tocando", a -> LuaValue.valueOf(TouchUtil.isTouching()));
		funcao("toque_x", a -> LuaValue.valueOf(TouchUtil.getX(TouchUtil.getLastTouchIndex())));
		funcao("toque_y", a -> LuaValue.valueOf(TouchUtil.getY(TouchUtil.getLastTouchIndex())));
		funcao("tecla", a -> LuaValue.valueOf(UwuTeclado.apertada(a.checkjstring(1))));
		funcao("var", a -> {
			Object valor = variavel(a.checkjstring(1)).getValue();
			if (valor instanceof Number) {
				return LuaValue.valueOf(((Number) valor).doubleValue());
			}
			if (valor instanceof Boolean) {
				return LuaValue.valueOf((Boolean) valor);
			}
			return LuaValue.valueOf(String.valueOf(valor));
		});
		funcao("definir", a -> {
			LuaValue v = a.arg(2);
			Object valor = v.type() == LuaValue.TNUMBER ? (Object) v.todouble()
					: v.type() == LuaValue.TBOOLEAN ? (Object) v.toboolean() : v.tojstring();
			variavel(a.checkjstring(1)).setValue(valor);
			return LuaValue.NIL;
		});
		funcao("enviar", a -> {
			BroadcastAction envio = new BroadcastAction();
			envio.setBroadcastMessage(a.checkjstring(1));
			envio.setActor(eu.look);
			envio.act(0);
			return LuaValue.NIL;
		});
		funcao("camera", a -> {
			Camera camera = eu.look.getStage().getCamera();
			camera.position.set(numero(a, 1), numero(a, 2), camera.position.z);
			camera.update();
			return LuaValue.NIL;
		});
		funcao("tempo", a -> LuaValue.valueOf(System.nanoTime() / 1e9));
	}

	private static float numero(Varargs a, int posicao) {
		return (float) a.checkdouble(posicao);
	}

	private UserVariable variavel(String nome) {
		UserVariable variavel = UserDataWrapper.getUserVariable(nome, scope);
		if (variavel == null) {
			throw new LuaError("não existe a variável " + nome);
		}
		return variavel;
	}

	private void funcao(String nome, final Funcao corpo) {
		g.set(nome, new VarArgFunction() {
			@Override
			public Varargs invoke(Varargs a) {
				return corpo.rodar(a);
			}
		});
	}
}
