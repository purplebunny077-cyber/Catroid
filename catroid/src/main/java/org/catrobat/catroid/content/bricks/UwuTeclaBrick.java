package org.catrobat.catroid.content.bricks;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import org.catrobat.catroid.R;
import org.catrobat.catroid.content.UwuTeclaScript;
import org.catrobat.catroid.formulaeditor.Formula;
import org.catrobat.catroid.formulaeditor.FormulaElement;

import java.util.ArrayList;
import java.util.List;

public class UwuTeclaBrick extends WhenConditionBrick {

	private static final long serialVersionUID = 1L;

	public UwuTeclaBrick() {
		this(new UwuTeclaScript());
	}

	public UwuTeclaBrick(UwuTeclaScript script) {
		super(script);
	}

	/** Usado só pela lista de blocos: prepara a condição e o "repetir até" */
	public static UwuTeclaBrick novo(int tipo) {
		UwuTeclaScript script = new UwuTeclaScript(tipo);
		UwuTeclaBrick brick = (UwuTeclaBrick) script.getScriptBrick();
		if (tipo == UwuTeclaScript.REPETINDO) {
			script.getBrickList().add(new UwuRepetirSoltarBrick(solta(script.getTeclas())));
		}
		brick.atualizar();
		return brick;
	}

	/** usado só se a busca de blocos entregar um script de outro tipo */
	private transient UwuTeclaScript reserva;

	private UwuTeclaScript tecla() {
		if (getScript() instanceof UwuTeclaScript) {
			return (UwuTeclaScript) getScript();
		}
		if (reserva == null) {
			reserva = new UwuTeclaScript();
		}
		return reserva;
	}

	private static FormulaElement texto(String valor) {
		return new FormulaElement(FormulaElement.ElementType.STRING, valor, null);
	}

	private static FormulaElement funcao(String nome, FormulaElement a, FormulaElement b) {
		return new FormulaElement(FormulaElement.ElementType.FUNCTION, nome, null, a, b);
	}

	/** não tecla_apertada(tecla) */
	private static Formula solta(String tecla) {
		return new Formula(new FormulaElement(FormulaElement.ElementType.OPERATOR, "LOGICAL_NOT",
				null, null, funcao("TECLA_APERTADA", texto(tecla), null)));
	}

	private void atualizar() {
		UwuTeclaScript script = tecla();
		FormulaElement condicao;
		if (script.getTipo() == UwuTeclaScript.SEQUENCIA) {
			condicao = funcao("TECLA_SEQUENCIA", texto(script.getTeclas()),
					texto(script.getSegundos()));
		} else if (script.getTipo() == UwuTeclaScript.JUNTAS) {
			condicao = funcao("TECLAS_JUNTAS", texto(script.getTeclas()), null);
		} else {
			condicao = funcao("TECLA_APERTADA", texto(script.getTeclas()), null);
		}
		script.getFormulaMap().put(BrickField.IF_CONDITION, new Formula(condicao));
		if (script.getTipo() == UwuTeclaScript.REPETINDO && !script.getBrickList().isEmpty()
				&& script.getBrickList().get(0) instanceof RepeatUntilBrick) {
			((RepeatUntilBrick) script.getBrickList().get(0)).setFormulaWithBrickField(
					BrickField.REPEAT_UNTIL_CONDITION, solta(script.getTeclas()));
		}
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_tecla;
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		final UwuTeclaScript script = tecla();
		int tipo = script.getTipo();
		boolean lista = tipo == UwuTeclaScript.SEQUENCIA || tipo == UwuTeclaScript.JUNTAS;

		TextView titulo = v.findViewById(R.id.brick_uwu_tecla_titulo);
		titulo.setText(tipo == UwuTeclaScript.SEQUENCIA ? "Quando a sequência"
				: tipo == UwuTeclaScript.JUNTAS ? "Quando as teclas" : "Quando a tecla");
		TextView fim = v.findViewById(R.id.brick_uwu_tecla_fim);
		fim.setText(tipo == UwuTeclaScript.SEQUENCIA ? "segundos entre teclas"
				: tipo == UwuTeclaScript.JUNTAS ? "forem apertadas juntas" : "for apertada");

		Spinner spinner = v.findViewById(R.id.brick_uwu_tecla_spinner);
		TextView campo = v.findViewById(R.id.brick_uwu_tecla_lista);
		TextView tempo = v.findViewById(R.id.brick_uwu_tecla_tempo);
		spinner.setVisibility(lista ? View.GONE : View.VISIBLE);
		campo.setVisibility(lista ? View.VISIBLE : View.GONE);
		tempo.setVisibility(tipo == UwuTeclaScript.SEQUENCIA ? View.VISIBLE : View.GONE);

		if (lista) {
			campo.setText(script.getTeclas());
			campo.setOnClickListener(view -> perguntar(context, (TextView) view, false));
			tempo.setText("em " + script.getSegundos());
			tempo.setOnClickListener(view -> perguntar(context, (TextView) view, true));
		} else {
			final List<String> nomes = new ArrayList<>();
			for (char c = 'a'; c <= 'z'; c++) {
				nomes.add(String.valueOf(c));
			}
			for (char c = '0'; c <= '9'; c++) {
				nomes.add(String.valueOf(c));
			}
			for (String s : new String[] {"cima", "baixo", "esquerda", "direita", "espaço",
					"enter", "shift", "ctrl", "esc", "virgula"}) {
				nomes.add(s);
			}
			ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
					android.R.layout.simple_spinner_item, nomes);
			adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
			spinner.setAdapter(adapter);
			spinner.setSelection(Math.max(0, nomes.indexOf(script.getTeclas())));
			spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
				@Override
				public void onItemSelected(AdapterView<?> parent, View item, int posicao, long id) {
					if (!nomes.get(posicao).equals(script.getTeclas())) {
						script.setTeclas(nomes.get(posicao));
						atualizar();
					}
				}

				@Override
				public void onNothingSelected(AdapterView<?> parent) {
				}
			});
		}
		return v;
	}

	@Override
	public View getPrototypeView(Context context) {
		View v = super.getPrototypeView(context);
		// na lista de blocos, tocar precisa só escolher o bloco
		for (int id : new int[] {R.id.brick_uwu_tecla_lista, R.id.brick_uwu_tecla_tempo}) {
			View campo = v.findViewById(id);
			campo.setOnClickListener(null);
			campo.setClickable(false);
		}
		return v;
	}

	private void perguntar(Context context, final TextView alvo, final boolean tempo) {
		final EditText entrada = new EditText(context);
		entrada.setText(tempo ? tecla().getSegundos() : tecla().getTeclas());
		new AlertDialog.Builder(context)
				.setTitle(tempo ? "Segundos entre uma tecla e outra" : "Teclas separadas por vírgula")
				.setView(entrada)
				.setPositiveButton("OK", (d, w) -> {
					String valor = entrada.getText().toString().trim();
					if (tempo) {
						valor = valor.replace(',', '.');
						if (!valor.matches("[0-9]+(\\.[0-9]+)?")) {
							return;
						}
						tecla().setSegundos(valor);
						alvo.setText("em " + valor);
					} else {
						tecla().setTeclas(valor);
						alvo.setText(valor);
					}
					atualizar();
				})
				.setNegativeButton("Cancelar", null)
				.show();
	}
}
