package org.catrobat.catroid.content.actions;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.ProjectManager;
import org.catrobat.catroid.content.Scope;
import org.catrobat.catroid.formulaeditor.Formula;
import org.catrobat.catroid.stage.StageActivity;
import org.catrobat.catroid.uwu.UwuAnimacao;
import org.catrobat.catroid.uwu.UwuTextoView;

import java.io.File;

/** Mostra o texto e o script continua; some com o bloco Pular diálogo ou outro Diálogo. */
public class UwuDialogAction extends Action {

	private Scope scope;
	private Formula texto;
	private Formula velocidade;
	private String estilo;
	private String fonte;
	/** X, Y, largura, altura, tamanho e cor */
	private Formula[] medidas;


	/** Fecha o diálogo que está na tela; só é usado na thread da interface */
	private static Runnable fecharAtual;
	/** Caixa e texto na tela agora */
	private static volatile View caixaAtual;
	private static volatile String mensagemAtual;

	private View caixa;
	private boolean iniciado;
	/** segundos que o script espera e que já passaram */
	private float segundos;
	private float passou;

	public void configurar(Scope scope, Formula texto, Formula velocidade, String estilo,
			String fonte, Formula[] medidas) {
		this.medidas = medidas;
		this.fonte = fonte;
		this.scope = scope;
		this.texto = texto;
		this.velocidade = velocidade;
		this.estilo = estilo;
	}

	@Override
	public boolean act(float delta) {
		if (iniciado) {
			passou += delta;
			// acaba quando o tempo termina, ou se outro bloco tirou este texto da tela
			return passou >= segundos || caixaAtual != caixa;
		}
		final StageActivity activity = StageActivity.activeStageActivity == null
				? null : StageActivity.activeStageActivity.get();
		if (activity == null) {
			return true;
		}
		final String mensagem = lerTexto();
		// o mesmo bloco repetido com o mesmo texto não recomeça a escrita
		if (caixa != null && caixa == caixaAtual && mensagem.equals(mensagemAtual)
				&& caixa.getContext() == activity) {
			return true;
		}
		segundos = lerSegundos();
		passou = 0;
		UwuAnimacao animacao = "por letra".equals(estilo) || "por palavra".equals(estilo)
				? null : UwuAnimacao.carregar(estilo);
		final UwuTextoView nova = new UwuTextoView(activity, mensagem,
				"por palavra".equals(estilo), (long) (segundos * 1000), animacao, carregarFonte(), lerCor());
		final float[] caixaNoJogo = {numero(0, 0), numero(1, -200), numero(2, 400),
				numero(3, 200), numero(4, 100)};
		nova.definirEspaco(numero(6, 0) / 100);
		caixa = nova;
		caixaAtual = nova;
		mensagemAtual = mensagem;
		activity.runOnUiThread(() -> mostrar(activity, nova, caixaNoJogo));
		iniciado = true;
		return segundos <= 0;
	}

	@Override
	public void restart() {
		iniciado = false;
		passou = 0;
	}

	private String lerTexto() {
		try {
			return texto.interpretString(scope);
		} catch (Exception e) {
			return "";
		}
	}

	private float lerSegundos() {
		try {
			return Math.max(0, velocidade.interpretFloat(scope));
		} catch (Exception e) {
			return 2;
		}
	}

	private float numero(int indice, float padrao) {
		try {
			return medidas[indice].interpretFloat(scope);
		} catch (Exception e) {
			return padrao;
		}
	}

	private int lerCor() {
		try {
			return Color.parseColor(medidas[5].interpretString(scope).trim());
		} catch (Exception e) {
			return Color.WHITE;
		}
	}

	/** Coloca a caixa invisível usando as coordenadas do jogo: 0,0 é o centro */
	private void mostrar(StageActivity activity, final UwuTextoView view, float[] caixa) {
		View tela = activity.findViewById(android.R.id.content);
		float larguraJogo = 720;
		float alturaJogo = 1280;
		try {
			larguraJogo = ProjectManager.getInstance().getCurrentProject()
					.getXmlHeader().virtualScreenWidth;
			alturaJogo = ProjectManager.getInstance().getCurrentProject()
					.getXmlHeader().virtualScreenHeight;
		} catch (Exception ignored) {
			// fica o tamanho padrão
		}
		float escala = Math.min(tela.getWidth() / larguraJogo, tela.getHeight() / alturaJogo);
		int largura = Math.max(1, (int) (caixa[2] * escala));
		int altura = Math.max(1, (int) (caixa[3] * escala));
		view.definirTamanho(48 * escala * caixa[4] / 100);

		FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(largura, altura,
				Gravity.TOP | Gravity.LEFT);
		params.leftMargin = (int) (tela.getWidth() / 2f + caixa[0] * escala - largura / 2f);
		params.topMargin = (int) (tela.getHeight() / 2f - caixa[1] * escala - altura / 2f);
		// um diálogo novo toma o lugar do anterior
		if (fecharAtual != null) {
			fecharAtual.run();
			fecharAtual = null;
		}
		activity.addContentView(view, params);
		((ViewGroup) view.getParent()).setClipChildren(false);

		// sem clique: os toques passam para o jogo
		fecharAtual = () -> remover(view);
	}

	public static void pular() {
		new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
			Runnable fechar = fecharAtual;
			fecharAtual = null;
			if (fechar != null) {
				fechar.run();
			}
		});
	}

	private Typeface carregarFonte() {
		if (fonte == null || "padrão".equals(fonte)) {
			return Typeface.DEFAULT;
		}
		if ("serifa".equals(fonte)) {
			return Typeface.SERIF;
		}
		if ("máquina".equals(fonte)) {
			return Typeface.MONOSPACE;
		}
		try {
			File pasta = new File(ProjectManager.getInstance().getCurrentProject().getDirectory(),
					"addons");
			return Typeface.createFromFile(new File(pasta, fonte));
		} catch (Exception e) {
			return Typeface.DEFAULT;
		}
	}

	private static void remover(View view) {
		if (view.getParent() != null) {
			((ViewGroup) view.getParent()).removeView(view);
		}
		if (caixaAtual == view) {
			caixaAtual = null;
		}
	}
}
