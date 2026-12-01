package com.example.kisisel_asistan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

// Parmak izi / yüz doğrulaması (local_auth) FragmentActivity ister.
// "alfred/guvenlik" kanalı: son uygulamalarda ve ekran görüntüsünde içeriği gizler (FLAG_SECURE).
// "alfred/banka" kanalı: banka SMS / bildirim / paylaş kuyruğu ve izinleri.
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
                "smsIzniVar" -> result.success(ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED)
                "smsIzniIste" -> {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECEIVE_SMS), 4711)
                    result.success(null)
                }
                "bildirimErisimiVar" -> result.success(NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName))
                "bildirimErisimiAc" -> {
                    try {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    } catch (_: Exception) {
                        startActivity(Intent(Settings.ACTION_SETTINGS))
                    }
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
        // Uygulama açıkken yeni banka mesajı gelirse Flutter'a haber ver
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
