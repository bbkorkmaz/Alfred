package com.example.kisisel_asistan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

// Banka SMS'leri, banka e-postası bildirimleri ve "Paylaş" ile gelen metinler burada biriktirilir.
// Asıl çözümleme Flutter (Dart) tarafında yapılır: uygulama açılınca ya da öne gelince kuyruk okunur.
object BankaKuyrugu {
    private const val TERCIH = "alfred_banka"
    private const val KANAL = "alfred_banka"
    private const val BILDIRIM_NO = 7701

    // Sadece bu kelimelerden biri VE bir ekstre sözcüğü geçen mesajlar alınır
    private val bankaKelimeleri = listOf("akbank", "axess", "wings", "vakif", "teb", "cepteteb", "is bankasi", "isbank", "iscep", "maximum")
    private val ekstreKelimeleri = listOf("son odeme", "hesap ozet", "ekstre", "donem borc")

    // Uygulama açıkken Flutter'a "yeni mesaj var" demek için (MainActivity atar)
    @Volatile var dinleyici: (() -> Unit)? = null

    fun normal(s: String): String {
        var t = s.replace("İ", "i").replace("I", "ı").lowercase(Locale("tr"))
        val harf = mapOf("ı" to "i", "ş" to "s", "ğ" to "g", "ü" to "u", "ö" to "o", "ç" to "c", "̇" to "")
        for ((k, v) in harf) t = t.replace(k, v)
        return t.replace(Regex("\\s+"), " ").trim()
    }

    private fun kelimeVar(metin: String, kelime: String): Boolean =
        Regex("(^|[^a-z])" + Regex.escape(kelime) + "([^a-z]|$)").containsMatchIn(metin)

    fun ilgiliMi(metin: String): Boolean {
        val n = normal(metin)
        return ekstreKelimeleri.any { n.contains(it) } && bankaKelimeleri.any { kelimeVar(n, it) }
    }

    private fun tercih(c: Context) = c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE)

    // kontrol=false: "Paylaş" gibi kullanıcının bilerek gönderdiği metinler (süzülmez, bildirim gösterilmez)
    @Synchronized
    fun ekle(c: Context, metin: String, gonderen: String, kaynak: String, kontrol: Boolean = true): Boolean {
        if (metin.isBlank()) return false
        if (kontrol && !ilgiliMi("$gonderen $metin")) return false
        val p = tercih(c)
        // Aynı mesaj hem SMS'ten hem bildirimden gelebilir; bir kez alınır
        val ozet = normal(metin).hashCode().toString()
        val sonlar = JSONArray(p.getString("son_ozetler", "[]"))
        if (kontrol) {
            for (i in 0 until sonlar.length()) if (sonlar.optString(i) == ozet) return false
        }
        sonlar.put(ozet)
        val kirpik = JSONArray()
        val bas = maxOf(0, sonlar.length() - 40)
        for (i in bas until sonlar.length()) kirpik.put(sonlar.get(i))

        val kuyruk = JSONArray(p.getString("kuyruk", "[]"))
        kuyruk.put(JSONObject().put("m", metin).put("g", gonderen).put("k", kaynak).put("z", System.currentTimeMillis()))
        p.edit().putString("kuyruk", kuyruk.toString()).putString("son_ozetler", kirpik.toString()).commit()

        try { dinleyici?.invoke() } catch (_: Exception) {}
        if (kontrol) bildirimGoster(c, gonderen)
        return true
    }

    @Synchronized
    fun alVeTemizle(c: Context): String {
        val p = tercih(c)
        val ham = p.getString("kuyruk", "[]") ?: "[]"
        p.edit().putString("kuyruk", "[]").commit()
        return ham
    }

    private fun bildirimGoster(c: Context, gonderen: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(KANAL) == null) {
                    nm.createNotificationChannel(NotificationChannel(KANAL, "Banka mesajları", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Ekstre ve son ödeme mesajı algılandığında"
                    })
                }
            }
            val ac = Intent(c, MainActivity::class.java).apply {
                action = "alfred.BANKA"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val pi = PendingIntent.getActivity(c, BILDIRIM_NO, ac, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val kimden = if (gonderen.isBlank()) "Banka" else gonderen
            val n = NotificationCompat.Builder(c, KANAL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Ekstre mesajı algılandı")
                .setContentText("$kimden • Alfred'e işlemek için dokun")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(c).notify(BILDIRIM_NO, n)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }
}
