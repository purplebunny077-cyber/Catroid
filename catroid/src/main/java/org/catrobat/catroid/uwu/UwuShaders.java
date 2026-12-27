package org.catrobat.catroid.uwu;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

import java.util.HashMap;
import java.util.Map;

/** Compila uma vez os shaders que os plugins entregam. */
public final class UwuShaders {

	private static final String VERTICE = "attribute vec4 a_position;\n"
			+ "attribute vec4 a_color;\n"
			+ "attribute vec2 a_texCoord0;\n"
			+ "uniform mat4 u_projTrans;\n"
			+ "varying vec4 v_color;\n"
			+ "varying vec2 v_texCoords;\n"
			+ "void main() {\n"
			+ "  v_color = a_color;\n"
			+ "  v_color.a = v_color.a * (255.0 / 254.0);\n"
			+ "  v_texCoords = a_texCoord0;\n"
			+ "  gl_Position = u_projTrans * a_position;\n"
			+ "}\n";

	private static final Map<String, ShaderProgram> PRONTOS = new HashMap<>();
	private static final long COMECO = System.nanoTime();
	private static Application dono;

	private UwuShaders() {
	}

	/** null se o código não compilar (o erro aparece uma vez) */
	public static ShaderProgram obter(String codigo) {
		if (dono != Gdx.app) {
			// outro jogo foi aberto: os programas antigos não valem mais
			PRONTOS.clear();
			dono = Gdx.app;
		}
		if (PRONTOS.containsKey(codigo)) {
			return PRONTOS.get(codigo);
		}
		String cabecalho = "#ifdef GL_ES\nprecision mediump float;\n#endif\n";
		ShaderProgram programa = new ShaderProgram(VERTICE,
				codigo.contains("precision ") ? codigo : cabecalho + codigo);
		if (!programa.isCompiled()) {
			UwuMotorLua.avisar("Shader: " + programa.getLog());
			programa.dispose();
			programa = null;
		}
		PRONTOS.put(codigo, programa);
		return programa;
	}

	public static void valores(ShaderProgram programa, float valor, float largura, float altura) {
		if (programa.hasUniform("u_tempo")) {
			programa.setUniformf("u_tempo", (System.nanoTime() - COMECO) / 1e9f);
		}
		if (programa.hasUniform("u_valor")) {
			programa.setUniformf("u_valor", valor);
		}
		if (programa.hasUniform("u_tamanho")) {
			programa.setUniformf("u_tamanho", largura, altura);
		}
	}
}
