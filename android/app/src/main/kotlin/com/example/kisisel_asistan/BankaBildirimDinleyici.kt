package com.example.kisisel_asistan

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

// Telefona gelen bildirimlerden (ör. Gmail'deki banka e-postası) ekstre bilgisini kuyruğa alır.
// Yalnızca banka adı ve ekstre sözcüğü birlikte geçen bildirimler alınır; geri kalanına dokunulmaz.
class BankaBildirimDinleyici : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        try {
            val e = sbn.notification?.extras ?: return
            val baslik = e.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
            val parcalar = mutableListOf<String>()
            e.getCharSequence(Notification.EXTRA_BIG_TEXT)?.let { parcalar.add(it.toString()) }
            if (parcalar.isEmpty()) e.getCharSequence(Notification.EXTRA_TEXT)?.let { parcalar.add(it.toString()) }
            e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { parcalar.add(it.toString()) }
            e.getCharSequence(Notification.EXTRA_SUB_TEXT)?.let { parcalar.add(it.toString()) }
            val metin = parcalar.joinToString("\n").trim()
            if (metin.isEmpty()) return
            BankaKuyrugu.ekle(applicationContext, metin, baslik, "bildirim:${sbn.packageName}")
        } catch (_: Exception) {
        }
    }
}
