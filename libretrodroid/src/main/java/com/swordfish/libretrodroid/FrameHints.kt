package com.swordfish.libretrodroid

import android.content.Context
import android.os.Build
import android.os.PerformanceHintManager
import android.os.Process
import androidx.annotation.RequiresApi

/**
 * Kasetto: Android's performance hints (ADPF) for the emulation thread. Each frame reports how
 * long its work took against the frame's budget, so the system raises the CPU's clock as soon as
 * a game gets heavier, instead of noticing only after frames have started to run late, and lets
 * it fall again in quiet scenes. Made on, and only used from, the emulation (GL) thread.
 */
@RequiresApi(Build.VERSION_CODES.S)
internal class FrameHints private constructor(private val session: PerformanceHintManager.Session) {

    fun report(workNanos: Long) {
        if (workNanos <= 0) return
        runCatching { session.reportActualWorkDuration(workNanos) }
    }

    fun close() {
        runCatching { session.close() }
    }

    companion object {
        /** A session for the calling thread, or null where the device doesn't offer hints. */
        fun create(context: Context, refreshRate: Float): FrameHints? {
            val manager = context.getSystemService(PerformanceHintManager::class.java) ?: return null
            val fps = refreshRate.takeIf { it in 24f..240f } ?: 60f
            val targetNanos = (1_000_000_000L / fps).toLong()
            val session =
                runCatching { manager.createHintSession(intArrayOf(Process.myTid()), targetNanos) }
                    .getOrNull() ?: return null
            return FrameHints(session)
        }
    }
}
