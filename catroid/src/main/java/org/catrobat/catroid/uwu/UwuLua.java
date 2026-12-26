package org.catrobat.catroid.uwu;

import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.catrobat.catroid.CatroidApplication;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseMathLib;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Roda os plugins .lua. Eles só mudam a aparência desenhada, nunca o objeto de verdade. */
public final class UwuLua {

	private static final class Script {
		long alterado;
		/** null se o arquivo deu erro */
		LuaValue desenhar;
	}

	private static final Map<String, Script> CARREGADOS = new HashMap<>();
	private static final long COMECO = System.nanoTime();

	/** O que o plugin pediu para este quadro */
	public static final class Ajuste {
		public float dx;
		public float dy;
		public float rotacao;
		public float escalaX = 1;
		public float escalaY = 1;
		public float alfa = 1;
	}

	/** Guardado em cada objeto, para o plugin lembrar coisas dele */
	public static final class Estado {
		private final LuaTable dados = new LuaTable();
		private float ultimoX = Float.NaN;
		private float ultimoY;

		public Ajuste calcular(List<File> plugins, float x, float y, float largura, float altura,
				boolean fundo, boolean clone, float dt) {
			float passo = Math.max(dt, 0.001f);
			float vx = Float.isNaN(ultimoX) ? 0 : (x - ultimoX) / passo;
			float vy = Float.isNaN(ultimoX) ? 0 : (y - ultimoY) / passo;
			ultimoX = x;
			ultimoY = y;

			LuaTable o = new LuaTable();
			o.set("x", x);
			o.set("y", y);
			o.set("vx", vx);
			o.set("vy", vy);
			o.set("largura", largura);
			o.set("altura", altura);
			o.set("fundo", LuaValue.valueOf(fundo));
			o.set("clone", LuaValue.valueOf(clone));
			o.set("tempo", (System.nanoTime() - COMECO) / 1e9);
			o.set("dt", passo);
			o.set("dados", dados);
			o.set("dx", 0);
			o.set("dy", 0);
			o.set("rotacao", 0);
			o.set("escalaX", 1);
			o.set("escalaY", 1);
			o.set("alfa", 1);

			for (File arquivo : plugins) {
				Script script = carregar(arquivo);
				if (script.desenhar == null) {
					continue;
				}
				try {
					script.desenhar.call(o);
				} catch (Throwable erro) {
					script.desenhar = null;
					avisar(arquivo, erro);
				}
			}

			Ajuste a = new Ajuste();
			try {
				a.dx = (float) o.get("dx").todouble();
				a.dy = (float) o.get("dy").todouble();
				a.rotacao = (float) o.get("rotacao").todouble();
				a.escalaX = (float) o.get("escalaX").todouble();
				a.escalaY = (float) o.get("escalaY").todouble();
				a.alfa = (float) Math.max(0, Math.min(1, o.get("alfa").todouble()));
			} catch (Throwable ignored) {
				// valor que não é número: fica sem ajuste
			}
			return a;
		}
	}

	private UwuLua() {
	}

	/** Relê o arquivo só quando ele muda */
	private static Script carregar(File arquivo) {
		Script script = CARREGADOS.get(arquivo.getPath());
		if (script != null && script.alterado == arquivo.lastModified()) {
			return script;
		}
		script = new Script();
		script.alterado = arquivo.lastModified();
		CARREGADOS.put(arquivo.getPath(), script);
		try (Reader leitor = new InputStreamReader(new FileInputStream(arquivo),
				StandardCharsets.UTF_8)) {
			Globals g = caixaDeAreia();
			g.load(leitor, arquivo.getName()).call();
			LuaValue funcao = g.get("desenhar");
			if (funcao.isfunction()) {
				script.desenhar = funcao;
			} else {
				avisar(arquivo, new Exception("falta a função desenhar(o)"));
			}
		} catch (Throwable erro) {
			avisar(arquivo, erro);
		}
		return script;
	}

	/** Lua sem acesso a arquivos, ao sistema ou ao Java */
	private static Globals caixaDeAreia() {
		Globals g = new Globals();
		g.load(new JseBaseLib());
		g.load(new PackageLib());
		g.load(new Bit32Lib());
		g.load(new TableLib());
		g.load(new StringLib());
		g.load(new JseMathLib());
		LoadState.install(g);
		LuaC.install(g);
		for (String nome : new String[] {"package", "require", "dofile", "loadfile"}) {
			g.set(nome, LuaValue.NIL);
		}
		return g;
	}

	private static void avisar(File arquivo, Throwable erro) {
		final String texto = arquivo.getName() + ": " + erro.getMessage();
		new Handler(Looper.getMainLooper()).post(() -> Toast
				.makeText(CatroidApplication.getAppContext(), texto, Toast.LENGTH_LONG).show());
	}
}
