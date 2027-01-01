package io.github.mistyrinka.miria.proactive

import java.util.concurrent.atomic.AtomicBoolean

object MiriaForegroundTracker {
    private val inForeground = AtomicBoolean(false)
    private val onMainChat = AtomicBoolean(false)

    fun setForeground(active: Boolean) {
        inForeground.set(active)
    }

    fun setOnMainChat(active: Boolean) {
        onMainChat.set(active)
    }

    fun isViewingMainChat(): Boolean = inForeground.get() && onMainChat.get()
}
