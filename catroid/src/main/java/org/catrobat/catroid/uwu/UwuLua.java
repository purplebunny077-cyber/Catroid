package org.catrobat.catroid.uwu;

import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import java.io.File;
import java.util.List;

/** Roda os plugins .lua. Eles só mudam a aparência desenhada, nunca o objeto de verdade. */
public final class UwuLua {

	private static final long COMECO = System.nanoTime();

	/** O que o plugin pediu para este quadro */
	public static final class Ajuste {
		public float dx;
		public float dy;
		public float rotacao;
		public float escalaX = 1;
		public float escalaY = 1;
		public float alfa = 1;
		/** código GLSL (fragment shader) escolhido pelo plugin, ou null */
		public String shader;
		public float valor;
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
				UwuMotorLua motor = UwuMotorLua.doArquivo(arquivo);
				LuaValue desenhar = motor.g.get("desenhar");
				if (!desenhar.isfunction()) {
					// plugin que só cria blocos
					continue;
				}
				try {
					motor.usar(null);
					motor.reiniciarLimite();
					desenhar.call(o);
				} catch (Throwable erro) {
					motor.g.set("desenhar", LuaValue.NIL);
					UwuMotorLua.avisar(arquivo.getName() + ": " + erro.getMessage());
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
				if (o.get("shader").isstring()) {
					a.shader = o.get("shader").tojstring();
				}
				a.valor = (float) o.get("valor").optdouble(0);
			} catch (Throwable ignored) {
				// valor que não é número: fica sem ajuste
			}
			return a;
		}
	}

	private UwuLua() {
	}

}
