package org.catrobat.catroid.uwu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Texto do diálogo: aparece letra por letra ou palavra por palavra, com animação. */
public class UwuTextoView extends View {

	private final String texto;
	private final UwuAnimacao animacao;
	private final long intervalo;
	private final long duracao;
	private final float d;
	private final TextPaint tinta = new TextPaint(1);
	private final List<int[]> pedacos = new ArrayList<>();
	private StaticLayout layout;
	private long inicio;
	private boolean completo;

	/** animacao pode ser null: as letras só aparecem */
	public UwuTextoView(Context context, String texto, boolean porPalavra, long intervalo,
			UwuAnimacao animacao, Typeface fonte) {
		super(context);
		this.texto = texto;
		this.animacao = animacao;
		this.intervalo = intervalo;
		this.duracao = animacao == null ? 0 : Math.max(200, intervalo * 5);
		this.completo = intervalo == 0;
		d = getResources().getDisplayMetrics().density;
		tinta.setColor(0xFFF2E9F0);
		tinta.setTextSize(20 * getResources().getDisplayMetrics().scaledDensity);
		tinta.setTypeface(fonte);
		separar(animacao == null ? porPalavra : animacao.porPalavra);
	}

	private void separar(boolean porPalavra) {
		int i = 0;
		while (i < texto.length()) {
			if (Character.isWhitespace(texto.charAt(i))) {
				i++;
				continue;
			}
			int fim = i;
			if (porPalavra) {
				while (fim < texto.length() && !Character.isWhitespace(texto.charAt(fim))) {
					fim++;
				}
			} else {
				fim = texto.offsetByCodePoints(i, 1);
			}
			pedacos.add(new int[] {i, fim});
			i = fim;
		}
	}

	public boolean terminou() {
		return completo || SystemClock.uptimeMillis() - inicio
				>= Math.max(0, pedacos.size() - 1) * intervalo + duracao;
	}

	public void completar() {
		completo = true;
		invalidate();
	}

	@Override
	@SuppressWarnings("deprecation")
	protected void onMeasure(int larguraSpec, int alturaSpec) {
		int largura = MeasureSpec.getSize(larguraSpec);
		int util = Math.max(1, largura - getPaddingLeft() - getPaddingRight());
		layout = new StaticLayout(texto, tinta, util, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
		int altura = Math.max(layout.getHeight(), 3 * tinta.getFontMetricsInt(null));
		setMeasuredDimension(largura, altura + getPaddingTop() + getPaddingBottom());
	}

	@Override
	protected void onDraw(Canvas tela) {
		if (inicio == 0) {
			inicio = SystemClock.uptimeMillis();
		}
		long agora = SystemClock.uptimeMillis() - inicio;
		for (int i = 0; i < pedacos.size(); i++) {
			long comeco = i * intervalo;
			if (!completo && agora < comeco) {
				break;
			}
			float t = completo || duracao == 0 ? 1 : Math.min(1f, (agora - comeco) / (float) duracao);
			float x = 0;
			float y = 0;
			float a = 1;
			if (animacao != null) {
				UwuAnimacao.Quadro q = animacao.em(t);
				x = q.x * d;
				y = q.y * d;
				a = q.a;
			}
			tinta.setAlpha((int) (255 * Math.max(0, Math.min(1, a))));
			int de = pedacos.get(i)[0];
			int ate = pedacos.get(i)[1];
			while (de < ate) {
				int linha = layout.getLineForOffset(de);
				int corte = Math.max(de + 1, Math.min(ate, layout.getLineEnd(linha)));
				tela.drawText(texto, de, corte,
						getPaddingLeft() + layout.getPrimaryHorizontal(de) + x,
						getPaddingTop() + layout.getLineBaseline(linha) + y, tinta);
				de = corte;
			}
		}
		if (!terminou()) {
			postInvalidateOnAnimation();
		}
	}
}
