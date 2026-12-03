package io.github.satoxyan.hyperpull.mediacard

import android.os.Handler
import android.os.Looper
import io.github.satoxyan.hyperpull.mediacard.notification.NotificationMediaAmbientFlowHooker
import io.github.satoxyan.hyperpull.mediacard.notification.NotificationMediaCoverStyleHooker

object MediaCardRefreshPolicy {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun onPreferenceChanged(key: String?) {
        val targets = MediaCardRefreshTargets.forKey(key)
        if (targets.isEmpty()) return
        mainHandler.post {
            if (MediaCardRefreshTargets.Target.CARD_THEME in targets) {
                NotificationMediaAmbientFlowHooker.refreshCardTheme()
            }
            if (MediaCardRefreshTargets.Target.BACKGROUND in targets) {
                NotificationMediaAmbientFlowHooker.refreshBackgroundStyle()
            }
            if (MediaCardRefreshTargets.Target.AMBIENT_FLOW in targets) {
                NotificationMediaAmbientFlowHooker.refreshAmbientFlow()
            }
            if (MediaCardRefreshTargets.Target.COVER in targets) {
                NotificationMediaCoverStyleHooker.refresh()
            }
        }
    }
}
