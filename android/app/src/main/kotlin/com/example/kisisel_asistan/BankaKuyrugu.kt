package com.example.kisisel_asistan

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

// "Paylaş → Alfred" ile gelen metinler burada biriktirilir.
// Asıl çözümleme Flutter (Dart) tarafında yapılır: uygulama açılınca ya da öne gelince kuyruk okunur.
// Not: SMS ve bildirim okuma bilerek yok; bu izinler Google Play Protect'in GitHub'dan kurulumu engellemesine yol açıyor.
object BankaKuyrugu {
    private const val TERCIH = "alfred_banka"

    // Uygulama açıkken Flutter'a "yeni metin var" demek için (MainActivity atar)
    @Volatile var dinleyici: (() -> Unit)? = null

    private fun tercih(c: Context) = c.getSharedPreferences(TERCIH, Context.MODE_PRIVATE)

    @Synchronized
    fun ekle(c: Context, metin: String, gonderen: String, kaynak: String) {
        if (metin.isBlank()) return
        val p = tercih(c)
        val kuyruk = JSONArray(p.getString("kuyruk", "[]"))
        kuyruk.put(JSONObject().put("m", metin).put("g", gonderen).put("k", kaynak).put("z", System.currentTimeMillis()))
        p.edit().putString("kuyruk", kuyruk.toString()).commit()
        try { dinleyici?.invoke() } catch (_: Exception) {}
    }

    @Synchronized
    fun alVeTemizle(c: Context): String {
        val p = tercih(c)
        val ham = p.getString("kuyruk", "[]") ?: "[]"
        p.edit().putString("kuyruk", "[]").commit()
        return ham
    }
}
