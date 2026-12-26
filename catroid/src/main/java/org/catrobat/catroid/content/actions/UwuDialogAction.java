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

/** Mostra uma caixa de diálogo e segura o script até a pessoa tocar. */
public class UwuDialogAction extends Action {

	/** Caixa que está na tela agora; só existe uma por vez */
	private static View caixaAtual;

	private Scope scope;
	private Formula texto;
	private Formula velocidade;
	private String estilo;
	private String fonte;
	/** X, Y, largura, altura, tamanho e cor */
	private Formula[] medidas;

	/** Fecha o diálogo que está na tela */
	private static Runnable fecharAtual;

	private boolean iniciado;
	private volatile boolean terminado;
	private View caixa;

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
		if (!iniciado) {
			final StageActivity activity = StageActivity.activeStageActivity == null
					? null : StageActivity.activeStageActivity.get();
			if (activity == null) {
				return true;
			}
			// espera outro diálogo desta mesma tela fechar
			if (caixaAtual != null && caixaAtual.getContext() == activity) {
				return false;
			}
			iniciado = true;
			final String mensagem = lerTexto();
			final long intervalo = lerIntervalo();
			UwuAnimacao animacao = "por letra".equals(estilo) || "por palavra".equals(estilo)
					? null : UwuAnimacao.carregar(estilo);
			final UwuTextoView nova = new UwuTextoView(activity, mensagem,
					"por palavra".equals(estilo), intervalo, animacao, carregarFonte(),
					lerCor());
			final float[] caixaNoJogo = {numero(0, 0), numero(1, -200), numero(2, 400),
					numero(3, 200), numero(4, 100)};
			caixa = nova;
			caixaAtual = nova;
			activity.runOnUiThread(new Runnable() {
				@Override
				public void run() {
					mostrar(activity, nova, caixaNoJogo);
				}
			});
		}
		return terminado;
	}

	private String lerTexto() {
		try {
			return texto.interpretString(scope);
		} catch (Exception e) {
			return "";
		}
	}

	private long lerIntervalo() {
		float porSegundo = 15;
		try {
			porSegundo = velocidade.interpretFloat(scope);
		} catch (Exception ignored) {
			// fica a velocidade padrão
		}
		return porSegundo > 0 ? (long) (1000 / porSegundo) : 0;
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
		activity.addContentView(view, params);
		((ViewGroup) view.getParent()).setClipChildren(false);

		// sem clique: os toques passam para o jogo, e quem fecha é o bloco Pular diálogo
		fecharAtual = () -> {
			remover(view);
			terminado = true;
		};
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

	@Override
	public void restart() {
		iniciado = false;
		terminado = false;
		final View antiga = caixa;
		caixa = null;
		if (antiga != null) {
			if (caixaAtual == antiga) {
				caixaAtual = null;
			}
			antiga.post(new Runnable() {
				@Override
				public void run() {
					remover(antiga);
				}
			});
		}
	}
}
