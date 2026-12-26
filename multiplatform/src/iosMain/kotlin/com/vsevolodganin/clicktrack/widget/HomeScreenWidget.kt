package com.vsevolodganin.clicktrack.widget

interface HomeScreenWidget {
    fun update(state: HomeScreenWidgetState)
}

data class HomeScreenWidgetState(
    val content: PlaybackWidgetContent,
    val strip: List<Int>,
    val cueIndex: Int,
    val url: String,
    val startsLiveActivity: Boolean,
)
