package com.example.kisisel_asistan

import android.app.Activity
import android.content.Intent
import android.os.Bundle

// "Paylaş → Alfred": paylaşılan metni kuyruğa yazar ve Alfred'i açar (ayrı bir kopya açılmaz)
class PaylasimAlici : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            if (intent?.action == Intent.ACTION_SEND) {
                val metin = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString() ?: ""
                val konu = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: ""
                BankaKuyrugu.ekle(applicationContext, if (konu.isBlank()) metin else "$konu\n$metin", konu, "paylasim", kontrol = false)
            }
            packageManager.getLaunchIntentForPackage(packageName)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                startActivity(it)
            }
        } catch (_: Exception) {
        }
        finish()
    }
}
