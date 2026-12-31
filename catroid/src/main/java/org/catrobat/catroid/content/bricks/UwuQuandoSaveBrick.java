package org.catrobat.catroid.content.bricks;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import org.catrobat.catroid.R;
import org.catrobat.catroid.content.UwuSaveScript;
import org.catrobat.catroid.formulaeditor.Formula;
import org.catrobat.catroid.formulaeditor.FormulaElement;

public class UwuQuandoSaveBrick extends WhenConditionBrick {

	private static final long serialVersionUID = 1L;

	/** usado só se a busca de blocos entregar um script de outro tipo */
	private transient UwuSaveScript reserva;

	public UwuQuandoSaveBrick() {
		this(new UwuSaveScript());
	}

	public UwuQuandoSaveBrick(UwuSaveScript script) {
		super(script);
	}

	public static UwuQuandoSaveBrick novo(int tipo) {
		UwuQuandoSaveBrick brick = (UwuQuandoSaveBrick) new UwuSaveScript(tipo).getScriptBrick();
		brick.atualizar();
		return brick;
	}

	private UwuSaveScript save() {
		if (getScript() instanceof UwuSaveScript) {
			return (UwuSaveScript) getScript();
		}
		if (reserva == null) {
			reserva = new UwuSaveScript();
		}
		return reserva;
	}

	private void atualizar() {
		UwuSaveScript script = save();
		FormulaElement tipo = new FormulaElement(FormulaElement.ElementType.STRING,
				script.getTipo() < 2 ? "salvou" : "carregou", null);
		FormulaElement nome = new FormulaElement(FormulaElement.ElementType.STRING,
				script.getNome(), null);
		script.getFormulaMap().put(BrickField.IF_CONDITION, new Formula(new FormulaElement(
				FormulaElement.ElementType.FUNCTION, "UWU_SAVE_EVENTO", null, tipo, nome)));
	}

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_quando_save;
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		UwuSaveScript script = save();
		boolean comNome = script.getTipo() == 1 || script.getTipo() == 3;
		((TextView) v.findViewById(R.id.brick_uwu_quando_titulo)).setText(
				(script.getTipo() < 2 ? "Quando salvar" : "Quando carregar")
						+ (comNome ? " o save" : ""));
		TextView campo = v.findViewById(R.id.brick_uwu_quando_nome);
		campo.setVisibility(comNome ? View.VISIBLE : View.GONE);
		campo.setText(script.getNome());
		campo.setOnClickListener(view -> {
			final EditText entrada = new EditText(context);
			entrada.setText(save().getNome());
			new AlertDialog.Builder(context)
					.setTitle("Nome do save")
					.setView(entrada)
					.setPositiveButton("OK", (d, w) -> {
						save().setNome(entrada.getText().toString().trim());
						campo.setText(save().getNome());
						atualizar();
					})
					.setNegativeButton("Cancelar", null)
					.show();
		});
		return v;
	}

	@Override
	public View getPrototypeView(Context context) {
		View v = super.getPrototypeView(context);
		View campo = v.findViewById(R.id.brick_uwu_quando_nome);
		campo.setOnClickListener(null);
		campo.setClickable(false);
		return v;
	}
}
