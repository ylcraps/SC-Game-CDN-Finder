package com.projectreverse.scdownloader

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var hostInput: EditText
    private lateinit var hashInput: EditText
    private var selectedArchive: Uri? = null
    private val urls = linkedSetOf<String>()
    private val hashes = linkedSetOf<String>()
    private val urlRegex = Regex("https?://[A-Za-z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+", RegexOption.IGNORE_CASE)
    private val hashRegex = Regex("(?i)(?:[a-f0-9]{40}|[a-f0-9]{32})")

    private val bg = Color.rgb(15, 24, 42)
    private val panel = Color.rgb(28, 43, 68)
    private val ink = Color.rgb(247, 250, 255)
    private val muted = Color.rgb(177, 194, 218)
    private val cyan = Color.rgb(55, 207, 231)
    private val yellow = Color.rgb(255, 205, 66)
    private val green = Color.rgb(75, 213, 151)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildHome()
    }

    private fun buildHome() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); clipToPadding = false }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(30))
        }
        scroll.addView(page)

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val mark = TextView(this).apply {
            text = "SC"; textSize = 19f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(18, 34, 55)); gravity = Gravity.CENTER
            background = shape(yellow, 16); layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        brand.addView(text("CDN FINDER", 21f, ink, true))
        brand.addView(text("SUPERcell ASSET LAB  •  ANDROID", 10f, muted, true))
        top.addView(mark); top.addView(brand); page.addView(top)

        val hero = card(Color.rgb(35, 78, 111), 22).apply { setPadding(dp(18), dp(18), dp(18), dp(18)) }
        hero.addView(text("Найди. Проверь. Скачай.", 23f, Color.WHITE, true))
        hero.addView(text("Инструменты для исследования игровых CDN и Fingerprint.", 13f, Color.rgb(224, 243, 255), false).apply { setPadding(0, dp(7), 0, dp(13)) })
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        chips.addView(chip("APK / XAPK", yellow)); chips.addView(space(8)); chips.addView(chip("FINGERPRINT", green)); chips.addView(space(8)); chips.addView(chip("CDN", cyan))
        hero.addView(chips); page.addView(hero, marginTop(18))

        page.addView(sectionTitle("ИНСТРУМЕНТЫ", "Выбери действие"), marginTop(22))
        val scanCard = card(panel, 20).apply { setPadding(dp(16), dp(15), dp(16), dp(16)) }
        scanCard.addView(rowTitle("01", "Сканер игровых архивов", yellow))
        scanCard.addView(text("Ищет адреса серверов и hash-строки внутри APK, XAPK и ZIP. Большие файлы обрабатываются потоком.", 12f, muted, false).apply { setPadding(0, dp(8), 0, dp(13)) })
        scanCard.addView(action("Выбрать APK / XAPK / ZIP", yellow) { pickArchive() })
        scanCard.addView(action("Запустить сканирование", green) { scanArchive() }.apply { setPadding(0, dp(8), 0, 0) })
        page.addView(scanCard, marginTop(10))

        val cdnCard = card(panel, 20).apply { setPadding(dp(16), dp(15), dp(16), dp(16)) }
        cdnCard.addView(rowTitle("02", "Проверка Fingerprint", cyan))
        cdnCard.addView(text("Проверь доступность fingerprint.json по известному CDN и content hash.", 12f, muted, false).apply { setPadding(0, dp(8), 0, dp(10)) })
        hostInput = input("CDN base URL  •  https://…")
        hashInput = input("Fingerprint / content hash")
        cdnCard.addView(hostInput); cdnCard.addView(space(8)); cdnCard.addView(hashInput)
        cdnCard.addView(action("Проверить fingerprint.json", cyan) { fetchFingerprint() }.apply { setPadding(0, dp(12), 0, 0) })
        page.addView(cdnCard, marginTop(10))

        page.addView(sectionTitle("КОНСОЛЬ", "Результаты и статус"), marginTop(22))
        val resultCard = card(Color.rgb(9, 17, 31), 18).apply { setPadding(dp(14), dp(14), dp(14), dp(14)) }
        val status = text("● ГОТОВ К РАБОТЕ", 11f, green, true)
        resultCard.addView(status)
        output = text("Выбери архив для анализа или введи CDN и Fingerprint для проверки.\n\nПодсказка: найденные адреса — кандидаты, их доступность и назначение нужно проверять.", 12f, ink, false).apply { setPadding(0, dp(10), 0, 0) }
        resultCard.addView(output)
        page.addView(resultCard, marginTop(10))
        page.addView(text("SC CDN FINDER  •  ALPHA 0.2", 10f, muted, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(22), 0, 0) })
        setContentView(scroll)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun marginTop(v: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(v) }
    private fun shape(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun card(color: Int, radius: Int) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(color, radius) }
    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun sectionTitle(kicker: String, title: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(text(kicker, 10f, cyan, true))
        addView(text(title, 18f, ink, true).apply { setPadding(0, dp(3), 0, 0) })
    }
    private fun rowTitle(number: String, title: String, color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        addView(TextView(this@MainActivity).apply { text = number; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(24, 34, 50)); gravity = Gravity.CENTER; background = shape(color, 10); layoutParams = LinearLayout.LayoutParams(dp(38), dp(34)) })
        addView(text(title, 16f, ink, true).apply { setPadding(dp(10), 0, 0, 0) })
    }
    private fun chip(label: String, color: Int) = TextView(this).apply { text = label; textSize = 9f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(16, 31, 48)); gravity = Gravity.CENTER; setPadding(dp(9), dp(6), dp(9), dp(6)); background = shape(color, 30) }
    private fun space(width: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(width), 1) }
    private fun action(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(17, 32, 49)); gravity = Gravity.CENTER
        background = shape(color, 14); setPadding(dp(12), dp(14), dp(12), dp(14)); isClickable = true; isFocusable = true; setOnClickListener { onTap() }
    }
    private fun input(hintText: String) = EditText(this).apply {
        hint = hintText; setHintTextColor(Color.rgb(135, 156, 183)); setTextColor(ink); textSize = 13f; setSingleLine(true)
        setPadding(dp(12), dp(11), dp(12), dp(11)); background = shape(Color.rgb(15, 26, 44), 12)
    }
    private fun log(message: String) = runOnUiThread { output.text = message }

    private fun pickArchive() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/vnd.android.package-archive", "application/zip", "application/octet-stream"))
        }
        startActivityForResult(intent, 41)
    }

    @Deprecated("Legacy callback retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            selectedArchive = data?.data
            log("Архив выбран:\n$selectedArchive\n\nНажми «Запустить сканирование».")
        }
    }

    private fun scanArchive() {
        val uri = selectedArchive ?: run { log("Сначала выбери APK, XAPK или ZIP."); return }
        log("Сканирование запущено…")
        thread {
            urls.clear(); hashes.clear()
            var entries = 0; var bytesRead = 0L
            try {
                contentResolver.openInputStream(uri).use { raw ->
                    if (raw == null) error("Не удалось открыть файл")
                    ZipInputStream(BufferedInputStream(raw, 128 * 1024)).use { zip ->
                        val buffer = ByteArray(64 * 1024)
                        var entry = zip.nextEntry
                        while (entry != null) {
                            entries++
                            val name = entry.name.lowercase()
                            val interesting = name.endsWith(".dex") || name.endsWith(".so") || name.endsWith(".xml") || name.endsWith(".json") || name.endsWith(".txt") || name.endsWith(".cfg") || name.endsWith(".ini") || name.endsWith(".properties") || name.endsWith(".dat")
                            var carry = ""
                            while (true) {
                                val count = zip.read(buffer)
                                if (count <= 0) break
                                bytesRead += count
                                if (interesting && !entry.isDirectory) {
                                    val chunk = carry + String(buffer, 0, count, Charsets.ISO_8859_1)
                                    urlRegex.findAll(chunk).forEach { urls.add(it.value.trimEnd('.', ',', ';', ')', ']', '}')) }
                                    if (name.contains("fingerprint") || name.contains("version") || name.endsWith(".dex") || name.endsWith(".so")) hashRegex.findAll(chunk).forEach { hashes.add(it.value) }
                                    carry = chunk.takeLast(256)
                                }
                            }
                            zip.closeEntry(); entry = zip.nextEntry
                            if (entries % 100 == 0) log("Сканирование…\nФайлов: $entries\nПрочитано: ${bytesRead / (1024 * 1024)} МБ")
                        }
                    }
                }
                val report = buildString {
                    append("СКАНИРОВАНИЕ ЗАВЕРШЕНО\nФайлов в архиве: $entries\nПрочитано: ${bytesRead / (1024 * 1024)} МБ\n\n")
                    append("Найденные URL (${urls.size}):\n"); urls.take(100).forEach { append("• $it\n") }
                    append("\nHash-кандидаты (${hashes.size}):\n"); hashes.take(100).forEach { append("• $it\n") }
                    if (urls.isEmpty() && hashes.isEmpty()) append("Совпадений не найдено. Адреса могут быть зашифрованы, сжаты или формироваться динамически.")
                }
                log(report)
            } catch (e: Exception) { log("ОШИБКА СКАНИРОВАНИЯ\n${e.message}") }
        }
    }

    private fun fetchFingerprint() {
        val base = hostInput.text.toString().trim().trimEnd('/')
        val hash = hashInput.text.toString().trim()
        if (!base.startsWith("https://") || hash.isBlank() || hash.contains('/')) { log("Укажи HTTPS CDN URL и hash без слешей."); return }
        log("Проверяю fingerprint.json…")
        thread {
            var connection: HttpURLConnection? = null
            try {
                val target = "$base/$hash/fingerprint.json"
                connection = URL(target).openConnection() as HttpURLConnection
                connection.connectTimeout = 12000; connection.readTimeout = 20000; connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "SC-CDN-Finder/0.2")
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
                log("ЗАПРОС ЗАВЕРШЁН\nHTTP: $code\nURL: $target\nРазмер ответа: ${body.toByteArray().size} байт\n\n${body.take(12000)}")
            } catch (e: Exception) { log("ЗАПРОС НЕ УДАЛСЯ\n${e.message}\nПроверь URL, hash и доступность CDN.") }
            finally { connection?.disconnect() }
        }
    }
}
