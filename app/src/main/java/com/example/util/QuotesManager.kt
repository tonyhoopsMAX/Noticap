package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

data class DailyQuote(
    val text: String,
    val author: String,
    val isLive: Boolean = false,
)

/**
 * Provides gentle daily life tips & quotes in the user's selected language.
 * Fetches live English quotes over HTTPS when online access is enabled;
 * switches seamlessly to curated native-language quotes for Bangla, Spanish, Hindi, Arabic, and French.
 */
object QuotesManager {

    private val englishQuotes = listOf(
        DailyQuote("Peace begins the moment you choose what deserves your attention.", "NotiCap"),
        DailyQuote("Small quiet steps every day outlast loud bursts of hurry.", "Daily Tip"),
        DailyQuote("Protect your morning hour; the rest of the day will follow.", "Daily Tip"),
        DailyQuote("Not every ping is urgent. Most things can wait until you breathe.", "NotiCap"),
        DailyQuote("Rest is not a reward for finishing everything; it is how you keep going.", "Daily Tip"),
        DailyQuote("A calm mind notices beauty that a rushed mind scrolls past.", "Daily Tip"),
        DailyQuote("Be kind to yourself today — progress counts even when it is quiet.", "Daily Tip"),
        DailyQuote("Drink a glass of water, drop your shoulders, and unclench your jaw.", "Quick Reset"),
        DailyQuote("Do one meaningful thing fully instead of five things half-distracted.", "Daily Tip"),
        DailyQuote("Silence is where good ideas and real patience grow.", "Daily Tip"),
        DailyQuote("Your attention is precious — spend it on people and work you love.", "NotiCap"),
        DailyQuote("Tomorrow feels lighter when you end tonight with a gentle pause.", "Daily Tip"),
        DailyQuote("You do not need to reply instantly to prove you care.", "Daily Tip"),
        DailyQuote("Look away from the screen for 20 seconds and soften your gaze.", "Eye Care"),
        DailyQuote("Focus is saying no to ten good distractions for one great moment.", "Daily Tip"),
        DailyQuote("A five-minute walk can untangle an hour of worry.", "Quick Reset"),
    )

    private val banglaQuotes = listOf(
        DailyQuote("যখন আপনি ঠিক করেন কোনটিতে মনোযোগ দেবেন, ঠিক তখনই শান্তি শুরু হয়।", "NotiCap"),
        DailyQuote("প্রতিদিনের ছোট শান্ত পদক্ষেপই তাড়াহুড়োর চেয়ে অনেক বেশি দূর এগিয়ে নিয়ে যায়।", "আজকের পরামর্শ"),
        DailyQuote("সকালের প্রথম ঘণ্টাটি নিজেকে দিন; পুরো দিনটি সুন্দরভাবে সাজবে।", "আজকের পরামর্শ"),
        DailyQuote("প্রতিটি নোটিফিকেশন জরুরি নয়—শ্বাস নিয়ে ভাবলে বেশিরভাগই অপেক্ষা করতে পারে।", "NotiCap"),
        DailyQuote("বিশ্রাম কোনো অলসতা নয়; এটি আবার এগিয়ে যাওয়ার শক্তি।", "আজকের পরামর্শ"),
        DailyQuote("এক গ্লাস পানি খান, কাঁধ শিথিল করুন এবং একটু গভীর শ্বাস নিন।", "ছোট বিরতি"),
        DailyQuote("পাঁচটি কাজে অর্ধমনস্ক হওয়ার চেয়ে একটি গুরুত্বপূর্ণ কাজ মন দিয়ে করুন।", "আজকের পরামর্শ"),
        DailyQuote("নিজের প্রতি দয়ালু হোন—নীরব উন্নতিও আসল উন্নতি।", "আজকের পরামর্শ"),
        DailyQuote("স্ক্রিন থেকে ২০ সেকেন্ড চোখ সরিয়ে দূরের কিছু দেখুন।", "চোখের যত্ন"),
        DailyQuote("ভালোবাসা প্রমাণ করতে সব মেসেজের সাথে সাথে উত্তর দেওয়া জরুরি নয়।", "আজকের পরামর্শ"),
    )

    private val spanishQuotes = listOf(
        DailyQuote("La paz empieza cuando eliges qué merece tu atención.", "NotiCap"),
        DailyQuote("Los pequeños pasos diarios valen más que la prisa constante.", "Consejo diario"),
        DailyQuote("No cada aviso es urgente. Casi todo puede esperar un respiro.", "NotiCap"),
        DailyQuote("Descansar no es rendirse; es la forma de seguir adelante.", "Consejo diario"),
        DailyQuote("Bebe un vaso de agua, relaja los hombros y respira hondo.", "Pausa rápida"),
        DailyQuote("Haz una cosa importante con calma en lugar de cinco a medias.", "Consejo diario"),
        DailyQuote("Aparta la vista de la pantalla 20 segundos y descansa los ojos.", "Salud visual"),
        DailyQuote("No necesitas responder al instante para demostrar que te importa.", "Consejo diario"),
    )

    private val hindiQuotes = listOf(
        DailyQuote("शांति उसी पल शुरू होती है जब आप तय करते हैं कि किस पर ध्यान देना है।", "NotiCap"),
        DailyQuote("हर दिन के छोटे शांत कदम जल्दबाज़ी से कहीं आगे ले जाते हैं।", "दैनिक सुझाव"),
        DailyQuote("हर नोटिफिकेशन ज़रूरी नहीं होता। ज़्यादातर चीज़ें इंतज़ार कर सकती हैं।", "NotiCap"),
        DailyQuote("आराम कोई इनाम नहीं, यह आगे बढ़ने की ताकत है।", "दैनिक सुझाव"),
        DailyQuote("एक गिलास पानी पिएं, कंधे ढीले छोड़ें और गहरी सांस लें।", "छोटा ब्रेक"),
        DailyQuote("पांच काम अधूरे करने से बेहतर है एक काम पूरे मन से करें।", "दैनिक सुझाव"),
        DailyQuote("20 सेकंड स्क्रीन से नज़र हटाकर अपनी आंखों को आराम दें।", "आंखों की देखभाल"),
        DailyQuote("परवाह साबित करने के लिए हर मैसेज का तुरंत जवाब देना ज़रूरी नहीं।", "दैनिक सुझाव"),
    )

    private val arabicQuotes = listOf(
        DailyQuote("يبدأ السلام عندما تختار ما يستحق انتباهك.", "NotiCap"),
        DailyQuote("الخطوات الهادئة الصغيرة تدوم أكثر من العجلة الصاخبة.", "نصيحة اليوم"),
        DailyQuote("ليس كل إشعار عاجلًا؛ معظم الأمور يمكن أن تنتظر لحظة تنفّس.", "NotiCap"),
        DailyQuote("الراحة ليست مكافأة بعد الإنجاز، بل هي طريقك للاستمرار.", "نصيحة اليوم"),
        DailyQuote("اشرب كوب ماء، وأرخِ كتفيك، وخذ نفسًا عميقًا الآن.", "استراحة قصيرة"),
        DailyQuote("أنجز شيئًا واحدًا مهمًا بتركيز بدلًا من خمسة بتشتّت.", "نصيحة اليوم"),
        DailyQuote("أبعد نظرك عن الشاشة لمدة 20 ثانية لإراحة عينيك.", "العناية بالعين"),
        DailyQuote("لا تحتاج للرد فورًا لتُثبت اهتمامك.", "نصيحة اليوم"),
    )

    private val frenchQuotes = listOf(
        DailyQuote("La paix commence lorsque vous choisissez ce qui mérite votre attention.", "NotiCap"),
        DailyQuote("De petits pas calmes chaque jour durent plus longtemps que la hâte.", "Conseil du jour"),
        DailyQuote("Chaque alerte n'est pas urgente. La plupart peuvent attendre un souffle.", "NotiCap"),
        DailyQuote("Le repos n'est pas une récompense ; c'est ce qui permet d'avancer.", "Conseil du jour"),
        DailyQuote("Buvez un verre d'eau, relâchez vos épaules et respirez doucement.", "Courte pause"),
        DailyQuote("Faites une seule chose importante pleinement plutôt que cinq distraitement.", "Conseil du jour"),
        DailyQuote("Détournez les yeux de l'écran pendant 20 secondes pour vous reposer.", "Soin des yeux"),
        DailyQuote("Vous n'avez pas à répondre instantanément pour prouver que vous tenez aux autres.", "Conseil du jour"),
    )

    private fun poolFor(language: AppLanguage): List<DailyQuote> = when (language) {
        AppLanguage.ENGLISH -> englishQuotes
        AppLanguage.BANGLA -> banglaQuotes
        AppLanguage.SPANISH -> spanishQuotes
        AppLanguage.HINDI -> hindiQuotes
        AppLanguage.ARABIC -> arabicQuotes
        AppLanguage.FRENCH -> frenchQuotes
    }

    fun randomLocalQuote(
        language: AppLanguage = AppLanguage.ENGLISH,
        excludeText: String? = null,
    ): DailyQuote {
        val pool = poolFor(language)
        val candidates = if (excludeText.isNullOrBlank()) {
            pool
        } else {
            pool.filterNot { it.text == excludeText }.ifEmpty { pool }
        }
        return candidates[Random.nextInt(candidates.size)]
    }

    suspend fun fetchFreshQuote(
        allowOnline: Boolean,
        language: AppLanguage = AppLanguage.ENGLISH,
        previousText: String? = null,
    ): DailyQuote = withContext(Dispatchers.IO) {
        // Keep quotes strictly in the chosen language for non-English selections
        if (!allowOnline || language != AppLanguage.ENGLISH) {
            return@withContext randomLocalQuote(language, previousText)
        }
        fetchFromZenQuotes()?.takeIf { it.text != previousText }
            ?: fetchFromDummyJson()?.takeIf { it.text != previousText }
            ?: randomLocalQuote(language, previousText)
    }

    private fun fetchFromZenQuotes(): DailyQuote? = runCatching {
        val body = httpGet("https://zenquotes.io/api/random") ?: return@runCatching null
        val arr = JSONArray(body)
        if (arr.length() == 0) return@runCatching null
        val obj = arr.getJSONObject(0)
        val q = obj.optString("q").trim()
        val a = obj.optString("a").trim().ifBlank { "Unknown" }
        if (q.length !in 12..180) return@runCatching null
        DailyQuote(text = q, author = a, isLive = true)
    }.getOrNull()

    private fun fetchFromDummyJson(): DailyQuote? = runCatching {
        val body = httpGet("https://dummyjson.com/quotes/random") ?: return@runCatching null
        val obj = JSONObject(body)
        val q = obj.optString("quote").trim()
        val a = obj.optString("author").trim().ifBlank { "Unknown" }
        if (q.length !in 12..180) return@runCatching null
        DailyQuote(text = q, author = a, isLive = true)
    }.getOrNull()

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NotiCap/1.0")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val text = reader.readText()
                    if (text.length <= 16_384) text else null
                }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
