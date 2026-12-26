package org.catrobat.catroid.uwu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.preference.Preference;
import android.util.AttributeSet;

/** Item "Plugins" das configurações: mostra os que vêm no app. */
public class UwuPluginsPreference extends Preference {

	public UwuPluginsPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
	}

	@Override
	protected void onClick() {
		StringBuilder texto = new StringBuilder();
		for (UwuPlugins.Plugin p : UwuPlugins.todos(getContext())) {
			if (p.doApp) {
				texto.append("• ").append(p.nome).append('\n');
			}
		}
		texto.append("\nLigue em: opções do projeto → Plugins do projeto.");
		texto.append("\nNovos plugins chegam nas atualizações do uwucode.");
		new AlertDialog.Builder(getContext())
				.setTitle("Plugins")
				.setMessage(texto.toString())
				.setPositiveButton("OK", null)
				.show();
	}

	/** Não há mais importação; fica vazio porque o SettingsFragment ainda chama */
	public static void receber(Activity activity, int pedido, int resultado, Intent dados) {
	}
}
