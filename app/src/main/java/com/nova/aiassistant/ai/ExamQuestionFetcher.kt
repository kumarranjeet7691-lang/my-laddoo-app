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
import java.util.Calendar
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
 * Provides a curated SSC CGL-style English practice bank across Quant, Reasoning,
 * English, General Awareness, and Computer Knowledge, plus daily-rotating
 * general-knowledge practice fetched from Open Trivia DB.
 *
 * Clearly labeled as Practice Material — not claimed as verified official SSC PYQs.
 */
class ExamQuestionFetcher(context: Context) {
    private val prefs = context.getSharedPreferences("laddoo_exam_questions", Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun builtInPracticeBank(): List<ExamQuizItem> = listOf(
        // Quantitative Aptitude
        ExamQuizItem(
            exam = "SSC Practice • Quant",
            question = "If an article is sold for ₹720 at a 20% profit, what is its cost price?",
            options = listOf("₹560", "₹576", "₹600", "₹620"),
            correctIndex = 2,
            explanation = "Cost Price = 720 / 1.20 = ₹600."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Quant",
            question = "If x + 1/x = 5, what is the value of x² + 1/x²?",
            options = listOf("21", "23", "25", "27"),
            correctIndex = 1,
            explanation = "(x + 1/x)² = x² + 1/x² + 2 ⇒ x² + 1/x² = 25 − 2 = 23."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Quant",
            question = "A and B can complete a task in 12 and 18 days respectively. Working together, how many days will they take?",
            options = listOf("6.5 days", "7.2 days", "8 days", "9 days"),
            correctIndex = 1,
            explanation = "Combined rate = 1/12 + 1/18 = 5/36 per day ⇒ Time = 36/5 = 7.2 days."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Quant",
            question = "A sum doubles itself in 8 years at simple interest. What is the annual rate of interest?",
            options = listOf("10%", "12.5%", "15%", "16%"),
            correctIndex = 1,
            explanation = "SI = P ⇒ P = (P × R × 8)/100 ⇒ R = 100/8 = 12.5%."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Quant",
            question = "What is the value of sin²30° + cos²30° + tan²45°?",
            options = listOf("1", "1.5", "2", "2.5"),
            correctIndex = 2,
            explanation = "sin²θ + cos²θ = 1 and tan45° = 1, so 1 + 1² = 2."
        ),
        // Reasoning
        ExamQuizItem(
            exam = "SSC Practice • Reasoning",
            question = "Find the next number in the series: 3, 7, 15, 31, 63, ?",
            options = listOf("95", "111", "127", "129"),
            correctIndex = 2,
            explanation = "Pattern: ×2 + 1 each step. 63 × 2 + 1 = 127."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Reasoning",
            question = "Book : Author :: Painting : ?",
            options = listOf("Gallery", "Brush", "Artist", "Canvas"),
            correctIndex = 2,
            explanation = "A Book is created by an Author; a Painting is created by an Artist."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Reasoning",
            question = "In a certain code, CAT is written as 3120. How is DOG written in that code?",
            options = listOf("4157", "4167", "3157", "4158"),
            correctIndex = 0,
            explanation = "Each letter is replaced by its alphabetical position: D=4, O=15, G=7 ⇒ 4157."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Reasoning",
            question = "Find the odd one out: Square, Rectangle, Circle, Rhombus",
            options = listOf("Square", "Rectangle", "Circle", "Rhombus"),
            correctIndex = 2,
            explanation = "Square, Rectangle, and Rhombus are polygons with 4 sides; Circle has no straight sides."
        ),
        // English Comprehension
        ExamQuizItem(
            exam = "SSC Practice • English",
            question = "Choose the correct synonym of 'METICULOUS':",
            options = listOf("Careless", "Thorough", "Hasty", "Vague"),
            correctIndex = 1,
            explanation = "Meticulous means showing great attention to detail; thorough."
        ),
        ExamQuizItem(
            exam = "SSC Practice • English",
            question = "Choose the meaning of the idiom 'Bite the bullet':",
            options = listOf(
                "Avoid a difficult task",
                "Face a painful or difficult situation bravely",
                "Speak carelessly",
                "Celebrate early"
            ),
            correctIndex = 1,
            explanation = "'Bite the bullet' means to endure an unavoidable or unpleasant situation with courage."
        ),
        ExamQuizItem(
            exam = "SSC Practice • English",
            question = "One-word substitution: 'A person who speaks many languages'",
            options = listOf("Altruist", "Polyglot", "Stoic", "Pedant"),
            correctIndex = 1,
            explanation = "A polyglot knows and uses several languages."
        ),
        ExamQuizItem(
            exam = "SSC Practice • English",
            question = "Identify the grammatically correct sentence:",
            options = listOf(
                "Neither of the boys were present.",
                "Neither of the boys was present.",
                "Neither of the boy was present.",
                "Neither of the boys have present."
            ),
            correctIndex = 1,
            explanation = "'Neither' is singular and takes a singular verb ('was') with a plural noun after 'of'."
        ),
        // General Awareness — Polity
        ExamQuizItem(
            exam = "SSC Practice • Polity",
            question = "Fundamental Duties were added to the Indian Constitution by which Amendment?",
            options = listOf("42nd Amendment", "44th Amendment", "52nd Amendment", "86th Amendment"),
            correctIndex = 0,
            explanation = "The 42nd Constitutional Amendment Act, 1976 added Article 51A on the recommendation of the Swaran Singh Committee."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Polity",
            question = "Who is the ex-officio Chairman of the Rajya Sabha?",
            options = listOf("President", "Prime Minister", "Vice President", "Lok Sabha Speaker"),
            correctIndex = 2,
            explanation = "Under Article 64 of the Constitution, the Vice President of India serves as the ex-officio Chairman of the Rajya Sabha."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Polity",
            question = "Which Article deals with the Right to Constitutional Remedies?",
            options = listOf("Article 14", "Article 19", "Article 21", "Article 32"),
            correctIndex = 3,
            explanation = "Article 32 empowers citizens to approach the Supreme Court for enforcement of Fundamental Rights."
        ),
        // General Awareness — Economy, History, Geography, Science
        ExamQuizItem(
            exam = "SSC Practice • Economy",
            question = "In which year was the Reserve Bank of India (RBI) established?",
            options = listOf("1935", "1947", "1949", "1950"),
            correctIndex = 0,
            explanation = "RBI commenced operations on 1 April 1935 under the RBI Act, 1934."
        ),
        ExamQuizItem(
            exam = "SSC Practice • History",
            question = "In which year was the First Battle of Panipat fought?",
            options = listOf("1526", "1556", "1761", "1576"),
            correctIndex = 0,
            explanation = "Fought on 21 April 1526 between Babur and Ibrahim Lodi."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Geography",
            question = "Through how many Indian states does the Tropic of Cancer pass?",
            options = listOf("6", "7", "8", "9"),
            correctIndex = 2,
            explanation = "Gujarat, Rajasthan, MP, Chhattisgarh, Jharkhand, West Bengal, Tripura, and Mizoram (8 states)."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Geography",
            question = "Which is the longest river flowing entirely inside India's mainstream length?",
            options = listOf("Yamuna", "Ganga", "Godavari", "Narmada"),
            correctIndex = 1,
            explanation = "The Ganga flows approximately 2,525 km through India."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Science",
            question = "Deficiency of Vitamin C causes which disease?",
            options = listOf("Rickets", "Scurvy", "Beriberi", "Night Blindness"),
            correctIndex = 1,
            explanation = "Vitamin C (ascorbic acid) deficiency causes scurvy."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Science",
            question = "What is the SI unit of electric current?",
            options = listOf("Volt", "Ohm", "Ampere", "Watt"),
            correctIndex = 2,
            explanation = "Electric current is measured in Amperes (A)."
        ),
        // Computer Knowledge (Tier 2)
        ExamQuizItem(
            exam = "SSC Practice • Computer",
            question = "Which keyboard shortcut permanently deletes a file without sending it to the Recycle Bin in Windows?",
            options = listOf("Ctrl + Delete", "Shift + Delete", "Alt + Delete", "Ctrl + Shift + X"),
            correctIndex = 1,
            explanation = "Shift + Delete bypasses the Recycle Bin and deletes the selected item permanently."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Computer",
            question = "Which type of memory is volatile and loses its data when power is turned off?",
            options = listOf("ROM", "SSD", "RAM", "Flash Drive"),
            correctIndex = 2,
            explanation = "RAM (Random Access Memory) is volatile primary memory."
        )
    )

    fun loadAllQuestions(): List<ExamQuizItem> {
        val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val rotatedBuiltIn = rotateDaily(builtInPracticeBank(), daySeed)
        val cached = loadCachedOnlineQuestions()
        return rotatedBuiltIn + cached
    }

    private fun rotateDaily(items: List<ExamQuizItem>, daySeed: Int): List<ExamQuizItem> {
        if (items.isEmpty()) return items
        val shift = daySeed % items.size
        return items.drop(shift) + items.take(shift)
    }

    fun lastUpdatedDate(): String =
        prefs.getString("last_updated", "Daily SSC Practice Bank (24 Qs)") ?: "Daily SSC Practice Bank (24 Qs)"

    fun needsDailyRefresh(): Boolean {
        val today = todayKey()
        return prefs.getString("last_updated_key", "") != today
    }

    suspend fun fetchFreshQuestions(): Result<List<ExamQuizItem>> = withContext(Dispatchers.IO) {
        runCatching {
            // Rotate OpenTDB categories daily: 9=GK, 17=Science, 18=Computers, 22=Geography, 23=History
            val categories = listOf(9, 17, 18, 22, 23)
            val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val cat1 = categories[day % categories.size]
            val cat2 = categories[(day + 2) % categories.size]

            val fetched = mutableListOf<ExamQuizItem>()
            for (cat in listOf(cat1, cat2)) {
                val url = "https://opentdb.com/api.php?amount=8&category=$cat&type=multiple"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "MyLaddooAndroidApp/1.0")
                    .build()

                runCatching {
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val results = json.optJSONArray("results") ?: return@use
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
                                    exam = "Live GK • ${category.take(18)}",
                                    question = question,
                                    options = options,
                                    correctIndex = correctIdx,
                                    explanation = "Correct Answer: $correct"
                                )
                            )
                        }
                    }
                }
            }

            if (fetched.isEmpty()) error("Could not fetch live practice questions. Check internet connection.")
            saveCachedOnlineQuestions(fetched)
            loadAllQuestions()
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
            .putString("last_updated", "Updated $dateLabel • ${items.size} live Qs")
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
