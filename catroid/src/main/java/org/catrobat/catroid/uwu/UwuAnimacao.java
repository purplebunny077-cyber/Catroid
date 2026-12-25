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

		public Quadro() {
		}

		public Quadro(Quadro outro) {
			x = outro.x;
			y = outro.y;
			a = outro.a;
		}
	}

	public String nome = "";
	public boolean porPalavra;
	public boolean suave = true;
	/** só para a prévia do editor */
	public float duracaoPrevia = 1;
	public final List<Quadro> quadros = new ArrayList<>();

	/** Estado da letra com o progresso t, de 0 a 1 */
	public Quadro em(float t) {
		int n = quadros.size();
		if (n == 1) {
			return quadros.get(0);
		}
		if (!suave) {
			return quadros.get(Math.min((int) (t * n), n - 1));
		}
		float posicao = t * (n - 1);
		int i = Math.min((int) posicao, n - 2);
		float f = posicao - i;
		Quadro de = quadros.get(i);
		Quadro ate = quadros.get(i + 1);
		Quadro meio = new Quadro();
		meio.x = de.x + (ate.x - de.x) * f;
		meio.y = de.y + (ate.y - de.y) * f;
		meio.a = de.a + (ate.a - de.a) * f;
		return meio;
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
			JSONArray lista = json.getJSONArray("quadros");
			for (int i = 0; i < lista.length(); i++) {
				JSONObject q = lista.getJSONObject(i);
				Quadro quadro = new Quadro();
				quadro.x = (float) q.optDouble("x", 0);
				quadro.y = (float) q.optDouble("y", 0);
				quadro.a = (float) q.optDouble("a", 1);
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
				lista.put(new JSONObject().put("x", q.x).put("y", q.y).put("a", q.a));
			}
			JSONObject json = new JSONObject().put("porPalavra", porPalavra)
					.put("suave", suave).put("quadros", lista);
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
