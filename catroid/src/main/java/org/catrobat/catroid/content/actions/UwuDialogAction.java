package org.catrobat.catroid.content.actions;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.badlogic.gdx.scenes.scene2d.Action;

import org.catrobat.catroid.content.Scope;
import org.catrobat.catroid.formulaeditor.Formula;
import org.catrobat.catroid.stage.StageActivity;

/** Mostra uma caixa de diálogo e segura o script até a pessoa tocar. */
public class UwuDialogAction extends Action {

	/** Caixa que está na tela agora; só existe uma por vez */
	private static TextView caixaAtual;

	private Scope scope;
	private Formula texto;
	private Formula velocidade;
	private boolean porPalavra;

	private boolean iniciado;
	private volatile boolean terminado;
	private TextView caixa;

	public void configurar(Scope scope, Formula texto, Formula velocidade, boolean porPalavra) {
		this.scope = scope;
		this.texto = texto;
		this.velocidade = velocidade;
		this.porPalavra = porPalavra;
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
			final TextView nova = new TextView(activity);
			caixa = nova;
			caixaAtual = nova;
			activity.runOnUiThread(new Runnable() {
				@Override
				public void run() {
					mostrar(activity, nova, mensagem, intervalo);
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

	private void mostrar(StageActivity activity, final TextView view, final String mensagem,
			final long intervalo) {
		float d = activity.getResources().getDisplayMetrics().density;
		GradientDrawable fundo = new GradientDrawable();
		fundo.setColor(Color.parseColor("#EE121018"));
		fundo.setCornerRadius(16 * d);
		fundo.setStroke((int) (3 * d), Color.parseColor("#E0559E"));
		view.setBackground(fundo);
		view.setTextColor(Color.parseColor("#F2E9F0"));
		view.setTextSize(20);
		view.setMinLines(3);
		int margem = (int) (16 * d);
		view.setPadding(margem, margem, margem, margem);

		FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
				Gravity.BOTTOM);
		params.setMargins(margem, margem, margem, margem);
		activity.addContentView(view, params);

		final Handler handler = new Handler(Looper.getMainLooper());
		final int[] fim = {0};
		final Runnable escrever = new Runnable() {
			@Override
			public void run() {
				fim[0] = proximo(mensagem, fim[0]);
				view.setText(mensagem.substring(0, fim[0]));
				if (fim[0] < mensagem.length()) {
					handler.postDelayed(this, intervalo);
				}
			}
		};
		if (intervalo == 0) {
			fim[0] = mensagem.length();
			view.setText(mensagem);
		} else {
			handler.post(escrever);
		}

		view.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (fim[0] < mensagem.length()) {
					// primeiro toque: mostra o texto todo
					handler.removeCallbacks(escrever);
					fim[0] = mensagem.length();
					view.setText(mensagem);
				} else {
					remover(view);
					terminado = true;
				}
			}
		});
	}

	private int proximo(String mensagem, int atual) {
		if (atual >= mensagem.length()) {
			return mensagem.length();
		}
		if (!porPalavra) {
			return mensagem.offsetByCodePoints(atual, 1);
		}
		int i = atual;
		while (i < mensagem.length() && Character.isWhitespace(mensagem.charAt(i))) {
			i++;
		}
		while (i < mensagem.length() && !Character.isWhitespace(mensagem.charAt(i))) {
			i++;
		}
		return i;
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
		final TextView antiga = caixa;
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
