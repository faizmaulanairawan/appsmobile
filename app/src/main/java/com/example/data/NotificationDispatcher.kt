package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class NotifDeliveryResult(
    val ok: Boolean,
    val channel: String,
    val message: String
)

class NotificationDispatcher {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val textMediaType = "text/plain; charset=utf-8".toMediaType()

    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        text: String
    ): NotifDeliveryResult = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val cleanChatId = chatId.trim()
        val cleanText = text.trim().take(3900)

        if (cleanToken.isBlank()) {
            return@withContext NotifDeliveryResult(false, "TELEGRAM", "Bot Token Telegram belum diisi.")
        }
        if (isDemoBotToken(cleanToken)) {
            return@withContext NotifDeliveryResult(
                false,
                "TELEGRAM",
                "Bot Token masih menggunakan contoh demo. Ganti dengan Bot Token asli dari @BotFather."
            )
        }
        if (!isValidTelegramBotToken(cleanToken)) {
            return@withContext NotifDeliveryResult(
                false,
                "TELEGRAM",
                "Format Bot Token Telegram tidak valid (contoh: 123456789:AAH...)."
            )
        }
        if (!isValidTelegramChatId(cleanChatId)) {
            return@withContext NotifDeliveryResult(
                false,
                "TELEGRAM",
                "Format Chat ID Telegram tidak valid (isi angka ID grup/user seperti -100... atau @username)."
            )
        }
        if (cleanText.isBlank()) {
            return@withContext NotifDeliveryResult(false, "TELEGRAM", "Isi pesan Telegram kosong.")
        }

        // Host strictly pinned to official Telegram Bot API over HTTPS
        val endpoint = "https://api.telegram.org/bot$cleanToken/sendMessage"
        val bodyJson = JSONObject().apply {
            put("chat_id", cleanChatId)
            put("text", cleanText)
            put("disable_web_page_preview", true)
        }

        try {
            val req = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (resp.isSuccessful && json?.optBoolean("ok", false) == true) {
                    NotifDeliveryResult(true, "TELEGRAM", "Pesan Telegram berhasil terkirim ke $cleanChatId.")
                } else {
                    val desc = json?.optString("description").orEmpty().ifBlank { "HTTP ${resp.code}" }
                    val friendly = when (resp.code) {
                        401, 404 -> "Bot Token tidak dikenali Telegram ($desc). Periksa token dari @BotFather."
                        400 -> "Chat ID ditolak Telegram ($desc). Pastikan bot sudah dimasukkan ke grup/chat."
                        else -> "Telegram menolak pesan: $desc"
                    }
                    NotifDeliveryResult(false, "TELEGRAM", redactToken(friendly, cleanToken))
                }
            }
        } catch (e: Exception) {
            val safeErr = redactToken(e.localizedMessage ?: "Jaringan error", cleanToken)
            NotifDeliveryResult(false, "TELEGRAM", "Gagal menghubungi server Telegram: $safeErr")
        }
    }

    suspend fun sendEmailViaGas(
        webAppUrl: String,
        secret: String,
        toEmail: String,
        subject: String,
        body: String
    ): NotifDeliveryResult = withContext(Dispatchers.IO) {
        val cleanUrl = webAppUrl.trim()
        val cleanTo = toEmail.trim().take(150)
        val cleanSubject = subject.trim().take(180)
        val cleanBody = body.trim().take(4000)

        if (cleanUrl.isBlank()) {
            return@withContext NotifDeliveryResult(
                false,
                "EMAIL",
                "Konektor Google Apps Script belum diatur. Isi URL Web App GAS untuk mengirim email nyata."
            )
        }
        if (!GasApiClient.isSafeGasHttpsUrl(cleanUrl)) {
            return@withContext NotifDeliveryResult(
                false,
                "EMAIL",
                "URL Web App GAS wajib menggunakan HTTPS yang valid."
            )
        }
        if (!isValidEmail(cleanTo)) {
            return@withContext NotifDeliveryResult(false, "EMAIL", "Alamat email tujuan tidak valid ($cleanTo).")
        }
        if (cleanSubject.isBlank() || cleanBody.isBlank()) {
            return@withContext NotifDeliveryResult(false, "EMAIL", "Subjek atau isi email kosong.")
        }

        try {
            val payload = JSONObject().apply {
                put("action", "sendEmail")
                put("secret", secret.trim())
                put("to", cleanTo)
                put("subject", cleanSubject)
                put("body", cleanBody)
            }
            val req = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(textMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext NotifDeliveryResult(
                        false,
                        "EMAIL",
                        "HTTP ${resp.code} saat mengirim email melalui Apps Script."
                    )
                }
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext NotifDeliveryResult(
                        false,
                        "EMAIL",
                        "Respon Apps Script tidak valid. Pastikan aksi sendEmail sudah ditambahkan & di-deploy versi baru."
                    )
                if (json.optBoolean("ok", false)) {
                    NotifDeliveryResult(
                        true,
                        "EMAIL",
                        json.optString("message", "Email nyata berhasil dikirim ke $cleanTo.")
                    )
                } else {
                    val err = json.optString("error", "Apps Script menolak pengiriman email.")
                    val hint = if (err.contains("action", ignoreCase = true) || err.contains("tidak dikenal", ignoreCase = true)) {
                        " Salin kode sendEmail terbaru dari menu Konektor GAS lalu Deploy versi baru."
                    } else {
                        ""
                    }
                    NotifDeliveryResult(false, "EMAIL", err + hint)
                }
            }
        } catch (e: Exception) {
            NotifDeliveryResult(false, "EMAIL", "Gagal mengirim email via GAS: ${e.localizedMessage ?: "Jaringan error"}")
        }
    }

    companion object {
        private val BOT_TOKEN_REGEX = Regex("^\\d{5,15}:[A-Za-z0-9_\\-]{20,100}$")
        private val CHAT_ID_REGEX = Regex("^-?\\d{5,20}$|^@[A-Za-z0-9_]{4,64}$")
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,10}$")

        fun isDemoBotToken(token: String): Boolean =
            token.contains("demoSIASNBotToken", ignoreCase = true)

        fun isValidTelegramBotToken(token: String): Boolean =
            BOT_TOKEN_REGEX.matches(token.trim())

        fun isValidTelegramChatId(chatId: String): Boolean =
            CHAT_ID_REGEX.matches(chatId.trim())

        fun isValidEmail(email: String): Boolean =
            EMAIL_REGEX.matches(email.trim())

        fun redactToken(message: String, token: String): String {
            if (token.isBlank()) return message
            return message.replace(token, "[TOKEN_DISEMBUNYIKAN]")
        }
    }
}
