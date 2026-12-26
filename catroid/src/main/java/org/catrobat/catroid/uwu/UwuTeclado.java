package org.catrobat.catroid.uwu;

import android.os.SystemClock;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Guarda as teclas apertadas enquanto o jogo roda. */
public final class UwuTeclado {

	private static final class Toque {
		final String tecla;
		final long quando;

		Toque(String tecla, long quando) {
			this.tecla = tecla;
			this.quando = quando;
		}
	}

	private static final Map<String, Long> APERTADAS = new HashMap<>();
	private static final List<Toque> HISTORICO = new ArrayList<>();
	private static final Map<String, Long> ULTIMO = new HashMap<>();

	private UwuTeclado() {
	}

	public static synchronized void registrar(KeyEvent evento) {
		String tecla = nome(evento.getKeyCode());
		if (tecla == null) {
			return;
		}
		long agora = SystemClock.uptimeMillis();
		if (evento.getAction() == KeyEvent.ACTION_UP) {
			APERTADAS.remove(tecla);
		} else if (evento.getAction() == KeyEvent.ACTION_DOWN && evento.getRepeatCount() == 0) {
			APERTADAS.put(tecla, agora);
			ULTIMO.put(tecla, agora);
			HISTORICO.add(new Toque(tecla, agora));
			if (HISTORICO.size() > 200) {
				HISTORICO.remove(0);
			}
		}
	}

	public static synchronized void limpar() {
		APERTADAS.clear();
		HISTORICO.clear();
		ULTIMO.clear();
	}

	public static synchronized boolean apertada(String tecla) {
		String t = normalizar(tecla);
		Long ultimo = ULTIMO.get(t);
		// um toque muito rápido ainda conta por um instante
		return APERTADAS.containsKey(t)
				|| ultimo != null && SystemClock.uptimeMillis() - ultimo < 50;
	}

	/** "a, d": todas seguradas ao mesmo tempo */
	public static synchronized boolean juntas(String lista) {
		List<String> teclas = separar(lista);
		for (String t : teclas) {
			if (!APERTADAS.containsKey(t)) {
				return false;
			}
		}
		return !teclas.isEmpty();
	}

	/** O tempo reinicia a cada tecla; uma tecla errada ou demora recomeça */
	public static synchronized boolean sequencia(String lista, double segundos) {
		List<String> teclas = separar(lista);
		int inicio = HISTORICO.size() - teclas.size();
		if (teclas.isEmpty() || inicio < 0) {
			return false;
		}
		for (int i = 0; i < teclas.size(); i++) {
			Toque toque = HISTORICO.get(inicio + i);
			if (!toque.tecla.equals(teclas.get(i))
					|| i > 0 && toque.quando - HISTORICO.get(inicio + i - 1).quando > segundos * 1000) {
				return false;
			}
		}
		return SystemClock.uptimeMillis() - HISTORICO.get(HISTORICO.size() - 1).quando < 200;
	}

	private static List<String> separar(String lista) {
		List<String> teclas = new ArrayList<>();
		for (String parte : lista.split(",")) {
			if (!parte.trim().isEmpty()) {
				teclas.add(normalizar(parte));
			}
		}
		return teclas;
	}

	private static String normalizar(String tecla) {
		String t = tecla.trim().toLowerCase(Locale.ROOT);
		return "espaco".equals(t) ? "espaço" : "vírgula".equals(t) ? "virgula" : t;
	}

	private static String nome(int codigo) {
		if (codigo >= KeyEvent.KEYCODE_A && codigo <= KeyEvent.KEYCODE_Z) {
			return String.valueOf((char) ('a' + codigo - KeyEvent.KEYCODE_A));
		}
		if (codigo >= KeyEvent.KEYCODE_0 && codigo <= KeyEvent.KEYCODE_9) {
			return String.valueOf((char) ('0' + codigo - KeyEvent.KEYCODE_0));
		}
		switch (codigo) {
			case KeyEvent.KEYCODE_DPAD_UP:
				return "cima";
			case KeyEvent.KEYCODE_DPAD_DOWN:
				return "baixo";
			case KeyEvent.KEYCODE_DPAD_LEFT:
				return "esquerda";
			case KeyEvent.KEYCODE_DPAD_RIGHT:
				return "direita";
			case KeyEvent.KEYCODE_SPACE:
				return "espaço";
			case KeyEvent.KEYCODE_ENTER:
				return "enter";
			case KeyEvent.KEYCODE_SHIFT_LEFT:
			case KeyEvent.KEYCODE_SHIFT_RIGHT:
				return "shift";
			case KeyEvent.KEYCODE_CTRL_LEFT:
			case KeyEvent.KEYCODE_CTRL_RIGHT:
				return "ctrl";
			case KeyEvent.KEYCODE_ESCAPE:
				return "esc";
			case KeyEvent.KEYCODE_COMMA:
				return "virgula";
			default:
				return null;
		}
	}
}
