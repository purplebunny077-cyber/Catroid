package org.catrobat.catroid.content.actions

import android.preference.PreferenceManager
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction
import org.catrobat.catroid.CatroidApplication
import org.catrobat.catroid.content.Look
import org.catrobat.catroid.content.Sprite
import org.catrobat.catroid.stage.StageActivity

class CloneAction : TemporalAction() {
    private var sprite: Sprite? = null

    override fun update(percent: Float) {
        sprite ?: return
        if (limiteAtingido()) return
        StageActivity.stageListener.cloneSpriteAndAddToStage(sprite)
    }

    private fun limiteAtingido(): Boolean {
        val limite = PreferenceManager
            .getDefaultSharedPreferences(CatroidApplication.getAppContext())
            .getString("setting_uwu_clones", "0")?.toIntOrNull() ?: 0
        if (limite <= 0) return false
        val atores = sprite?.look?.stage?.actors ?: return false
        var clones = 0
        for (i in 0 until atores.size) {
            val ator = atores.get(i)
            if (ator is Look && ator.ehDeClone()) clones++
        }
        return clones >= limite
    }

    fun setSprite(sprite: Sprite?) {
        this.sprite = sprite
    }
}
