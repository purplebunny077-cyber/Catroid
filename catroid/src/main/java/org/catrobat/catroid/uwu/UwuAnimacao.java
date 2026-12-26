package org.catrobat.catroid.uwu;

import org.catrobat.catroid.ProjectManager;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Animação de texto feita no Pocket Animate, guardada nos addons do projeto. */
public class UwuAnimacao {

	public static final String FIM = ".uwuanim";

	/** Posição em dp a partir do lugar normal da letra, e visibilidade de 0 a 1 */
	public static class Quadro {
		public float x;
		public float y;
		public float a = 1;
		/** rotação em graus */
		public float r;
		/** tamanho: 1 é o normal */
		public float s = 1;
		/** segundos até o próximo quadro */
		public float t = 0.3f;

		public Quadro() {
		}

		public Quadro(Quadro outro) {
			x = outro.x;
			y = outro.y;
			a = outro.a;
			r = outro.r;
			s = outro.s;
			t = outro.t;
		}
	}

	public String nome = "";
	public boolean porPalavra;
	public boolean suave = true;
	public boolean loop;

	public static final int QUADROS = 0;
	public static final int PIXELS = 1;
	public static final int HACKER = 2;
	public static final int TREMIDA = 3;
	public int tipo = QUADROS;

	/** Animações que já vêm no app */
	public static final String[] PRONTAS = {"pixels por letra", "pixels por palavra",
			"hacker por letra", "hacker por palavra", "tremida loop"};

	private static UwuAnimacao pronta(String nome) {
		if (!java.util.Arrays.asList(PRONTAS).contains(nome)) {
			return null;
		}
		UwuAnimacao animacao = new UwuAnimacao();
		animacao.nome = nome;
		animacao.tipo = nome.startsWith("pixels") ? PIXELS
				: nome.startsWith("hacker") ? HACKER : TREMIDA;
		animacao.porPalavra = nome.endsWith("palavra");
		animacao.loop = animacao.tipo == TREMIDA;
		animacao.quadros.add(new Quadro());
		return animacao;
	}

	/** Quantos quadros contam tempo */
	private int trechos() {
		return loop || !suave ? quadros.size() : quadros.size() - 1;
	}

	/** Duração de uma volta, em segundos */
	public float duracao() {
		if (tipo == PIXELS || tipo == HACKER) {
			return 1.2f;
		}
		if (tipo == TREMIDA) {
			return 0.2f;
		}
		float total = 0;
		for (int i = 0; i < trechos(); i++) {
			total += Math.max(0.01f, quadros.get(i).t);
		}
		return total;
	}
	public final List<Quadro> quadros = new ArrayList<>();

	/** Estado da letra depois de tantos segundos */
	public Quadro em(float segundos) {
		int n = quadros.size();
		float total = duracao();
		if (loop && total > 0) {
			segundos = segundos % total;
		}
		for (int i = 0; i < trechos(); i++) {
			Quadro de = quadros.get(i);
			float tempo = Math.max(0.01f, de.t);
			if (segundos < tempo) {
				if (!suave) {
					return de;
				}
				Quadro ate = quadros.get((i + 1) % n);
				float f = segundos / tempo;
				Quadro meio = new Quadro();
				meio.x = de.x + (ate.x - de.x) * f;
				meio.y = de.y + (ate.y - de.y) * f;
				meio.a = de.a + (ate.a - de.a) * f;
				meio.r = de.r + (ate.r - de.r) * f;
				meio.s = de.s + (ate.s - de.s) * f;
				return meio;
			}
			segundos -= tempo;
		}
		return quadros.get(n - 1);
	}

	private static File pasta() {
		return new File(ProjectManager.getInstance().getCurrentProject().getDirectory(), "addons");
	}

	public static List<String> listar() {
		List<String> nomes = new ArrayList<>();
		try {
			File[] arquivos = pasta().listFiles();
			if (arquivos != null) {
				for (File arquivo : arquivos) {
					String n = arquivo.getName();
					if (n.endsWith(FIM)) {
						nomes.add(n.substring(0, n.length() - FIM.length()));
					}
				}
			}
		} catch (Exception ignored) {
			// sem projeto aberto
		}
		Collections.sort(nomes);
		return nomes;
	}

	/** null se não existir ou estiver estragada */
	public static UwuAnimacao carregar(String nome) {
		UwuAnimacao pronta = pronta(nome);
		if (pronta != null) {
			return pronta;
		}
		try {
			File arquivo = new File(pasta(), nome + FIM);
			byte[] dados = new byte[(int) arquivo.length()];
			try (FileInputStream entrada = new FileInputStream(arquivo)) {
				int lido = 0;
				while (lido < dados.length) {
					int n = entrada.read(dados, lido, dados.length - lido);
					if (n < 0) {
						break;
					}
					lido += n;
				}
			}
			JSONObject json = new JSONObject(new String(dados, StandardCharsets.UTF_8));
			UwuAnimacao animacao = new UwuAnimacao();
			animacao.nome = nome;
			animacao.porPalavra = json.optBoolean("porPalavra");
			animacao.suave = json.optBoolean("suave", true);
			animacao.loop = json.optBoolean("loop");
			JSONArray lista = json.getJSONArray("quadros");
			for (int i = 0; i < lista.length(); i++) {
				JSONObject q = lista.getJSONObject(i);
				Quadro quadro = new Quadro();
				quadro.x = (float) q.optDouble("x", 0);
				quadro.y = (float) q.optDouble("y", 0);
				quadro.a = (float) q.optDouble("a", 1);
				quadro.r = (float) q.optDouble("r", 0);
				quadro.s = (float) q.optDouble("s", 1);
				quadro.t = (float) q.optDouble("t", 0.3);
				animacao.quadros.add(quadro);
			}
			return animacao.quadros.isEmpty() ? null : animacao;
		} catch (Exception e) {
			return null;
		}
	}

	public boolean salvar() {
		try {
			JSONArray lista = new JSONArray();
			for (Quadro q : quadros) {
				lista.put(new JSONObject().put("x", q.x).put("y", q.y).put("a", q.a)
						.put("r", q.r).put("s", q.s).put("t", q.t));
			}
			JSONObject json = new JSONObject().put("porPalavra", porPalavra)
					.put("suave", suave).put("loop", loop).put("quadros", lista);
			pasta().mkdirs();
			try (FileOutputStream saida = new FileOutputStream(new File(pasta(), nome + FIM))) {
				saida.write(json.toString().getBytes(StandardCharsets.UTF_8));
			}
			return true;
		} catch (Exception e) {
			return false;
		}
	}
}
