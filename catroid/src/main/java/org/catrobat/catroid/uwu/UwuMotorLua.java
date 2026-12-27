package org.catrobat.catroid.uwu;

import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.widget.Toast;

import com.badlogic.gdx.graphics.Camera;

import org.catrobat.catroid.CatroidApplication;
import org.catrobat.catroid.content.Scope;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.BroadcastAction;
import org.catrobat.catroid.formulaeditor.UserDataWrapper;
import org.catrobat.catroid.formulaeditor.UserVariable;
import org.catrobat.catroid.stage.StageActivity;
import org.catrobat.catroid.utils.TouchUtil;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.CoroutineLib;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseIoLib;
import org.luaj.vm2.lib.jse.JseMathLib;
import org.luaj.vm2.lib.jse.JseOsLib;
import org.luaj.vm2.lib.jse.LuajavaLib;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Um ambiente Lua com as funções do uwucode. */
public final class UwuMotorLua {

	/** Um bloco declarado por um plugin com bloco(nome, campos, funcao) */
	public static final class Bloco {
		public String nome;
		public final List<String> campos = new ArrayList<>();
		public LuaValue funcao;
	}

	/** Só no modo limitado: interrompe loop sem fim */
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

	/** Faz o luajava enxergar também as classes do app */
	/** Precisa ser público: o LuaJ cria esta classe por reflexão */
	public static class Java extends LuajavaLib {
		public Java() {
		}

		protected Class classForName(String nome) throws ClassNotFoundException {
			return Class.forName(nome, true, CatroidApplication.class.getClassLoader());
		}
	}

	private interface Funcao {
		LuaValue rodar(Varargs a);
	}

	public final Globals g = new Globals();
	public final Map<String, Bloco> blocos = new LinkedHashMap<>();
	public final boolean livre;
	private Limite limite;
	/** objeto que está rodando o código agora */
	private Scope scope;

	private long alterado;
	private static final Map<String, UwuMotorLua> ARQUIVOS = new HashMap<>();

	public static boolean modoLivre() {
		return PreferenceManager.getDefaultSharedPreferences(CatroidApplication.getAppContext())
				.getBoolean("setting_uwu_lua_livre", false);
	}

	public UwuMotorLua() {
		livre = modoLivre();
		g.load(new JseBaseLib());
		g.load(new PackageLib());
		g.load(new Bit32Lib());
		g.load(new TableLib());
		g.load(new StringLib());
		g.load(new JseMathLib());
		if (livre) {
			g.load(new CoroutineLib());
			g.load(new JseIoLib());
			g.load(new JseOsLib());
			g.load(new Java());
		} else {
			limite = new Limite();
			g.load(limite);
		}
		LoadState.install(g);
		LuaC.install(g);
		if (!livre) {
			for (String nome : new String[] {"package", "require", "dofile", "loadfile", "debug"}) {
				g.set(nome, LuaValue.NIL);
			}
		} else {
			g.set("contexto", CoerceJavaToLua.coerce(CatroidApplication.getAppContext()));
		}
		registrarFuncoes();
	}

	/** O ambiente de um arquivo de plugin; relê quando o arquivo ou o modo mudam */
	public static synchronized UwuMotorLua doArquivo(File arquivo) {
		UwuMotorLua motor = ARQUIVOS.get(arquivo.getPath());
		if (motor != null && motor.alterado == arquivo.lastModified()
				&& motor.livre == modoLivre()) {
			return motor;
		}
		motor = new UwuMotorLua();
		motor.alterado = arquivo.lastModified();
		ARQUIVOS.put(arquivo.getPath(), motor);
		try (Reader leitor = new InputStreamReader(new FileInputStream(arquivo),
				StandardCharsets.UTF_8)) {
			motor.reiniciarLimite();
			motor.g.load(leitor, arquivo.getName()).call();
		} catch (Throwable erro) {
			avisar(arquivo.getName() + ": " + erro.getMessage());
		}
		return motor;
	}

	public static void avisar(final String texto) {
		new Handler(Looper.getMainLooper()).post(() -> Toast
				.makeText(CatroidApplication.getAppContext(), texto, Toast.LENGTH_LONG).show());
	}

	public void reiniciarLimite() {
		if (limite != null) {
			limite.passos = 0;
		}
	}

	public void usar(Scope atual) {
		scope = atual;
		if (livre && StageActivity.activeStageActivity != null) {
			g.set("atividade", CoerceJavaToLua.coerce(StageActivity.activeStageActivity.get()));
		}
	}

	private Sprite eu() {
		if (scope == null) {
			throw new LuaError("essa função só funciona dentro de um bloco");
		}
		return scope.getSprite();
	}

	private static float numero(Varargs a, int posicao) {
		return (float) a.checkdouble(posicao);
	}

	private UserVariable variavel(String nome) {
		eu();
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

	private void registrarFuncoes() {
		funcao("bloco", a -> {
			Bloco bloco = new Bloco();
			bloco.nome = a.checkjstring(1);
			if (a.arg(2).istable()) {
				LuaTable campos = a.arg(2).checktable();
				for (int i = 1; i <= campos.length(); i++) {
					bloco.campos.add(campos.get(i).tojstring());
				}
				bloco.funcao = a.checkfunction(3);
			} else {
				bloco.funcao = a.checkfunction(2);
			}
			blocos.put(bloco.nome, bloco);
			return LuaValue.NIL;
		});
		funcao("x", a -> LuaValue.valueOf(eu().look.getXInUserInterfaceDimensionUnit()));
		funcao("y", a -> LuaValue.valueOf(eu().look.getYInUserInterfaceDimensionUnit()));
		funcao("mover", a -> {
			eu().look.setPositionInUserInterfaceDimensionUnit(numero(a, 1), numero(a, 2));
			return LuaValue.NIL;
		});
		funcao("mudar", a -> {
			Sprite s = eu();
			s.look.setPositionInUserInterfaceDimensionUnit(
					s.look.getXInUserInterfaceDimensionUnit() + numero(a, 1),
					s.look.getYInUserInterfaceDimensionUnit() + numero(a, 2));
			return LuaValue.NIL;
		});
		funcao("apontar", a -> {
			eu().look.setMotionDirectionInUserInterfaceDimensionUnit(numero(a, 1));
			return LuaValue.NIL;
		});
		funcao("direcao", a -> LuaValue.valueOf(
				eu().look.getMotionDirectionInUserInterfaceDimensionUnit()));
		funcao("tamanho", a -> {
			if (a.narg() > 0) {
				eu().look.setSizeInUserInterfaceDimensionUnit(numero(a, 1));
			}
			return LuaValue.valueOf(eu().look.getSizeInUserInterfaceDimensionUnit());
		});
		funcao("transparencia", a -> {
			eu().look.setTransparencyInUserInterfaceDimensionUnit(numero(a, 1));
			return LuaValue.NIL;
		});
		funcao("visivel", a -> {
			eu().look.setLookVisible(a.arg1().toboolean());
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
			envio.setActor(eu().look);
			envio.act(0);
			return LuaValue.NIL;
		});
		funcao("camera", a -> {
			Camera camera = eu().look.getStage().getCamera();
			camera.position.set(numero(a, 1), numero(a, 2), camera.position.z);
			camera.update();
			return LuaValue.NIL;
		});
		funcao("tempo", a -> LuaValue.valueOf(System.nanoTime() / 1e9));
	}
}
