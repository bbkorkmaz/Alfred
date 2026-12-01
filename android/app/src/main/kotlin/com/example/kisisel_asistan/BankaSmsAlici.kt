package com.example.kisisel_asistan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

// Gelen SMS'lerden banka ekstre / son ödeme mesajlarını kuyruğa alır
class BankaSmsAlici : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        try {
            val parcalar = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
            // Uzun SMS birden fazla parça halinde gelir: gönderene göre birleştir
            val gruplar = LinkedHashMap<String, StringBuilder>()
            for (m in parcalar) {
                if (m == null) continue
                val kimden = m.displayOriginatingAddress ?: m.originatingAddress ?: ""
                gruplar.getOrPut(kimden) { StringBuilder() }.append(m.displayMessageBody ?: m.messageBody ?: "")
            }
            for ((kimden, govde) in gruplar) {
                BankaKuyrugu.ekle(context.applicationContext, govde.toString(), kimden, "sms")
            }
        } catch (_: Exception) {
        }
    }
}
