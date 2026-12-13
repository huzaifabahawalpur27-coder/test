package com.edgex.hyperoscontrol

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationAccessService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
    }

    override fun onListenerDisconnected() {
        isConnected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Notification content is intentionally not collected or stored.
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set
    }
}
