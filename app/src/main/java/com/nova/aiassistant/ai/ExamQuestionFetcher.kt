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
 * Provides a Maths-first curated SSC CGL-style English practice bank (20 Quant questions
 * with fast exam shortcuts, plus Reasoning, English, General Awareness, and Computer),
 * along with daily-rotating general-knowledge practice from Open Trivia DB.
 *
 * Clearly labeled as Practice Material — not claimed as verified official SSC PYQs.
 */
class ExamQuestionFetcher(context: Context) {
    private val prefs = context.getSharedPreferences("laddoo_exam_questions", Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun mathsPracticeBank(): List<ExamQuizItem> = listOf(
        ExamQuizItem(
            exam = "SSC Maths • Profit & Loss",
            question = "An article is sold for ₹720 at a 20% profit. What is its cost price?",
            options = listOf("₹560", "₹576", "₹600", "₹620"),
            correctIndex = 2,
            explanation = "Shortcut: CP = SP × 100 / (100 + P%) = 720 × 100 / 120 = ₹600."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Profit & Loss",
            question = "A shopkeeper offers two successive discounts of 20% and 10%. What is the single equivalent discount?",
            options = listOf("28%", "30%", "27%", "26%"),
            correctIndex = 0,
            explanation = "Shortcut: D = a + b − (ab/100) = 20 + 10 − 2 = 28%."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Percentage",
            question = "If the price of sugar increases by 25%, by what percent must a family reduce consumption to keep expenditure unchanged?",
            options = listOf("15%", "20%", "22%", "25%"),
            correctIndex = 1,
            explanation = "Shortcut: Reduction = [R / (100 + R)] × 100 = 25/125 × 100 = 20%."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Percentage",
            question = "If A's income is 20% more than B's, then B's income is what percent less than A's?",
            options = listOf("16.67%", "18%", "20%", "25%"),
            correctIndex = 0,
            explanation = "Shortcut: [20 / (100 + 20)] × 100 = 100/6 = 16.67%."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Ratio",
            question = "If A : B = 2 : 3 and B : C = 4 : 5, what is A : B : C?",
            options = listOf("2 : 3 : 5", "8 : 12 : 15", "6 : 9 : 15", "8 : 10 : 15"),
            correctIndex = 1,
            explanation = "Make B equal (LCM 12): A:B = 8:12, B:C = 12:15 ⇒ 8 : 12 : 15."
        ),
        ExamQuizItem(
            exam = "SSC Maths • SI & CI",
            question = "A sum doubles itself in 8 years at simple interest. What is the annual rate of interest?",
            options = listOf("10%", "12.5%", "15%", "16%"),
            correctIndex = 1,
            explanation = "Shortcut: For doubling, R = 100 / T = 100 / 8 = 12.5%."
        ),
        ExamQuizItem(
            exam = "SSC Maths • SI & CI",
            question = "What is the difference between CI and SI on ₹10,000 at 10% per annum for 2 years?",
            options = listOf("₹50", "₹100", "₹150", "₹200"),
            correctIndex = 1,
            explanation = "Shortcut (2 yrs): CI − SI = P(R/100)² = 10000 × (10/100)² = ₹100."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Time & Work",
            question = "A and B can complete a task in 12 and 18 days respectively. Working together, how many days will they take?",
            options = listOf("6.5 days", "7.2 days", "8 days", "9 days"),
            correctIndex = 1,
            explanation = "Shortcut: (A × B)/(A + B) = (12 × 18)/30 = 216/30 = 7.2 days."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Pipes & Cisterns",
            question = "Pipe A fills a tank in 10 hours and Pipe B empties it in 15 hours. If both open together, in how many hours will the tank fill?",
            options = listOf("20 hrs", "25 hrs", "30 hrs", "35 hrs"),
            correctIndex = 2,
            explanation = "LCM = 30 units. A = +3/hr, B = −2/hr. Net = +1/hr ⇒ 30 hours."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Speed & Distance",
            question = "A 150 m long train running at 54 km/h crosses a pole in how many seconds?",
            options = listOf("8 sec", "10 sec", "12 sec", "15 sec"),
            correctIndex = 1,
            explanation = "54 km/h = 54 × 5/18 = 15 m/s. Time = 150 / 15 = 10 sec."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Boats & Streams",
            question = "A boat's speed downstream is 14 km/h and upstream is 8 km/h. What is the speed of the boat in still water?",
            options = listOf("3 km/h", "6 km/h", "11 km/h", "12 km/h"),
            correctIndex = 2,
            explanation = "Shortcut: Still water speed = (Down + Up) / 2 = (14 + 8) / 2 = 11 km/h."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Average",
            question = "The average of 5 consecutive odd numbers is 27. What is the largest number?",
            options = listOf("29", "31", "33", "35"),
            correctIndex = 1,
            explanation = "For consecutive odd/even numbers, average = middle term (3rd = 27). Largest (5th) = 27 + 4 = 31."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Number System",
            question = "The LCM of two numbers is 120 and their HCF is 6. If one number is 24, what is the other?",
            options = listOf("20", "25", "30", "36"),
            correctIndex = 2,
            explanation = "Formula: Product = LCM × HCF ⇒ 24 × N = 120 × 6 ⇒ N = 30."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Algebra",
            question = "If x + 1/x = 5, what is the value of x² + 1/x²?",
            options = listOf("21", "23", "25", "27"),
            correctIndex = 1,
            explanation = "Shortcut: k² − 2 = 5² − 2 = 23."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Algebra",
            question = "If x + 1/x = 4, what is the value of x³ + 1/x³?",
            options = listOf("48", "52", "56", "64"),
            correctIndex = 1,
            explanation = "Shortcut: k³ − 3k = 64 − 12 = 52."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Trigonometry",
            question = "What is the value of sin²30° + cos²30° + tan²45°?",
            options = listOf("1", "1.5", "2", "2.5"),
            correctIndex = 2,
            explanation = "Identity: sin²θ + cos²θ = 1, tan45° = 1 ⇒ 1 + 1 = 2."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Trigonometry",
            question = "If tan θ = 3/4 (θ acute), what is the value of sin θ + cos θ?",
            options = listOf("5/7", "7/5", "4/5", "1"),
            correctIndex = 1,
            explanation = "Pythagorean triplet (3, 4, 5): sin θ = 3/5, cos θ = 4/5 ⇒ sum = 7/5."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Geometry",
            question = "The angles of a triangle are in the ratio 2 : 3 : 4. What is the largest angle?",
            options = listOf("60°", "70°", "80°", "90°"),
            correctIndex = 2,
            explanation = "2+3+4 = 9 parts = 180° ⇒ 1 part = 20° ⇒ largest (4 parts) = 80°."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Mensuration",
            question = "If the radius of a circle is doubled, by what percent does its area increase?",
            options = listOf("100%", "200%", "300%", "400%"),
            correctIndex = 2,
            explanation = "Area ∝ r². Doubling r makes area 4× (increase of 3× = 300%)."
        ),
        ExamQuizItem(
            exam = "SSC Maths • Mensuration",
            question = "What is the ratio of the volume of a cone to a cylinder of the same base radius and height?",
            options = listOf("1 : 2", "1 : 3", "2 : 3", "1 : 4"),
            correctIndex = 1,
            explanation = "Cone = (1/3)πr²h, Cylinder = πr²h ⇒ Ratio = 1 : 3."
        )
    )

    fun builtInPracticeBank(): List<ExamQuizItem> = mathsPracticeBank() + listOf(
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
            question = "In a certain code, CAT is written as 3120. How is DOG written in that code?",
            options = listOf("4157", "4167", "3157", "4158"),
            correctIndex = 0,
            explanation = "Alphabetical positions: D=4, O=15, G=7 ⇒ 4157."
        ),
        // English
        ExamQuizItem(
            exam = "SSC Practice • English",
            question = "Choose the correct synonym of 'METICULOUS':",
            options = listOf("Careless", "Thorough", "Hasty", "Vague"),
            correctIndex = 1,
            explanation = "Meticulous means showing great attention to detail; thorough."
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
            explanation = "'Neither' is singular and takes a singular verb ('was')."
        ),
        // General Awareness & Computer
        ExamQuizItem(
            exam = "SSC Practice • Polity",
            question = "Fundamental Duties were added to the Indian Constitution by which Amendment?",
            options = listOf("42nd Amendment", "44th Amendment", "52nd Amendment", "86th Amendment"),
            correctIndex = 0,
            explanation = "42nd Constitutional Amendment Act, 1976 added Article 51A."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Economy",
            question = "In which year was the Reserve Bank of India (RBI) established?",
            options = listOf("1935", "1947", "1949", "1950"),
            correctIndex = 0,
            explanation = "RBI commenced operations on 1 April 1935 under the RBI Act, 1934."
        ),
        ExamQuizItem(
            exam = "SSC Practice • Computer",
            question = "Which shortcut permanently deletes a file without sending it to the Recycle Bin?",
            options = listOf("Ctrl + Delete", "Shift + Delete", "Alt + Delete", "Ctrl + Shift + X"),
            correctIndex = 1,
            explanation = "Shift + Delete bypasses the Recycle Bin."
        )
    )

    fun loadAllQuestions(): List<ExamQuizItem> {
        val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val rotatedMaths = rotateDaily(mathsPracticeBank(), daySeed)
        val others = builtInPracticeBank().drop(mathsPracticeBank().size)
        val cached = loadCachedOnlineQuestions()
        return rotatedMaths + others + cached
    }

    private fun rotateDaily(items: List<ExamQuizItem>, daySeed: Int): List<ExamQuizItem> {
        if (items.isEmpty()) return items
        val shift = daySeed % items.size
        return items.drop(shift) + items.take(shift)
    }

    fun lastUpdatedDate(): String =
        prefs.getString("last_updated", "Maths-First SSC Bank (20 Quant + 7 Core)")
            ?: "Maths-First SSC Bank (20 Quant + 7 Core)"

    fun needsDailyRefresh(): Boolean {
        val today = todayKey()
        return prefs.getString("last_updated_key", "") != today
    }

    suspend fun fetchFreshQuestions(): Result<List<ExamQuizItem>> = withContext(Dispatchers.IO) {
        runCatching {
            // 19=Mathematics priority + daily rotating GK/Science/Computers/History
            val secondaryCats = listOf(9, 17, 18, 22, 23)
            val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val secondCat = secondaryCats[day % secondaryCats.size]

            val fetched = mutableListOf<ExamQuizItem>()
            for (cat in listOf(19, secondCat)) {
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
                            val category = decodeHtml(obj.optString("category", "Mathematics"))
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
                                    exam = if (cat == 19) "Live Maths • Practice" else "Live GK • ${category.take(18)}",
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
            .putString("last_updated", "Updated $dateLabel • Maths + ${items.size} live Qs")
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
                        exam = obj.optString("exam", "Live Maths"),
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
