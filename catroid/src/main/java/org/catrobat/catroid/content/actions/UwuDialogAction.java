package org.catrobat.catroid.content.actions;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

	private boolean iniciado;
	private volatile boolean terminado;
	private View caixa;

	public void configurar(Scope scope, Formula texto, Formula velocidade, String estilo,
			String fonte) {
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
					"por palavra".equals(estilo), intervalo, animacao, carregarFonte());
			caixa = nova;
			caixaAtual = nova;
			activity.runOnUiThread(new Runnable() {
				@Override
				public void run() {
					mostrar(activity, nova);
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

	private void mostrar(StageActivity activity, final UwuTextoView view) {
		float d = activity.getResources().getDisplayMetrics().density;
		GradientDrawable fundo = new GradientDrawable();
		fundo.setColor(Color.parseColor("#EE121018"));
		fundo.setCornerRadius(16 * d);
		fundo.setStroke((int) (3 * d), Color.parseColor("#E0559E"));
		view.setBackground(fundo);
		int margem = (int) (16 * d);
		view.setPadding(margem, margem, margem, margem);

		FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
				Gravity.BOTTOM);
		params.setMargins(margem, margem, margem, margem);
		activity.addContentView(view, params);
		// deixa as letras animadas saírem um pouco da caixa
		((ViewGroup) view.getParent()).setClipChildren(false);

		view.setOnClickListener(v -> {
			if (view.terminou()) {
				remover(view);
				terminado = true;
			} else {
				view.completar();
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
