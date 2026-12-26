package org.catrobat.catroid.uwu;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Texto do diálogo: aparece letra por letra ou palavra por palavra, com animação. */
public class UwuTextoView extends View {

	private static final String LETRAS =
			"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789@#$%&*";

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
	public UwuTextoView(Context context, String texto, boolean porPalavra, long total,
			UwuAnimacao animacao, Typeface fonte, int cor) {
		super(context);
		this.texto = texto;
		this.animacao = animacao;
		d = getResources().getDisplayMetrics().density;
		tinta.setColor(cor);
		tinta.setTypeface(fonte);
		separar(animacao == null ? porPalavra : animacao.porPalavra);
		// "total" é o tempo, em milissegundos, para o texto inteiro aparecer
		this.duracao = animacao == null ? 0 : Math.min((long) (animacao.duracao() * 1000), total);
		this.intervalo = pedacos.size() > 1 ? (total - duracao) / (pedacos.size() - 1) : 0;
		this.completo = total <= 0;
	}

	/** Espaço extra entre as letras, em frações do tamanho da letra */
	public void definirEspaco(float espaco) {
		tinta.setLetterSpacing(espaco);
		requestLayout();
	}

	public void definirTamanho(float pixels) {
		tinta.setTextSize(Math.max(1, pixels));
		requestLayout();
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

	/** Todo o texto já apareceu (uma animação em loop continua depois disso) */
	public boolean terminou() {
		return completo || SystemClock.uptimeMillis() - inicio >= fimDaEntrada();
	}

	private long fimDaEntrada() {
		long ultimo = Math.max(0, pedacos.size() - 1) * intervalo;
		return ultimo + (animacao != null && animacao.loop ? 0 : duracao);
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
		// a altura é a da caixa escolhida no bloco
		setMeasuredDimension(largura, MeasureSpec.getSize(alturaSpec));
	}

	@Override
	protected void onDraw(Canvas tela) {
		if (inicio == 0) {
			inicio = SystemClock.uptimeMillis();
		}
		long agora = SystemClock.uptimeMillis() - inicio;
		boolean loop = animacao != null && animacao.loop;
		for (int i = 0; i < pedacos.size(); i++) {
			long comeco = i * intervalo;
			if (!completo && agora < comeco) {
				break;
			}
			long passou = Math.max(0, agora - comeco);
			boolean pronto = !loop && (completo || passou >= duracao);
			int de = pedacos.get(i)[0];
			int ate = pedacos.get(i)[1];
			while (de < ate) {
				int linha = layout.getLineForOffset(de);
				int corte = Math.max(de + 1, Math.min(ate, layout.getLineEnd(linha)));
				desenhar(tela, i, texto.substring(de, corte),
						getPaddingLeft() + layout.getPrimaryHorizontal(de),
						getPaddingTop() + layout.getLineBaseline(linha), passou, pronto);
				de = corte;
			}
		}
		if (loop || !terminou()) {
			postInvalidateOnAnimation();
		}
	}

	private void desenhar(Canvas tela, int indice, String trecho, float x, float base, long passou,
			boolean pronto) {
		tinta.setAlpha(255);
		if (animacao == null) {
			tela.drawText(trecho, x, base, tinta);
			return;
		}
		if (animacao.tipo == UwuAnimacao.PIXELS) {
			if (pronto) {
				tela.drawText(trecho, x, base, tinta);
			} else {
				pixels(tela, indice, trecho, x, base, passou / (float) duracao);
			}
			return;
		}
		if (animacao.tipo == UwuAnimacao.HACKER) {
			tela.drawText(pronto ? trecho : embaralhar(indice, trecho, passou), x, base, tinta);
			return;
		}
		float dx = 0;
		float dy = 0;
		float giro = 0;
		float tamanho = 1;
		float visivel = 1;
		if (animacao.tipo == UwuAnimacao.TREMIDA) {
			Random sorte = new Random(passou / 40 * 31 + indice * 7919L);
			dx = (sorte.nextFloat() - 0.5f) * 5 * d;
			dy = (sorte.nextFloat() - 0.5f) * 5 * d;
			giro = (sorte.nextFloat() - 0.5f) * 14;
		} else {
			UwuAnimacao.Quadro q = animacao.em(pronto ? animacao.duracao() : passou / 1000f);
			dx = q.x * d;
			dy = q.y * d;
			giro = q.r;
			tamanho = q.s;
			visivel = q.a;
		}
		tinta.setAlpha((int) (255 * Math.max(0, Math.min(1, visivel))));
		float meioX = x + dx + tinta.measureText(trecho) / 2;
		float meioY = base + dy - tinta.getTextSize() * 0.35f;
		tela.save();
		tela.rotate(giro, meioX, meioY);
		tela.scale(tamanho, tamanho, meioX, meioY);
		tela.drawText(trecho, x + dx, base + dy, tinta);
		tela.restore();
	}

	/** Cada caractere sorteia o seu, trocando a cada 60 ms */
	private String embaralhar(int indice, String trecho, long passou) {
		Random sorte = new Random(passou / 60 * 131 + indice * 7919L);
		StringBuilder saida = new StringBuilder();
		for (int i = 0; i < trecho.length(); i++) {
			saida.append(LETRAS.charAt(sorte.nextInt(LETRAS.length())));
		}
		return saida.toString();
	}

	/** Começa grande, fraco e em quadradinhos soltos, e se monta até ficar normal */
	private void pixels(Canvas tela, int indice, String trecho, float x, float base, float p) {
		int bloco = Math.max(2, (int) (tinta.getTextSize() / 12));
		float largura = tinta.measureText(trecho);
		int colunas = Math.max(1, (int) Math.ceil(largura / bloco));
		float topo = tinta.ascent();
		int linhas = Math.max(1, (int) Math.ceil((tinta.descent() - topo) / bloco));
		Bitmap mapa = Bitmap.createBitmap(colunas, linhas, Bitmap.Config.ARGB_8888);
		Canvas pequeno = new Canvas(mapa);
		pequeno.scale(1f / bloco, 1f / bloco);
		pequeno.drawText(trecho, 0, -topo, tinta);

		float falta = 1 - p;
		float tamanho = 1 + 1.5f * falta;
		float meioX = x + largura / 2;
		float meioY = base + topo / 2;
		Paint quadrado = new Paint();
		quadrado.setColor(tinta.getColor());
		Random sorte = new Random(indice * 7919L);
		tela.save();
		tela.scale(tamanho, tamanho, meioX, meioY);
		for (int c = 0; c < colunas; c++) {
			for (int l = 0; l < linhas; l++) {
				int forca = Color.alpha(mapa.getPixel(c, l));
				if (forca < 40) {
					continue;
				}
				float fase = sorte.nextFloat() * 6.28f;
				float raio = sorte.nextFloat() * 14 * d * falta;
				float px = x + c * bloco + (float) Math.cos(fase + p * 10) * raio;
				float py = base + topo + l * bloco + (float) Math.sin(fase + p * 10) * raio;
				quadrado.setAlpha((int) (forca * (0.2f + 0.8f * p)));
				tela.drawRect(px, py, px + bloco, py + bloco, quadrado);
			}
		}
		tela.restore();
		mapa.recycle();
	}
}
