package moe.shizuku.manager.recorder

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Intent
import moe.shizuku.manager.utils.Logger.LOGGER

class RecorderAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // Cette méthode détecte les changements sur l'écran (ex: l'app Téléphone s'ouvre)
        // Note: Sur certains appareils, on peut détecter l'état de l'appel ici
    }

    override fun onInterrupt() {
        LOGGER.w("Accessibility Service Interrupted")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        LOGGER.i("Accessibility Service Connected")
    }
}
