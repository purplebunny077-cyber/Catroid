package org.catrobat.catroid.content.bricks;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import org.catrobat.catroid.R;
import org.catrobat.catroid.content.Sprite;
import org.catrobat.catroid.content.actions.ScriptSequenceAction;

public class UwuLuaBrick extends BrickBaseType {

	private static final long serialVersionUID = 1L;

	private String codigo = "mudar(5, 0)";

	@Override
	public int getViewResource() {
		return R.layout.brick_uwu_lua;
	}

	@Override
	public View getView(Context context) {
		View v = super.getView(context);
		TextView campo = v.findViewById(R.id.brick_uwu_lua_codigo);
		campo.setText(codigo);
		campo.setOnClickListener(view -> editar(context, campo));
		return v;
	}

	@Override
	public View getPrototypeView(Context context) {
		View v = super.getPrototypeView(context);
		View campo = v.findViewById(R.id.brick_uwu_lua_codigo);
		campo.setOnClickListener(null);
		campo.setClickable(false);
		return v;
	}

	private void editar(Context context, final TextView campo) {
		final EditText editor = new EditText(context);
		editor.setText(codigo);
		editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
				| InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		editor.setTypeface(android.graphics.Typeface.MONOSPACE);
		editor.setGravity(Gravity.TOP);
		editor.setMinLines(8);
		AlertDialog janela = new AlertDialog.Builder(context)
				.setTitle("Código Lua")
				.setView(editor)
				.setPositiveButton("Salvar", (d, w) -> {
					codigo = editor.getText().toString();
					campo.setText(codigo);
				})
				.setNegativeButton("Cancelar", null)
				.create();
		// tocar fora não joga o código digitado no lixo
		janela.setCanceledOnTouchOutside(false);
		janela.show();
	}

	@Override
	public void addActionToSequence(Sprite sprite, ScriptSequenceAction sequence) {
		sequence.addAction(sprite.getActionFactory().createUwuLuaAction(sprite, sequence, codigo));
	}
}
