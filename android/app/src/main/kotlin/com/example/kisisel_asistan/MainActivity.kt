package com.example.kisisel_asistan

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

// Parmak izi / yüz doğrulaması (local_auth) FragmentActivity ister.
// "alfred/guvenlik" kanalı: son uygulamalarda ve ekran görüntüsünde içeriği gizler (FLAG_SECURE).
// "alfred/banka" kanalı: "Paylaş → Alfred" kuyruğu.
class MainActivity : FlutterFragmentActivity() {
    private var bankaKanali: MethodChannel? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "alfred/guvenlik").setMethodCallHandler { call, result ->
            when (call.method) {
                "ekranGizle" -> {
                    val acik = call.argument<Boolean>("acik") ?: false
                    runOnUiThread {
                        if (acik) {
                            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }

        val kanal = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "alfred/banka")
        bankaKanali = kanal
        kanal.setMethodCallHandler { call, result ->
            when (call.method) {
                "bekleyenler" -> result.success(BankaKuyrugu.alVeTemizle(applicationContext))
                else -> result.notImplemented()
            }
        }
        // Uygulama açıkken paylaşım gelirse Flutter'a haber ver
        BankaKuyrugu.dinleyici = {
            Handler(Looper.getMainLooper()).post {
                try { bankaKanali?.invokeMethod("kuyrukDegisti", null) } catch (_: Exception) {}
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == "alfred.BANKA") {
            try { bankaKanali?.invokeMethod("kuyrukDegisti", null) } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        BankaKuyrugu.dinleyici = null
        bankaKanali = null
        super.onDestroy()
    }
}
