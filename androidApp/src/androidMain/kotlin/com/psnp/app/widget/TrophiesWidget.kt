package com.psnp.app.widget

import ProfileSnapshot
import android.content.Context
import android.widget.RemoteViews
import com.psnp.app.R

/** How many trophies of each type the player has. */
class TrophiesWidget : ProfileWidget(R.layout.widget_trophies) {

    override fun RemoteViews.showContent(context: Context, snapshot: ProfileSnapshot?, heightDp: Int) {
        val counts = mapOf(
            R.id.trophies_total to "Total",
            R.id.trophies_platinum to "Plat",
            R.id.trophies_gold to "Gold",
            R.id.trophies_silver to "Silver",
            R.id.trophies_bronze to "Bronze"
        )
        for ((view, name) in counts) setTextViewText(view, snapshot?.trophies?.get(name) ?: "–")
    }
}
