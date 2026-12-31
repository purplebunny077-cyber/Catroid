package org.catrobat.catroid.uwu;

import android.content.Context;
import android.os.SystemClock;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;

import org.catrobat.catroid.BuildConfig;
import org.catrobat.catroid.CatroidApplication;
import org.catrobat.catroid.ProjectManager;
import org.catrobat.catroid.content.Look;
import org.catrobat.catroid.content.Project;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.formulaeditor.UserList;
import org.catrobat.catroid.formulaeditor.UserVariable;
import org.catrobat.catroid.stage.StageActivity;
import org.catrobat.catroid.stage.StageListener;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Salva e restaura o jogo: cena, objetos, clones, variáveis, listas e câmera. */
public final class UwuSave {

	public static final String PADRAO = "padrão";
	private static final String FIM = ".uwusave";

	private static Object jogoAtual;
	private static String pastaEscolhida = "";
	/** "salvou" ou "carregou" -> quando e em qual slot */
	private static final Map<String, Long> QUANDO = new HashMap<>();
	private static final Map<String, String> ONDE = new HashMap<>();

	private UwuSave() {
	}

	/** Cada jogo aberto começa sem pasta escolhida e sem eventos */
	private static void conferirJogo() {
		Object agora = StageActivity.activeStageActivity == null
				? null : StageActivity.activeStageActivity.get();
		if (agora != jogoAtual) {
			jogoAtual = agora;
			pastaEscolhida = "";
			QUANDO.clear();
			ONDE.clear();
		}
	}

	private static String limpar(String nome) {
		return nome.trim().replace('/', '_').replace('\\', '_').replace("..", "_");
	}

	/** No editor cada projeto tem sua pasta; no APK exportado o app já é só do jogo */
	public static File base() {
		Context context = CatroidApplication.getAppContext();
		File raiz = context.getExternalFilesDir(null);
		File saves = new File(raiz != null ? raiz : context.getFilesDir(), "saves");
		if (BuildConfig.FEATURE_APK_GENERATOR_ENABLED) {
			return saves;
		}
		return new File(saves, limpar(ProjectManager.getInstance().getCurrentProject().getName()));
	}

	private static File pasta() {
		conferirJogo();
		return pastaEscolhida.isEmpty() ? base() : new File(base(), pastaEscolhida);
	}

	private static File arquivo(String slot) {
		String nome = limpar(slot);
		return new File(pasta(), (nome.isEmpty() ? PADRAO : nome) + FIM);
	}

	public static void criarPasta(String nome) {
		if (!limpar(nome).isEmpty()) {
			new File(base(), limpar(nome)).mkdirs();
		}
	}

	public static void usarPasta(String nome) {
		conferirJogo();
		pastaEscolhida = limpar(nome);
	}

	public static void excluir(String slot) {
		arquivo(slot).delete();
	}

	/** O arquivo continua existindo, mas vazio */
	public static void formatar(String slot) {
		File arquivo = arquivo(slot);
		if (arquivo.exists()) {
			try (FileOutputStream saida = new FileOutputStream(arquivo)) {
				saida.flush();
			} catch (IOException ignored) {
				// fica como estava
			}
		}
	}

	private static void acontecer(String tipo, String slot) {
		conferirJogo();
		QUANDO.put(tipo, SystemClock.uptimeMillis());
		ONDE.put(tipo, limpar(slot).isEmpty() ? PADRAO : limpar(slot));
	}

	/** slot vazio vale para qualquer um */
	public static boolean aconteceu(String tipo, String slot) {
		conferirJogo();
		Long quando = QUANDO.get(tipo);
		return quando != null && SystemClock.uptimeMillis() - quando < 300
				&& (slot.trim().isEmpty() || limpar(slot).equals(ONDE.get(tipo)));
	}

	public static void salvar(String slot) {
		StageListener palco = StageActivity.stageListener;
		Project projeto = ProjectManager.getInstance().getCurrentProject();
		try {
			JSONObject tudo = new JSONObject();
			tudo.put("cena", ProjectManager.getInstance().getCurrentlyPlayingScene().getName());
			tudo.put("variaveis", variaveis(projeto.getUserVariables()));
			tudo.put("listas", listas(projeto.getUserLists()));
			JSONArray objetos = new JSONArray();
			JSONArray clones = new JSONArray();
			for (Sprite sprite : palco.getSpritesFromStage()) {
				JSONObject o = estado(sprite);
				if (sprite.isClone) {
					o.put("nome", sprite.myOriginal.getName());
					clones.put(o);
				} else {
					o.put("nome", sprite.getName());
					objetos.put(o);
				}
			}
			tudo.put("objetos", objetos);
			tudo.put("clones", clones);
			Camera camera = palco.getStage().getCamera();
			tudo.put("cameraX", camera.position.x);
			tudo.put("cameraY", camera.position.y);

			pasta().mkdirs();
			// grava num temporário para um fechamento no meio não estragar o save
			File destino = arquivo(slot);
			File temporario = new File(destino.getPath() + ".novo");
			try (FileOutputStream saida = new FileOutputStream(temporario)) {
				saida.write(tudo.toString().getBytes(StandardCharsets.UTF_8));
			}
			destino.delete();
			if (temporario.renameTo(destino)) {
				acontecer("salvou", slot);
			}
		} catch (Exception e) {
			UwuMotorLua.avisar("Não consegui salvar: " + e.getMessage());
		}
	}

	/** Sem save (ou save formatado) não faz nada */
	public static void carregar(final String slot) {
		File arquivo = arquivo(slot);
		if (!arquivo.exists() || arquivo.length() == 0) {
			return;
		}
		final JSONObject tudo;
		try (FileInputStream entrada = new FileInputStream(arquivo)) {
			byte[] dados = new byte[(int) arquivo.length()];
			int lido = 0;
			while (lido < dados.length) {
				int n = entrada.read(dados, lido, dados.length - lido);
				if (n < 0) {
					break;
				}
				lido += n;
			}
			tudo = new JSONObject(new String(dados, StandardCharsets.UTF_8));
		} catch (Exception e) {
			UwuMotorLua.avisar("O save está estragado");
			return;
		}
		// cada passo espera a cena e os scripts iniciais rodarem
		Gdx.app.postRunnable(() -> {
			StageActivity.stageListener.startScene(tudo.optString("cena"));
			depois(3, () -> {
				restaurar(tudo);
				depois(3, () -> {
					restaurarClones(tudo);
					acontecer("carregou", slot);
				});
			});
		});
	}

	private static void depois(int quadros, Runnable acao) {
		if (quadros <= 0) {
			acao.run();
		} else {
			Gdx.app.postRunnable(() -> depois(quadros - 1, acao));
		}
	}

	private static void restaurar(JSONObject tudo) {
		try {
			StageListener palco = StageActivity.stageListener;
			Project projeto = ProjectManager.getInstance().getCurrentProject();
			aplicarVariaveis(projeto.getUserVariables(), tudo.getJSONObject("variaveis"));
			aplicarListas(projeto.getUserLists(), tudo.getJSONObject("listas"));
			for (Sprite sprite : new ArrayList<>(palco.getSpritesFromStage())) {
				if (sprite.isClone) {
					palco.removeClonedSpriteFromStage(sprite);
				}
			}
			JSONArray objetos = tudo.getJSONArray("objetos");
			for (Sprite sprite : palco.getSpritesFromStage()) {
				for (int i = 0; i < objetos.length(); i++) {
					if (sprite.getName().equals(objetos.getJSONObject(i).optString("nome"))) {
						aplicar(sprite, objetos.getJSONObject(i));
					}
				}
			}
			JSONArray clones = tudo.getJSONArray("clones");
			for (int i = 0; i < clones.length(); i++) {
				Sprite original = procurar(clones.getJSONObject(i).optString("nome"));
				if (original != null) {
					palco.cloneSpriteAndAddToStage(original);
				}
			}
			Camera camera = palco.getStage().getCamera();
			camera.position.set((float) tudo.getDouble("cameraX"),
					(float) tudo.getDouble("cameraY"), camera.position.z);
			camera.update();
		} catch (Exception e) {
			UwuMotorLua.avisar("Não consegui carregar: " + e.getMessage());
		}
	}

	/** Depois que os scripts "começar como clone" rodaram */
	private static void restaurarClones(JSONObject tudo) {
		try {
			JSONArray salvos = tudo.getJSONArray("clones");
			List<Sprite> vivos = new ArrayList<>();
			for (Sprite sprite : StageActivity.stageListener.getSpritesFromStage()) {
				if (sprite.isClone) {
					vivos.add(sprite);
				}
			}
			int proximo = 0;
			for (int i = 0; i < salvos.length() && proximo < vivos.size(); i++) {
				JSONObject o = salvos.getJSONObject(i);
				for (int j = proximo; j < vivos.size(); j++) {
					if (vivos.get(j).myOriginal.getName().equals(o.optString("nome"))) {
						aplicar(vivos.get(j), o);
						vivos.add(proximo++, vivos.remove(j));
						break;
					}
				}
			}
		} catch (JSONException e) {
			UwuMotorLua.avisar("Não consegui restaurar os clones");
		}
	}

	private static Sprite procurar(String nome) {
		for (Sprite sprite : StageActivity.stageListener.getSpritesFromStage()) {
			if (!sprite.isClone && sprite.getName().equals(nome)) {
				return sprite;
			}
		}
		return null;
	}

	private static JSONObject estado(Sprite sprite) throws JSONException {
		Look look = sprite.look;
		return new JSONObject()
				.put("x", look.getXInUserInterfaceDimensionUnit())
				.put("y", look.getYInUserInterfaceDimensionUnit())
				.put("tamanho", look.getSizeInUserInterfaceDimensionUnit())
				.put("direcao", look.getMotionDirectionInUserInterfaceDimensionUnit())
				.put("rotacao", look.getRotationMode())
				.put("visivel", look.isLookVisible())
				.put("transparencia", look.getTransparencyInUserInterfaceDimensionUnit())
				.put("brilho", look.getBrightnessInUserInterfaceDimensionUnit())
				.put("cor", look.getColorInUserInterfaceDimensionUnit())
				.put("camada", look.getZIndex())
				.put("aparencia", sprite.getLookList().indexOf(look.getLookData()))
				.put("variaveis", variaveis(sprite.getUserVariables()))
				.put("listas", listas(sprite.getUserLists()));
	}

	private static void aplicar(Sprite sprite, JSONObject o) throws JSONException {
		Look look = sprite.look;
		int aparencia = o.optInt("aparencia", -1);
		if (aparencia >= 0 && aparencia < sprite.getLookList().size()) {
			look.setLookData(sprite.getLookList().get(aparencia));
		}
		look.setRotationMode(o.getInt("rotacao"));
		look.setMotionDirectionInUserInterfaceDimensionUnit((float) o.getDouble("direcao"));
		look.setSizeInUserInterfaceDimensionUnit((float) o.getDouble("tamanho"));
		look.setPositionInUserInterfaceDimensionUnit((float) o.getDouble("x"),
				(float) o.getDouble("y"));
		look.setLookVisible(o.getBoolean("visivel"));
		look.setTransparencyInUserInterfaceDimensionUnit((float) o.getDouble("transparencia"));
		look.setBrightnessInUserInterfaceDimensionUnit((float) o.getDouble("brilho"));
		look.setColorInUserInterfaceDimensionUnit((float) o.getDouble("cor"));
		look.setZIndex(o.optInt("camada", look.getZIndex()));
		aplicarVariaveis(sprite.getUserVariables(), o.getJSONObject("variaveis"));
		aplicarListas(sprite.getUserLists(), o.getJSONObject("listas"));
	}

	private static JSONObject variaveis(List<UserVariable> variaveis) throws JSONException {
		JSONObject json = new JSONObject();
		for (UserVariable v : variaveis) {
			json.put(v.getName(), v.getValue());
		}
		return json;
	}

	private static void aplicarVariaveis(List<UserVariable> variaveis, JSONObject json) {
		for (UserVariable v : variaveis) {
			Object valor = json.opt(v.getName());
			if (valor instanceof Number) {
				v.setValue(((Number) valor).doubleValue());
			} else if (valor != null) {
				v.setValue(valor);
			}
		}
	}

	private static JSONObject listas(List<UserList> listas) throws JSONException {
		JSONObject json = new JSONObject();
		for (UserList lista : listas) {
			json.put(lista.getName(), new JSONArray(new ArrayList<>(lista.getValue())));
		}
		return json;
	}

	private static void aplicarListas(List<UserList> listas, JSONObject json) {
		for (UserList lista : listas) {
			JSONArray valores = json.optJSONArray(lista.getName());
			if (valores == null) {
				continue;
			}
			lista.getValue().clear();
			for (int i = 0; i < valores.length(); i++) {
				Object valor = valores.opt(i);
				lista.getValue().add(valor instanceof Number
						? (Object) ((Number) valor).doubleValue() : valor);
			}
		}
	}

	/** Nomes dos saves já criados, para o editor oferecer */
	public static List<String> nomes() {
		List<String> nomes = new ArrayList<>();
		try {
			juntar(base(), nomes);
		} catch (Exception ignored) {
			// sem projeto aberto
		}
		String[] ordem = nomes.toArray(new String[0]);
		Arrays.sort(ordem);
		return new ArrayList<>(Arrays.asList(ordem));
	}

	private static void juntar(File pasta, List<String> nomes) {
		File[] arquivos = pasta.listFiles();
		if (arquivos == null) {
			return;
		}
		for (File arquivo : arquivos) {
			String nome = arquivo.getName();
			if (arquivo.isDirectory()) {
				juntar(arquivo, nomes);
			} else if (nome.endsWith(FIM)) {
				nome = nome.substring(0, nome.length() - FIM.length());
				if (!nomes.contains(nome)) {
					nomes.add(nome);
				}
			}
		}
	}
}
