package com.example.dlinkblocker

import android.net.Network
import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ModemClient(
    ip: String,
    user: String,
    pass: String,
    private val network: Network? = null
) {
    private val base = "http://$ip"
    private val auth = "Basic " + Base64.encodeToString("$user:$pass".toByteArray(), Base64.NO_WRAP)

    companion object {
        const val PAGE_PATH = "/todmngr.html"
        const val ADD_PATH = "/todmngr.tod"
        // Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64
        const val ALL_DAYS = 127
    }

    private fun get(path: String): String {
        val url = URL(base + path)
        val c = (network?.openConnection(url) ?: url.openConnection()) as HttpURLConnection
        try {
            c.setRequestProperty("Authorization", auth)
            c.connectTimeout = 5000
            c.readTimeout = 8000
            if (c.responseCode == 401) error("نام کاربری یا رمز مودم اشتباه است")
            if (c.responseCode !in 200..299) error("خطای HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    private fun fetchSessionKey(): String {
        val html = get(PAGE_PATH)
        return Regex("""sessionKey\s*=\s*['"]?(\d+)""").find(html)?.groupValues?.get(1)
            ?: error("sessionKey پیدا نشد؛ احتمالاً فریمور متفاوت است")
    }

    fun blockMac(name: String, mac: String, start: String, end: String, days: Int = ALL_DAYS): String {
        require(Regex("^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$").matches(mac)) { "فرمت مک آدرس نادرست است" }
        val s = toMinutes(start)
        val e = toMinutes(end)
        val key = fetchSessionKey()
        val q = "action=add" +
                "&username=${enc(name)}" +
                "&mac=${enc(mac.replace('-', ':').lowercase())}" +
                "&days=$days" +
                "&start_time=$s" +
                "&end_time=$e" +
                "&sessionKey=$key"
        return get("$ADD_PATH?$q")
    }

    private fun toMinutes(t: String): Int {
        val p = t.split(":")
        require(p.size == 2) { "ساعت باید به شکل HH:mm باشد" }
        val h = p[0].toInt(); val m = p[1].toInt()
        require(h in 0..23 && m in 0..59) { "ساعت نامعتبر است" }
        return h * 60 + m
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
}
