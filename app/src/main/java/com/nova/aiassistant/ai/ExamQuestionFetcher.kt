package com.nova.aiassistant.ai

import android.content.Context
import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ExamQuizItem(
    val exam: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

/**
 * Provides a small built-in general-studies practice set and optionally fetches
 * general-knowledge trivia from Open Trivia DB. These items are practice material,
 * not verified official SSC/UPSC previous-year questions.
 */
class ExamQuestionFetcher(context: Context) {
    private val prefs = context.getSharedPreferences("laddoo_exam_questions", Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun builtInPracticeBank(): List<ExamQuizItem> = listOf(
        ExamQuizItem(
            exam = "Polity Practice",
            question = "Bharat ke Samvidhan mein 'Fundamental Duties' kis Amendment se jodi gayi thi?",
            options = listOf("42nd Amendment", "44th Amendment", "52nd Amendment", "86th Amendment"),
            correctIndex = 0,
            explanation = "42nd Constitutional Amendment Act, 1976 ne Swaran Singh Committee ki sifarish par Article 51A joda."
        ),
        ExamQuizItem(
            exam = "Polity Practice",
            question = "Reserve Bank of India (RBI) ki sthapna kis varsh hui thi?",
            options = listOf("1935", "1947", "1949", "1950"),
            correctIndex = 0,
            explanation = "RBI 1 April 1935 ko RBI Act 1934 ke tahat establish hua tha."
        ),
        ExamQuizItem(
            exam = "General Studies Practice",
            question = "India ki sabse lambi nadi (length inside India) kaun si hai?",
            options = listOf("Yamuna", "Ganga", "Godavari", "Brahmaputra"),
            correctIndex = 1,
            explanation = "Ganga Bharat mein lagbhag 2,525 km lambi hai."
        ),
        ExamQuizItem(
            exam = "Science Practice",
            question = "Vitamin C ki kami se kaun si bimari hoti hai?",
            options = listOf("Rickets", "Scurvy", "Beriberi", "Night Blindness"),
            correctIndex = 1,
            explanation = "Vitamin C (Ascorbic acid) ki kami se Scurvy hoti hai."
        ),
        ExamQuizItem(
            exam = "Polity Practice",
            question = "Rajya Sabha ka ex-officio Chairman kaun hota hai?",
            options = listOf("President", "Prime Minister", "Vice President", "Lok Sabha Speaker"),
            correctIndex = 2,
            explanation = "Article 64 ke mutabik Bharat ka Vice President Rajya Sabha ka Chairman hota hai."
        ),
        ExamQuizItem(
            exam = "History Practice",
            question = "Panipat ki pehli ladai (First Battle of Panipat) kis varsh hui thi?",
            options = listOf("1526", "1556", "1761", "1576"),
            correctIndex = 0,
            explanation = "21 April 1526 ko Babur aur Ibrahim Lodi ke beech Panipat ki pehli ladai hui thi."
        ),
        ExamQuizItem(
            exam = "Geography Practice",
            question = "Kark Rekha (Tropic of Cancer) Bharat ke kitne rajyon se hokar guzarti hai?",
            options = listOf("6", "7", "8", "9"),
            correctIndex = 2,
            explanation = "Gujarat, Rajasthan, MP, Chhattisgarh, Jharkhand, West Bengal, Tripura, Mizoram (total 8 rajya)."
        ),
        ExamQuizItem(
            exam = "Science Practice",
            question = "SI unit of Electric Current kya hoti hai?",
            options = listOf("Volt", "Ohm", "Ampere", "Watt"),
            correctIndex = 2,
            explanation = "Electric current ki SI unit Ampere (A) hoti hai."
        )
    )

    fun loadAllQuestions(): List<ExamQuizItem> {
        val cached = loadCachedOnlineQuestions()
        return builtInPracticeBank() + cached
    }

    fun lastUpdatedDate(): String = prefs.getString("last_updated", "Built-in GK Practice Bank") ?: "Built-in GK Practice Bank"

    fun needsDailyRefresh(): Boolean {
        val today = todayKey()
        return prefs.getString("last_updated_key", "") != today
    }

    suspend fun fetchFreshQuestions(): Result<List<ExamQuizItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://opentdb.com/api.php?amount=12&category=9&type=multiple"
            val req = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "MyLaddooAndroidApp/1.0")
                .build()

            val fetched = mutableListOf<ExamQuizItem>()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val results = json.optJSONArray("results") ?: error("No results")
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val category = decodeHtml(obj.optString("category", "General Knowledge"))
                    val question = decodeHtml(obj.optString("question"))
                    val correct = decodeHtml(obj.optString("correct_answer"))
                    val wrongArr = obj.optJSONArray("incorrect_answers") ?: continue
                    val options = mutableListOf(correct)
                    for (j in 0 until wrongArr.length()) {
                        options.add(decodeHtml(wrongArr.getString(j)))
                    }
                    options.shuffle()
                    val correctIdx = options.indexOf(correct)
                    fetched.add(
                        ExamQuizItem(
                            exam = "OpenTDB • ${category.take(18)}",
                            question = question,
                            options = options,
                            correctIndex = correctIdx,
                            explanation = "Correct Answer: $correct"
                        )
                    )
                }
            }

            if (fetched.isNotEmpty()) {
                saveCachedOnlineQuestions(fetched)
            }
            builtInPracticeBank() + fetched
        }
    }

    private fun saveCachedOnlineQuestions(items: List<ExamQuizItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("exam", item.exam)
                    put("question", item.question)
                    put("options", JSONArray(item.options))
                    put("correctIndex", item.correctIndex)
                    put("explanation", item.explanation)
                }
            )
        }
        val dateLabel = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
        prefs.edit()
            .putString("cached_questions", arr.toString())
            .putString("last_updated", "Updated $dateLabel")
            .putString("last_updated_key", todayKey())
            .apply()
    }

    private fun loadCachedOnlineQuestions(): List<ExamQuizItem> {
        val raw = prefs.getString("cached_questions", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ExamQuizItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optsArr = obj.getJSONArray("options")
                val opts = List(optsArr.length()) { optsArr.getString(it) }
                list.add(
                    ExamQuizItem(
                        exam = obj.optString("exam", "Live GK"),
                        question = obj.optString("question"),
                        options = opts,
                        correctIndex = obj.optInt("correctIndex", 0),
                        explanation = obj.optString("explanation")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun decodeHtml(input: String): String {
        return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString().trim()
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}
