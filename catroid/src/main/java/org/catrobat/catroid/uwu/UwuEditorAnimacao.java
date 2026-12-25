package org.catrobat.catroid.uwu;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** Pocket Animate: editor de quadros-chave para o texto do diálogo. */
public class UwuEditorAnimacao {

	public interface AoSalvar {
		void salvou(String nome);
	}

	private final Context context;
	private final UwuAnimacao animacao = new UwuAnimacao();
	private int atual;
	private Palco palco;
	private TextView rotuloQuadro;
	private SeekBar barraOpacidade;

	private UwuEditorAnimacao(Context context) {
		this.context = context;
		animacao.quadros.add(new UwuAnimacao.Quadro());
		animacao.quadros.add(new UwuAnimacao.Quadro());
		animacao.quadros.get(0).x = -100;
		animacao.quadros.get(0).a = 0;
	}

	public static void abrir(Context context, AoSalvar aoSalvar) {
		new UwuEditorAnimacao(context).mostrar(aoSalvar);
	}

	private void mostrar(final AoSalvar aoSalvar) {
		final Dialog janela = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		LinearLayout raiz = new LinearLayout(context);
		raiz.setOrientation(LinearLayout.VERTICAL);
		raiz.setBackgroundColor(Color.parseColor("#121018"));
		raiz.setFitsSystemWindows(true);

		final EditText nome = new EditText(context);
		nome.setHint("Nome da animação");
		nome.setSingleLine(true);
		nome.setTextColor(Color.WHITE);
		nome.setHintTextColor(Color.GRAY);
		raiz.addView(nome);

		palco = new Palco(context);
		raiz.addView(palco, new LinearLayout.LayoutParams(-1, 0, 1));

		LinearLayout quadros = linha(raiz);
		botao(quadros, "◀", v -> ir(atual - 1));
		rotuloQuadro = new TextView(context);
		rotuloQuadro.setTextColor(Color.WHITE);
		rotuloQuadro.setGravity(17);
		quadros.addView(rotuloQuadro, new LinearLayout.LayoutParams(0, -1, 1));
		botao(quadros, "▶", v -> ir(atual + 1));
		botao(quadros, "+", v -> {
			animacao.quadros.add(atual + 1,
					new UwuAnimacao.Quadro(animacao.quadros.get(atual)));
			ir(atual + 1);
		});
		botao(quadros, "−", v -> {
			if (animacao.quadros.size() > 1) {
				animacao.quadros.remove(atual);
				ir(atual - 1);
			}
		});

		rotulo(raiz, "Visibilidade deste quadro");
		barraOpacidade = barra(raiz, 100, 100, valor -> {
			animacao.quadros.get(atual).a = valor / 100f;
			palco.parar();
		});

		LinearLayout opcoes = linha(raiz);
		marcar(opcoes, "Suave", true, marcado -> animacao.suave = marcado);
		marcar(opcoes, "Por palavra", false, marcado -> {
			animacao.porPalavra = marcado;
			palco.invalidate();
		});

		final TextView tempo = rotulo(raiz, "Tempo da prévia: 1.0 s");
		barra(raiz, 50, 9, valor -> {
			animacao.duracaoPrevia = (valor + 1) / 10f;
			tempo.setText("Tempo da prévia: " + animacao.duracaoPrevia + " s");
		});

		LinearLayout acoes = linha(raiz);
		botao(acoes, "Cancelar", v -> janela.dismiss());
		botao(acoes, "▶ Prévia", v -> palco.tocar());
		botao(acoes, "Salvar", v -> {
			String n = nome.getText().toString().trim().replace('/', '_').replace('\\', '_');
			if (n.isEmpty() || n.startsWith("por ") || n.startsWith("+")) {
				aviso("Escolha outro nome");
				return;
			}
			if (UwuAnimacao.listar().contains(n)) {
				aviso("Já existe uma animação com esse nome");
				return;
			}
			animacao.nome = n;
			if (animacao.salvar()) {
				janela.dismiss();
				aoSalvar.salvou(n);
			} else {
				aviso("Não consegui salvar");
			}
		});

		janela.setContentView(raiz);
		janela.show();
		ir(0);
	}

	private void ir(int quadro) {
		atual = Math.max(0, Math.min(quadro, animacao.quadros.size() - 1));
		rotuloQuadro.setText("Quadro " + (atual + 1) + "/" + animacao.quadros.size());
		barraOpacidade.setProgress((int) (animacao.quadros.get(atual).a * 100));
		palco.parar();
	}

	private void aviso(String texto) {
		Toast.makeText(context, texto, Toast.LENGTH_SHORT).show();
	}

	private interface Valor {
		void mudou(int valor);
	}

	private interface Marcado {
		void mudou(boolean marcado);
	}

	private LinearLayout linha(LinearLayout raiz) {
		LinearLayout linha = new LinearLayout(context);
		raiz.addView(linha, new LinearLayout.LayoutParams(-1, -2));
		return linha;
	}

	private TextView rotulo(LinearLayout raiz, String texto) {
		TextView view = new TextView(context);
		view.setText(texto);
		view.setTextColor(Color.LTGRAY);
		view.setPadding(24, 8, 24, 0);
		raiz.addView(view);
		return view;
	}

	private void botao(LinearLayout linha, String texto, View.OnClickListener acao) {
		Button botao = new Button(context);
		botao.setText(texto);
		botao.setOnClickListener(acao);
		linha.addView(botao, new LinearLayout.LayoutParams(0, -2, 1));
	}

	private void marcar(LinearLayout linha, String texto, boolean inicial, Marcado acao) {
		CheckBox caixa = new CheckBox(context);
		caixa.setText(texto);
		caixa.setTextColor(Color.WHITE);
		caixa.setChecked(inicial);
		caixa.setOnCheckedChangeListener((b, marcado) -> acao.mudou(marcado));
		linha.addView(caixa, new LinearLayout.LayoutParams(0, -2, 1));
	}

	private SeekBar barra(LinearLayout raiz, int maximo, int inicial, Valor acao) {
		SeekBar barra = new SeekBar(context);
		barra.setMax(maximo);
		barra.setProgress(inicial);
		barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar s, int valor, boolean daPessoa) {
				if (daPessoa) {
					acao.mudou(valor);
				}
			}

			@Override
			public void onStartTrackingTouch(SeekBar s) {
			}

			@Override
			public void onStopTrackingTouch(SeekBar s) {
			}
		});
		raiz.addView(barra, new LinearLayout.LayoutParams(-1, -2));
		return barra;
	}

	/** Um dedo move a letra; dois dedos movem a tela. A cruz é o lugar normal. */
	private class Palco extends View {
		private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
		/** pixels na tela para cada dp da animação */
		private final float zoom = getResources().getDisplayMetrics().density * 2;
		private float cameraX;
		private float cameraY;
		private float antesX;
		private float antesY;
		private int dedos;
		private long inicioPrevia;

		Palco(Context context) {
			super(context);
		}

		void tocar() {
			inicioPrevia = SystemClock.uptimeMillis();
			invalidate();
		}

		void parar() {
			inicioPrevia = 0;
			invalidate();
		}

		@Override
		public boolean onTouchEvent(MotionEvent e) {
			int n = Math.min(2, e.getPointerCount());
			float x = n == 2 ? (e.getX(0) + e.getX(1)) / 2 : e.getX(0);
			float y = n == 2 ? (e.getY(0) + e.getY(1)) / 2 : e.getY(0);
			if (e.getActionMasked() == MotionEvent.ACTION_MOVE && n == dedos) {
				if (n == 2) {
					cameraX += x - antesX;
					cameraY += y - antesY;
				} else {
					UwuAnimacao.Quadro q = animacao.quadros.get(atual);
					q.x += (x - antesX) / zoom;
					q.y += (y - antesY) / zoom;
				}
				parar();
			}
			if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
				dedos = 1;
				parar();
			} else if (n == 2) {
				dedos = 2;
			}
			antesX = x;
			antesY = y;
			return true;
		}

		@Override
		protected void onDraw(Canvas tela) {
			tela.save();
			tela.clipRect(0, 0, getWidth(), getHeight());
			float cx = getWidth() / 2f + cameraX;
			float cy = getHeight() / 2f + cameraY;
			tinta.setColor(Color.parseColor("#5A4466"));
			tinta.setStrokeWidth(3);
			tela.drawLine(cx - 40, cy, cx + 40, cy, tinta);
			tela.drawLine(cx, cy - 40, cx, cy + 40, tinta);

			String amostra = animacao.porPalavra ? "texto" : "0";
			tinta.setTextSize(20 * zoom);
			tinta.setTextAlign(Paint.Align.CENTER);
			float base = -(tinta.ascent() + tinta.descent()) / 2;

			if (inicioPrevia != 0) {
				float t = (SystemClock.uptimeMillis() - inicioPrevia)
						/ (animacao.duracaoPrevia * 1000);
				desenhar(tela, amostra, animacao.em(Math.min(1, t)), cx, cy + base, 1);
				if (t < 1) {
					postInvalidateOnAnimation();
				}
			} else {
				for (int i = 0; i < animacao.quadros.size(); i++) {
					if (i != atual) {
						desenhar(tela, amostra, animacao.quadros.get(i), cx, cy + base, 0.2f);
					}
				}
				UwuAnimacao.Quadro q = animacao.quadros.get(atual);
				tinta.setColor(Color.parseColor("#E0559E"));
				tinta.setAlpha(80);
				tela.drawCircle(cx + q.x * zoom, cy + q.y * zoom, 18 * zoom, tinta);
				desenhar(tela, amostra, q, cx, cy + base, 1);
			}
			tela.restore();
		}

		private void desenhar(Canvas tela, String amostra, UwuAnimacao.Quadro q, float cx, float cy,
				float forca) {
			tinta.setColor(Color.WHITE);
			tinta.setAlpha((int) (255 * q.a * forca));
			tela.drawText(amostra, cx + q.x * zoom, cy + q.y * zoom, tinta);
		}
	}
}
