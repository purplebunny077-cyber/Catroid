package org.catrobat.catroid.uwu;

import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;

import org.catrobat.catroid.content.Script;
import org.catrobat.catroid.content.WhenScript;
import org.catrobat.catroid.content.WhenTouchDownScript;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;
import org.catrobat.catroid.io.SoundManager;
import org.catrobat.catroid.stage.StageActivity;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Pausa do jogo e objetos congelados. Scripts de toque continuam funcionando. */
public final class UwuPausa {

	private static Object jogoAtual;
	private static boolean pausado;
	private static final Set<Actor> CONGELADOS = Collections.newSetFromMap(new WeakHashMap<>());
	/** scripts com Play ou Descongelar, para uma mensagem conseguir soltar o jogo */
	private static final Set<Script> LIBERADOS = Collections.newSetFromMap(new WeakHashMap<>());

	private UwuPausa() {
	}

	/** Um jogo aberto de novo começa sem pausa */
	private static void conferirJogo() {
		Object agora = StageActivity.activeStageActivity == null
				? null : StageActivity.activeStageActivity.get();
		if (agora != jogoAtual) {
			jogoAtual = agora;
			pausado = false;
			CONGELADOS.clear();
		}
	}

	public static void pausar() {
		conferirJogo();
		pausado = true;
		SoundManager.getInstance().pause();
	}

	public static void play() {
		conferirJogo();
		pausado = false;
		SoundManager.getInstance().resume();
	}

	public static void congelar(Actor objeto) {
		conferirJogo();
		CONGELADOS.add(objeto);
	}

	public static void descongelar(Actor objeto) {
		conferirJogo();
		CONGELADOS.remove(objeto);
	}

	public static void liberar(Script script) {
		if (script != null) {
			LIBERADOS.add(script);
		}
	}

	public static boolean parado(Actor objeto) {
		conferirJogo();
		return pausado || CONGELADOS.contains(objeto);
	}

	public static boolean podeRodar(Actor objeto, Action acao) {
		if (!parado(objeto)) {
			return true;
		}
		if (!(acao instanceof ScriptSequenceAction)) {
			return false;
		}
		Script script = ((ScriptSequenceAction) acao).getScript();
		return script instanceof WhenScript || script instanceof WhenTouchDownScript
				|| LIBERADOS.contains(script);
	}
}
