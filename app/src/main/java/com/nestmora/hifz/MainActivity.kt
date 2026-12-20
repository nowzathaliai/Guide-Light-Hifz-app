@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.nestmora.hifz

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.core.content.ContextCompat
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URL

data class Surah(val id: Int, val name: String, val arabic: String, val count: Int)
data class Word(val ar: String, val ind: String, val en: String, val ta: String = "")
data class Ayah(val key: String, val num: Int, val ar: String, val ind: String, val en: String, val ta: String, val words: List<Word>)
data class Reciter(val id: Int, val name: String)
data class Stu(val name: String, val last: String, val date: Long, val log: List<String>)

fun today() = System.currentTimeMillis() / 86400000
fun ago(d: Long): String = when (val n = today() - d) { 0L -> "today"; 1L -> "yesterday"; else -> "$n days ago" }

val CHECKS = listOf("Listened", "Learned", "Memorized", "Recent revision", "Old revision")
val FONTS: List<Pair<String, FontFamily>> = listOf(
    "Amiri Quran" to FontFamily(Font(R.font.amiri_quran)),
    "Scheherazade" to FontFamily(Font(R.font.scheherazade_new)),
    "Noto Naskh" to FontFamily(Font(R.font.noto_naskh_arabic)),
    "Nastaliq" to FontFamily(Font(R.font.noto_nastaliq_urdu)))
val THEMES = listOf("Light", "Sepia", "Soft green", "Dark")

// ---------- settings store (all keys start with s_) ----------
class Cfg(private val p: SharedPreferences) {
    private val m = mutableStateMapOf<String, Any>()
    init { p.all.forEach { (k, v) -> if (k.startsWith("s_") && v != null) m[k] = v } }
    fun b(k: String, d: Boolean) = m[k] as? Boolean ?: d
    fun i(k: String, d: Int) = m[k] as? Int ?: d
    fun f(k: String, d: Float) = m[k] as? Float ?: d
    fun s(k: String, d: String) = m[k] as? String ?: d
    fun put(k: String, v: Any) {
        m[k] = v
        val e = p.edit()
        when (v) { is Boolean -> e.putBoolean(k, v); is Int -> e.putInt(k, v); is Float -> e.putFloat(k, v); is String -> e.putString(k, v) }
        e.apply()
    }
}

fun scheme(t: Int) = when (t) {
    1 -> lightColorScheme(primary = Color(0xFF8A5A2B), background = Color(0xFFF4ECD8), surface = Color(0xFFF4ECD8),
        onBackground = Color(0xFF3B2F1E), onSurface = Color(0xFF3B2F1E), surfaceVariant = Color(0xFFEADFC4),
        onSurfaceVariant = Color(0xFF3B2F1E), secondaryContainer = Color(0xFFDCCBA5), onSecondaryContainer = Color(0xFF3B2F1E))
    2 -> lightColorScheme(primary = Color(0xFF3F6B3A), background = Color(0xFFE3EDDC), surface = Color(0xFFE3EDDC),
        onBackground = Color(0xFF22301F), onSurface = Color(0xFF22301F), surfaceVariant = Color(0xFFD3E2CB),
        onSurfaceVariant = Color(0xFF22301F), secondaryContainer = Color(0xFFBFD6B5), onSecondaryContainer = Color(0xFF22301F))
    3 -> darkColorScheme(primary = Color(0xFFA8D5A2), background = Color(0xFF121212), surface = Color(0xFF121212),
        onBackground = Color(0xFFE6E1D6), onSurface = Color(0xFFE6E1D6), surfaceVariant = Color(0xFF1E1E1E),
        onSurfaceVariant = Color(0xFFE6E1D6), secondaryContainer = Color(0xFF33402F), onSecondaryContainer = Color(0xFFE6E1D6))
    else -> lightColorScheme()
}

// ---------- data from Quran.com ----------
object Api {
    private const val B = "https://api.quran.com/api/v4"
    var taName = ""
    var taCache: Map<String, String>? = null

    private suspend fun get(ctx: Context, url: String): JSONObject = withContext(Dispatchers.IO) {
        val dir = File(ctx.filesDir, "cache"); dir.mkdirs()
        val f = File(dir, "c_" + url.hashCode())
        if (f.exists()) return@withContext JSONObject(f.readText())
        val t = URL(url).readText()
        f.writeText(t)
        JSONObject(t)
    }
    private fun clean(s: String): String {
        val t = Regex("<sup[^>]*>.*?</sup>", RegexOption.DOT_MATCHES_ALL).replace(s, "")
        return androidx.core.text.HtmlCompat.fromHtml(t, androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
    }
    // Tamil word meanings from an imported/bundled file: {"surah:ayah:word": "text"} (or {"..": {"text": ".."}})
    fun taWords(ctx: Context): Map<String, String> {
        taCache?.let { return it }
        val m = HashMap<String, String>()
        try {
            val f = File(ctx.filesDir, "wbw_ta.json")
            val txt = if (f.exists()) f.readText() else ctx.assets.open("wbw_ta.json").bufferedReader().readText()
            val j = JSONObject(txt)
            for (k in j.keys()) { val v = j.get(k); m[k] = if (v is JSONObject) v.optString("text") else v.toString() }
        } catch (e: Exception) { }
        taCache = m
        return m
    }
    // Tamil word meanings from the API, used only if it really returns Tamil
    private suspend fun taApi(ctx: Context, id: Int): Map<String, String> = try {
        val v = get(ctx, "$B/verses/by_chapter/$id?language=ta&words=true&per_page=300").getJSONArray("verses")
        val m = HashMap<String, String>()
        for (i in 0 until v.length()) {
            val o = v.getJSONObject(i); val w = o.getJSONArray("words")
            for (j in 0 until w.length()) {
                val x = w.getJSONObject(j); val t = x.optJSONObject("translation")
                if (x.optString("char_type_name") == "word" && t != null && t.optString("language_name").equals("tamil", true))
                    m["${o.getString("verse_key")}:${x.optInt("position")}"] = t.optString("text")
            }
        }
        m
    } catch (e: Exception) { emptyMap() }

    suspend fun surahs(ctx: Context): List<Surah> {
        val a = get(ctx, "$B/chapters?language=en").getJSONArray("chapters")
        return (0 until a.length()).map { val o = a.getJSONObject(it)
            Surah(o.getInt("id"), o.getString("name_simple"), o.getString("name_arabic"), o.getInt("verses_count")) }
    }
    private suspend fun tamilId(ctx: Context): Int? {
        val a = get(ctx, "$B/resources/translations").getJSONArray("translations")
        for (i in 0 until a.length()) { val o = a.getJSONObject(i)
            if (o.optString("language_name").equals("tamil", true)) { taName = o.optString("name"); return o.getInt("id") } }
        return null
    }
    suspend fun ayahs(ctx: Context, id: Int): List<Ayah> {
        val wta = taApi(ctx, id) + taWords(ctx)
        val ta = tamilId(ctx)
        val tr = if (ta != null) "20,$ta" else "20"
        val v = get(ctx, "$B/verses/by_chapter/$id?language=en&words=true&word_fields=text_uthmani,text_indopak&fields=text_uthmani,text_indopak&translations=$tr&per_page=300").getJSONArray("verses")
        return (0 until v.length()).map { i ->
            val o = v.getJSONObject(i)
            var en = ""; var tam = ""
            val t = o.getJSONArray("translations")
            for (j in 0 until t.length()) { val x = t.getJSONObject(j)
                if (x.getInt("resource_id") == 20) en = clean(x.getString("text")) else tam = clean(x.getString("text")) }
            val w = o.getJSONArray("words")
            val words = (0 until w.length()).map { w.getJSONObject(it) }.filter { it.optString("char_type_name") == "word" }
                .map { Word(it.optString("text_uthmani"), it.optString("text_indopak"),
                    it.optJSONObject("translation")?.optString("text") ?: "",
                    wta["${o.getString("verse_key")}:${it.optInt("position")}"] ?: "") }
            Ayah(o.getString("verse_key"), o.getInt("verse_number"), o.getString("text_uthmani"), o.optString("text_indopak"), en, tam, words)
        }
    }
    suspend fun tafsirs(ctx: Context): List<Triple<Int, String, String>> {
        val a = get(ctx, "$B/resources/tafsirs").getJSONArray("tafsirs")
        return (0 until a.length()).map { val o = a.getJSONObject(it)
            Triple(o.getInt("id"), o.optString("language_name").replaceFirstChar { c -> c.uppercase() }, o.optString("name")) }
    }
    suspend fun tafsir(ctx: Context, id: Int, key: String): String {
        val o = get(ctx, "$B/tafsirs/$id/by_ayah/$key")
        return clean(o.getJSONObject("tafsir").optString("text"))
    }
    suspend fun reciters(ctx: Context): List<Reciter> {
        val a = get(ctx, "$B/resources/recitations?language=en").getJSONArray("recitations")
        return (0 until a.length()).map { val o = a.getJSONObject(it)
            val style = o.optString("style").takeIf { x -> x.isNotBlank() && x != "null" }
            Reciter(o.getInt("id"), o.getString("reciter_name") + (style?.let { x -> " ($x)" } ?: "")) }
    }
    suspend fun audio(ctx: Context, id: Int, rec: Int): Map<String, String> {
        val a = get(ctx, "$B/recitations/$rec/by_chapter/$id?per_page=300").getJSONArray("audio_files")
        return (0 until a.length()).associate { val o = a.getJSONObject(it); val u = o.getString("url")
            o.getString("verse_key") to (if (u.startsWith("http")) u else "https://verses.quran.com/$u") }
    }
}

// ---------- students (teacher mode) ----------
fun loadStu(p: SharedPreferences): List<Stu> = try {
    val o = JSONObject(p.getString("students", "{}")!!)
    o.keys().asSequence().map { n ->
        val j = o.getJSONObject(n); val l = j.getJSONArray("log")
        Stu(n, j.getString("last"), j.getLong("date"), (0 until l.length()).map { l.getString(it) })
    }.sortedBy { it.name.lowercase() }.toList()
} catch (e: Exception) { emptyList() }

fun saveStu(p: SharedPreferences, list: List<Stu>) {
    val o = JSONObject()
    list.forEach { o.put(it.name, JSONObject().put("last", it.last).put("date", it.date).put("log", JSONArray(it.log))) }
    p.edit().putString("students", o.toString()).apply()
}
// key = "" adds a student with no verse yet
fun markStu(p: SharedPreferences, list: List<Stu>, name: String, key: String): List<Stu> {
    val n = name.trim(); if (n.isEmpty()) return list
    val old = list.firstOrNull { it.name.equals(n, true) }
    val log = old?.log ?: emptyList()
    val nu = if (key.isEmpty()) Stu(old?.name ?: n, old?.last ?: "", old?.date ?: today(), log)
             else Stu(old?.name ?: n, key, today(), (log + "$key|${today()}").takeLast(50))
    val out = (list.filter { it !== old } + nu).sortedBy { it.name.lowercase() }
    saveStu(p, out); return out
}
fun delStu(p: SharedPreferences, list: List<Stu>, name: String): List<Stu> {
    val out = list.filter { it.name != name }; saveStu(p, out); return out
}

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val prefs = getSharedPreferences("p", 0)
        val cfg = Cfg(prefs)
        setContent {
            MaterialTheme(colorScheme = scheme(cfg.i("s_theme", 1))) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { App(cfg, prefs) }
            }
        }
    }
}

@Composable
fun App(cfg: Cfg, prefs: SharedPreferences) {
    val ctx = LocalContext.current
    val view = LocalView.current
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var reciters by remember { mutableStateOf<List<Reciter>>(emptyList()) }
    var students by remember { mutableStateOf(loadStu(prefs)) }
    var tafsirs by remember { mutableStateOf<List<Triple<Int, String, String>>>(emptyList()) }
    var open by remember { mutableStateOf<Surah?>(null) }
    var tab by remember { mutableStateOf(0) }
    var settings by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var addDlg by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var delTarget by remember { mutableStateOf<String?>(null) }
    val teacher = cfg.b("s_teacher", false)
    val keepOn = cfg.b("s_keepOn", false)
    SideEffect { view.keepScreenOn = keepOn }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            val t = ctx.contentResolver.openInputStream(uri)!!.bufferedReader().readText()
            JSONObject(t) // validate
            File(ctx.filesDir, "wbw_ta.json").writeText(t)
            Api.taCache = null
            Toast.makeText(ctx, "Tamil word file imported. Reopen the surah.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) { Toast.makeText(ctx, "Invalid JSON file", Toast.LENGTH_LONG).show() }
    }
    LaunchedEffect(Unit) {
        try { surahs = Api.surahs(ctx) } catch (e: Exception) { err = "Network error: ${e.message}" }
        reciters = try { Api.reciters(ctx) } catch (e: Exception) { emptyList() }
        tafsirs = try { Api.tafsirs(ctx) } catch (e: Exception) { emptyList() }
        if (cfg.i("s_tafsir", 0) == 0) {
            val d = tafsirs.firstOrNull { it.second == "English" && it.third.contains("Ibn Kathir", true) }
                ?: tafsirs.firstOrNull { it.second == "English" } ?: tafsirs.firstOrNull()
            if (d != null) cfg.put("s_tafsir", d.first)
        }
    }
    BackHandler(open != null || settings) { if (settings) settings = false else open = null }
    if (settings) { SettingsScreen(cfg, reciters, surahs, tafsirs, { picker.launch(arrayOf("*/*")) }) { settings = false }; return }
    open?.let { s ->
        key(s.id) {
            AyahScreen(s, cfg, prefs, reciters, students, { n, k -> students = markStu(prefs, students, n, k) },
                { d -> open = surahs.firstOrNull { it.id == s.id + d } ?: open }, { settings = true }) { open = null }
        }
        return
    }

    val t = if (!teacher && tab == 2) 0 else tab
    Column(Modifier.statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TabRow(t, Modifier.weight(1f)) {
                Tab(t == 0, { tab = 0 }, text = { Text("Surahs") })
                Tab(t == 1, { tab = 1 }, text = { Text("Today") })
                if (teacher) Tab(t == 2, { tab = 2 }, text = { Text("Students") })
            }
            TextButton({ settings = true }) { Text("Settings") }
        }
        err?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
        when (t) {
            0 -> LazyColumn { items(surahs) { s ->
                ListItem(
                    headlineContent = { Text("${s.id}. ${s.name}") },
                    supportingContent = { Text("${s.count} ayahs") },
                    trailingContent = { Text(s.arabic, fontSize = 22.sp) },
                    modifier = Modifier.clickable { open = s })
                HorizontalDivider()
            } }
            1 -> {
                val revDays = cfg.i("s_revDays", 3)
                val due = remember(tab, open, settings) {
                    prefs.all.filter { it.key.startsWith("c_") && (((it.value as Int) shr 2) and 1) == 1 }
                        .map { it.key.removePrefix("c_") }
                        .filter { today() - prefs.getLong("rev_$it", 0) >= revDays }
                        .sortedBy { it.substringBefore(":").toInt() * 1000 + it.substringAfter(":").toInt() }
                }
                Text("Memorized ayahs not revised for $revDays+ days: ${due.size}", Modifier.padding(16.dp))
                LazyColumn { items(due) { k ->
                    val r = prefs.getLong("rev_$k", 0)
                    ListItem(headlineContent = { Text("Revise $k") },
                        supportingContent = { Text(if (r == 0L) "never revised" else "last revised ${ago(r)}") },
                        modifier = Modifier.clickable { open = surahs.firstOrNull { it.id == k.substringBefore(":").toInt() } })
                    HorizontalDivider()
                } }
            }
            else -> {
                Row(Modifier.padding(12.dp)) { Button({ newName = ""; addDlg = true }) { Text("+ Add student") } }
                if (students.isEmpty()) Text("No students yet. You can also mark a verse inside any surah.", Modifier.padding(16.dp))
                LazyColumn { items(students) { st ->
                    val sn = surahs.firstOrNull { it.id == st.last.substringBefore(":").toIntOrNull() }?.name ?: ""
                    ListItem(
                        headlineContent = { Text(st.name) },
                        supportingContent = { Text(if (st.last.isEmpty()) "No verse marked yet"
                            else "Last memorized: ${st.last} $sn · ${ago(st.date)}\nHistory: " + st.log.takeLast(3).reversed().joinToString("  ") { it.substringBefore("|") }) },
                        trailingContent = { TextButton({ delTarget = st.name }) { Text("Remove") } },
                        modifier = Modifier.clickable { if (st.last.isNotEmpty()) open = surahs.firstOrNull { it.id == st.last.substringBefore(":").toInt() } })
                    HorizontalDivider()
                } }
            }
        }
    }
    if (addDlg) AlertDialog(onDismissRequest = { addDlg = false },
        title = { Text("Add student") },
        text = { OutlinedTextField(newName, { newName = it }, label = { Text("Student name") }, singleLine = true) },
        confirmButton = { TextButton({ students = markStu(prefs, students, newName, ""); addDlg = false }) { Text("Save") } },
        dismissButton = { TextButton({ addDlg = false }) { Text("Cancel") } })
    delTarget?.let { n -> AlertDialog(onDismissRequest = { delTarget = null },
        title = { Text("Remove $n?") }, text = { Text("Their saved verses will be deleted.") },
        confirmButton = { TextButton({ students = delStu(prefs, students, n); delTarget = null }) { Text("Remove") } },
        dismissButton = { TextButton({ delTarget = null }) { Text("Cancel") } }) }
}


fun norm(s: String): String {
    val sb = StringBuilder()
    for (c in s) {
        val k = c.code
        if (k in 0x064B..0x065F || k == 0x0670 || k in 0x06D6..0x06ED || k == 0x0640) continue
        when (c) {
            'ا', 'أ', 'إ', 'آ', 'ٱ' -> {}
            'ى', 'ئ' -> sb.append('ي')
            'ؤ' -> sb.append('و')
            'ة' -> sb.append('ه')
            else -> sb.append(c)
        }
    }
    return sb.toString()
}
fun lev(a: String, b: String): Int {
    val d = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = d[0]; d[0] = i
        for (j in 1..b.length) { val t = d[j]; d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + (if (a[i - 1] == b[j - 1]) 0 else 1)); prev = t }
    }
    return d[b.length]
}
fun sim(a: String, b: String): Boolean {
    if (a == b) return true
    if (a.isEmpty() || b.isEmpty()) return false
    val m = maxOf(a.length, b.length)
    return lev(a, b) <= (m / 4).coerceAtLeast(if (m >= 3) 1 else 0)
}
fun arabicNum(n: Int): String = n.toString().map { ('٠'.code + (it - '0')).toChar() }.joinToString("")

// Microphone listener that restarts itself until stop() is called
class Recog(private val ctx: Context, private val onText: (String, Boolean) -> Unit, private val onMsg: (String) -> Unit) {
    private var sr: SpeechRecognizer? = null
    private var on = false
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }
    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { onMsg("Speech recognition is not available on this phone."); return }
        on = true; listen()
    }
    private fun again(ms: Long) { if (on) h.postDelayed({ listen() }, ms) }
    private fun listen() {
        if (!on) return
        sr?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { onMsg("Listening... recite") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) {
                when (e) {
                    9 -> { on = false; onMsg("Microphone permission is needed.") }
                    2, 4 -> { onMsg("Arabic recognition needs internet."); again(1500) }
                    else -> again(300)
                }
            }
            override fun onResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { onText(it, true) }
                again(200)
            }
            override fun onPartialResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { if (it.isNotBlank()) onText(it, false) }
            }
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        sr = r
        r.startListening(intent)
    }
    fun stop() { on = false; h.removeCallbacksAndMessages(null); sr?.destroy(); sr = null }
}

@Composable
fun Pill(label: String, onClick: () -> Unit, enabled: Boolean = true, strong: Boolean = false, selected: Boolean = false) {
    val on = strong || selected
    val bg = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(bg.copy(alpha = if (enabled) 1f else 0.35f))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) { Text(label, fontSize = 13.sp, maxLines = 1, color = fg) }
}

@Composable
fun SizeRow(label: String, v: Float, lo: Float, hi: Float, set: (Float) -> Unit) =
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label ${v.toInt()}", Modifier.width(130.dp), fontSize = 13.sp)
        Pill("-", { set((v - 2f).coerceAtLeast(lo)) }); Pill("+", { set((v + 2f).coerceAtMost(hi)) })
    }

@Composable
fun ToolItem(cfg: Cfg, k: String, label: String, d: Boolean) {
    val on = cfg.b(k, d)
    DropdownMenuItem({ Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(on, null); Spacer(Modifier.width(6.dp)); Text(label) } },
        { cfg.put(k, !on) })
}

@Composable
fun AyahScreen(s: Surah, cfg: Cfg, prefs: SharedPreferences, reciters: List<Reciter>, students: List<Stu>,
               onMark: (String, String) -> Unit, onNav: (Int) -> Unit, onSettings: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var ayahs by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var audio by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var err by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var markFor by remember { mutableStateOf<String?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var tafKey by remember { mutableStateOf<String?>(null) }
    var verseSel by remember { mutableStateOf<String?>(null) }
    var wordSel by remember { mutableStateOf<String?>(null) }
    val marks = remember { mutableStateMapOf<String, Int>() }
    val revs = remember { mutableStateMapOf<String, Long>() }
    val mp = remember { MediaPlayer() }
    DisposableEffect(Unit) { onDispose { mp.release() } }

    val recId = cfg.i("s_rec", 7)
    val repeat = cfg.i("s_repeat", 3)
    val script = cfg.s("s_script", "Uthmani")
    val family = FONTS[cfg.i("s_font2", 0).coerceIn(0, FONTS.size - 1)].second
    val arSize = cfg.f("s_ar", 26f)
    val trSize = cfg.f("s_tr", 14f)
    val showEn = cfg.b("s_en", true); val showTa = cfg.b("s_ta", true)
    val wbw = cfg.b("s_wbw", false); val wbwTa = cfg.b("s_wbwTa", false)
    val hide = cfg.b("s_hide", false); val showNum = cfg.b("s_num", true)
    val showAudio = cfg.b("s_audio", true); val showCheck = cfg.b("s_check", true)
    val showTaf = cfg.b("s_taf", true)
    val teacher = cfg.b("s_teacher", false)
    val view = cfg.s("s_view", "memorize")
    val paged = view == "page" || (view == "memorize" && cfg.b("s_memPage", true))

    LaunchedEffect(s.id, recId) {
        try {
            if (ayahs.isEmpty()) ayahs = Api.ayahs(ctx, s.id)
            audio = try { Api.audio(ctx, s.id, recId) } catch (e: Exception) { emptyMap() }
            ayahs.forEach { a ->
                marks[a.key] = prefs.getInt("c_${a.key}", 0)
                prefs.getLong("rev_${a.key}", 0).let { if (it > 0) revs[a.key] = it }
            }
        } catch (e: Exception) { err = "Network error: ${e.message}" }
    }

    // ----- pages -----
    val lines = cfg.i("s_lines", 15)
    val pages = remember(ayahs, lines) {
        val budget = lines * 8.5
        val out = ArrayList<List<Ayah>>(); var curP = ArrayList<Ayah>(); var w = 0
        for (a in ayahs) {
            val n = a.words.size.coerceAtLeast(1)
            if (curP.isNotEmpty() && w + n > budget) { out.add(curP); curP = ArrayList(); w = 0 }
            curP.add(a); w += n
        }
        if (curP.isNotEmpty()) out.add(curP)
        out
    }
    var pg by remember(s.id) { mutableStateOf(prefs.getInt("pg_${s.id}", 0)) }
    val pgi = pg.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val shownAyahs = if (paged && pages.isNotEmpty()) pages[pgi] else ayahs
    val shownRef by rememberUpdatedState(shownAyahs)
    val listState = rememberLazyListState()
    fun goPage(n: Int) { pg = n.coerceIn(0, (pages.size - 1).coerceAtLeast(0)); prefs.edit().putInt("pg_${s.id}", pg).apply() }

    // ----- audio player -----
    var cur by remember { mutableStateOf<String?>(null) }
    var st by remember { mutableStateOf(0) } // 0 idle, 1 playing, 2 paused, 3 loading
    var pass by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    var dlCount by remember { mutableStateOf(0) }
    var dlBusy by remember { mutableStateOf(false) }
    var dlMsg by remember { mutableStateOf("") }
    var dlJob by remember { mutableStateOf<Job?>(null) }
    fun localFile(key: String) = File(ctx.filesDir, "audio/$recId/${key.replace(':', '_')}.mp3")
    fun refreshDl() { dlCount = ayahs.count { localFile(it.key).exists() } }
    LaunchedEffect(ayahs, recId) { refreshDl() }
    fun start(key: String) {
        val lf = localFile(key)
        val src = if (lf.exists()) lf.absolutePath else audio[key]
        if (src == null) { Toast.makeText(ctx, "Audio not available. Connect to internet or download it.", Toast.LENGTH_SHORT).show(); return }
        cur = key; pass = 0; st = 3
        try {
            mp.reset(); mp.setDataSource(src)
            mp.setOnPreparedListener { it.start(); st = 1 }
            mp.setOnCompletionListener {
                pass++
                if (pass < cfg.i("s_repeat", 3)) { it.seekTo(0); it.start() }
                else {
                    st = 0; pass = 0
                    if (cfg.s("s_view", "memorize") != "memorize") { // reading views continue to the next verse
                        val l = shownRef; val i = l.indexOfFirst { a -> a.key == key }
                        if (i >= 0 && i + 1 < l.size) start(l[i + 1].key)
                    }
                }
            }
            mp.setOnErrorListener { _, _, _ -> st = 0; true }
            mp.prepareAsync()
        } catch (e: Exception) { st = 0 }
    }
    fun playBtn() {
        if (st == 2) { mp.start(); st = 1; return }
        if (st == 0) {
            val k = cur?.takeIf { c -> shownAyahs.any { it.key == c } } ?: shownAyahs.firstOrNull()?.key
            if (k != null) start(k)
        }
    }
    fun pauseBtn() { if (st == 1) { mp.pause(); st = 2 } }
    fun stopBtn() { try { mp.reset() } catch (e: Exception) { }; st = 0; pass = 0 }
    fun download() {
        if (audio.isEmpty()) { Toast.makeText(ctx, "Audio list not loaded. Connect to internet.", Toast.LENGTH_SHORT).show(); return }
        dlBusy = true
        dlJob = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    var n = 0
                    for ((k, u) in audio) {
                        ensureActive()
                        val f = localFile(k); f.parentFile?.mkdirs()
                        if (!f.exists()) {
                            val tmp = File(f.path + ".tmp")
                            URL(u).openStream().use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                            tmp.renameTo(f)
                        }
                        n++; dlMsg = "Downloading audio $n/${audio.size}"
                    }
                }
            } catch (e: CancellationException) {
            } catch (e: Exception) { Toast.makeText(ctx, "Download stopped. Check internet.", Toast.LENGTH_SHORT).show() }
            dlBusy = false; refreshDl()
        }
    }

    // ----- recitation check (microphone) -----
    var reciteOn by remember { mutableStateOf(false) }
    var rMsg by remember { mutableStateOf("") }
    var rIdx by remember { mutableStateOf(0) }
    var procd by remember { mutableStateOf(0) }
    val wst = remember { mutableStateMapOf<String, List<Int>>() } // 0 waiting, 1 correct, 2 wrong
    val tone = remember { android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 90) }
    DisposableEffect(Unit) { onDispose { tone.release() } }
    fun onSpeech(text: String, final: Boolean) {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val limit = if (final) words.size else words.size - 1
        while (procd < limit) {
            val a = shownRef.getOrNull(rIdx) ?: break
            val exp = a.words.map { norm(it.ar) }
            val stt = (wst[a.key] ?: List(exp.size) { 0 }).toMutableList()
            val p = stt.indexOfFirst { it != 1 }
            if (p < 0) { rIdx++; continue }
            val w = norm(words[procd])
            val two = if (procd + 1 < limit) w + norm(words[procd + 1]) else null
            if (sim(w, exp[p])) { stt[p] = 1; procd++ }
            else if (two != null && sim(two, exp[p])) { stt[p] = 1; procd += 2 }
            else { stt[p] = 2; procd++; try { tone.startTone(android.media.ToneGenerator.TONE_PROP_NACK, 200) } catch (e: Exception) { } }
            wst[a.key] = stt
            if (stt.all { it == 1 }) {
                rIdx++
                if (rIdx >= shownRef.size) { reciteOn = false; rMsg = "Page complete" }
            }
        }
        if (final) procd = 0
    }
    val recog = remember { Recog(ctx, { t, f -> onSpeech(t, f) }, { m -> rMsg = m }) }
    DisposableEffect(Unit) { onDispose { recog.stop() } }
    LaunchedEffect(reciteOn) { if (reciteOn) recog.start() else recog.stop() }
    fun startRecite() { stopBtn(); wst.clear(); rIdx = 0; procd = 0; rMsg = "Starting..."; reciteOn = true }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { startRecite() } else { rMsg = "Microphone permission is needed." } }
    fun toggleRecite() {
        if (reciteOn) { reciteOn = false; rMsg = "" }
        else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecite()
        else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    LaunchedEffect(pgi, view) { reciteOn = false; wst.clear(); listState.scrollToItem(0) }
    LaunchedEffect(rIdx, reciteOn) { if (reciteOn && view == "memorize" && rIdx < shownAyahs.size) listState.animateScrollToItem(rIdx) }

    // ----- previous / next -----
    val canPrev = if (paged) !(pgi == 0 && s.id == 1) else s.id > 1
    val canNext = if (paged) !(pgi >= pages.size - 1 && s.id == 114) else s.id < 114
    fun prevBtn() {
        stopBtn()
        if (paged && pgi > 0) goPage(pgi - 1)
        else if (s.id > 1) { if (paged) prefs.edit().putInt("pg_${s.id - 1}", 9999).apply(); onNav(-1) }
    }
    fun nextBtn() {
        stopBtn()
        if (paged && pgi < pages.size - 1) goPage(pgi + 1)
        else if (s.id < 114) { if (paged) prefs.edit().putInt("pg_${s.id + 1}", 0).apply(); onNav(1) }
    }
    fun toggle(key: String, i: Int) {
        val nu = (marks[key] ?: 0) xor (1 shl i)
        marks[key] = nu
        val e = prefs.edit().putInt("c_$key", nu)
        if (i >= 2 && ((nu shr i) and 1) == 1) { e.putLong("rev_$key", today()); revs[key] = today() }
        e.apply()
    }
    val done = ayahs.count { (((marks[it.key] ?: 0) shr 2) and 1) == 1 }
    val curNum = cur?.substringAfter(":")?.toIntOrNull() ?: shownAyahs.firstOrNull()?.num ?: 1

    Column(Modifier.statusBarsPadding()) {
        // top bar 1: sura number, name, current verse / total
        Surface(tonalElevation = 2.dp) {
            Text("< ${s.id}, ${s.name}  ($curNum / ${s.count})", Modifier.fillMaxWidth().clickable { onBack() }.padding(12.dp),
                style = MaterialTheme.typography.titleMedium)
        }
        // top bar 2: views, options, settings
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("Memorize", { cfg.put("s_view", "memorize") }, selected = view == "memorize")
            Pill("Page", { cfg.put("s_view", "page") }, selected = view == "page")
            Pill("Scroll", { cfg.put("s_view", "scroll") }, selected = view == "scroll")
            Box {
                Pill("Options", { menu = true })
                DropdownMenu(menu, { menu = false }) {
                    SizeRow("Arabic size", arSize, 18f, 48f) { cfg.put("s_ar", it) }
                    if (view == "memorize") SizeRow("Translation size", trSize, 11f, 24f) { cfg.put("s_tr", it) }
                    HorizontalDivider()
                    ToolItem(cfg, "s_en", "English translation", true)
                    ToolItem(cfg, "s_ta", "Tamil translation", true)
                    if (view == "memorize") {
                        ToolItem(cfg, "s_wbw", "Word by word: English", false)
                        ToolItem(cfg, "s_wbwTa", "Word by word: Tamil", false)
                        ToolItem(cfg, "s_hide", "Hide Arabic (test yourself)", false)
                        ToolItem(cfg, "s_num", "Verse number", true)
                        ToolItem(cfg, "s_audio", "Play this ayah button", true)
                        ToolItem(cfg, "s_check", "Checklist", true)
                        ToolItem(cfg, "s_taf", "Tafsir button", true)
                        ToolItem(cfg, "s_tn", "Translator names", true)
                    }
                }
            }
            Pill("Settings", onSettings)
        }
        err?.let { Text(it, Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.error) }
        if (ayahs.isEmpty() && err == null) CircularProgressIndicator(Modifier.padding(24.dp))

        if (view == "memorize") {
            Column(Modifier.padding(horizontal = 12.dp)) {
                if (cfg.b("s_tn", true)) Text("Translations: EN Sahih International" + (if (Api.taName.isNotEmpty()) " · TA ${Api.taName}" else ""), fontSize = 11.sp)
                Text(if (memorizedAll(ayahs, marks)) "Memorized - complete" else "Memorized $done/${ayahs.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                if (ayahs.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (dlBusy) dlMsg else if (dlCount == ayahs.size) "Audio saved offline" else "Audio offline: $dlCount/${ayahs.size}",
                        Modifier.weight(1f), fontSize = 12.sp)
                    if (dlBusy) TextButton({ dlJob?.cancel() }) { Text("Cancel") }
                    else {
                        if (dlCount < ayahs.size) TextButton({ download() }) { Text("Download audio") }
                        if (dlCount > 0) TextButton({ ayahs.forEach { localFile(it.key).delete() }; refreshDl() }) { Text("Delete") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(if (reciteOn) "Stop recite check" else "Recite check (mic)", { toggleRecite() }, strong = reciteOn)
                    Text(rMsg, fontSize = 11.sp)
                }
            }
            LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                items(shownAyahs, key = { it.key }) { a ->
                    var shown by remember(hide) { mutableStateOf(!hide) }
                    val mark = marks[a.key] ?: 0
                    val pins = students.filter { it.last == a.key }.joinToString { it.name }
                    val ws = wst[a.key]
                    val isCur = reciteOn && shownAyahs.getOrNull(rIdx)?.key == a.key
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor =
                        if (isCur) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(12.dp)) {
                            if (showNum) Text(a.key + (revs[a.key]?.let { "   · revised ${ago(it)}" } ?: ""), fontSize = 12.sp)
                            if (pins.isNotEmpty()) Text("Last verse of: $pins", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            if (reciteOn || ws != null) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        a.words.forEachIndexed { wi, w ->
                                            val x = ws?.getOrNull(wi) ?: 0
                                            Text(if (x == 0) "...." else (if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar),
                                                fontSize = (arSize * 0.9f).sp, fontFamily = family,
                                                color = when (x) { 1 -> Color(0xFF2E7D32); 2 -> Color(0xFFC62828); else -> LocalContentColor.current })
                                        }
                                    }
                                }
                            } else if ((wbw || wbwTa) && shown) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        a.words.forEach { w -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar, fontSize = (arSize * 0.9f).sp, fontFamily = family)
                                            if (wbw && w.en.isNotEmpty()) Text(w.en, fontSize = (trSize * 0.8f).sp)
                                            if (wbwTa) Text(w.ta.ifEmpty { "–" }, fontSize = (trSize * 0.8f).sp)
                                        } }
                                    }
                                }
                                if (wbwTa && a.words.all { it.ta.isEmpty() })
                                    Text("Tamil word data not found. Settings → Import Tamil word file.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            } else Text(if (shown) (if (script == "Indo-Pak" && a.ind.isNotEmpty()) a.ind else a.ar) else "Tap to reveal",
                                fontSize = arSize.sp, lineHeight = (arSize * (if (script == "Indo-Pak") 2.4f else 1.7f)).sp, fontFamily = family,
                                textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().clickable { shown = !shown })
                            Spacer(Modifier.height(6.dp))
                            if (showEn) Text(a.en, fontSize = trSize.sp)
                            if (showTa) Text(a.ta.ifEmpty { "(Tamil translation not available)" }, fontSize = trSize.sp)
                            Row {
                                if (showAudio) TextButton({ start(a.key) }) { Text("Play this ayah") }
                                if (showTaf) TextButton({ tafKey = a.key }) { Text("Tafsir") }
                            }
                            if (showCheck) FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                CHECKS.forEachIndexed { i, label ->
                                    Row(Modifier.clickable { toggle(a.key, i) }.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(((mark shr i) and 1) == 1, { toggle(a.key, i) }); Text(label, fontSize = 12.sp)
                                    }
                                }
                            }
                            if (teacher) TextButton({ nameInput = ""; markFor = a.key }) { Text("Mark as student's last verse") }
                        }
                    }
                }
            }
        } else {
            // Page view / Scroll view: continuous Arabic like a printed mushaf
            val hl = MaterialTheme.colorScheme.secondaryContainer
            val pri = MaterialTheme.colorScheme.primary
            val text = remember(shownAyahs, script, cur, st, hl, pri) {
                buildAnnotatedString {
                    shownAyahs.forEach { a ->
                        val begin = length
                        if (a.words.isEmpty()) append(a.ar + " ")
                        a.words.forEachIndexed { wi, w ->
                            pushStringAnnotation("w", "${a.key}|$wi")
                            append((if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar) + " ")
                            pop()
                        }
                        pushStringAnnotation("v", a.key)
                        withStyle(SpanStyle(color = pri, fontWeight = FontWeight.Bold)) { append("(" + arabicNum(a.num) + ")") }
                        pop()
                        append(" ")
                        if (a.key == cur && st != 0) addStyle(SpanStyle(background = hl), begin, length)
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp)) {
                ClickableText(text, Modifier.fillMaxWidth(),
                    style = TextStyle(fontFamily = family, fontSize = arSize.sp,
                        lineHeight = (arSize * (if (script == "Indo-Pak") 2.4f else 1.8f)).sp,
                        textAlign = TextAlign.Justify, textDirection = TextDirection.Rtl, color = LocalContentColor.current),
                    onClick = { off ->
                        val v = text.getStringAnnotations("v", off, off).firstOrNull()
                        if (v != null) verseSel = v.item
                        else text.getStringAnnotations("w", off, off).firstOrNull()?.let { wordSel = it.item }
                    })
                if (paged && pages.isNotEmpty()) Text("Page ${pgi + 1} / ${pages.size}", Modifier.fillMaxWidth(), fontSize = 12.sp, textAlign = TextAlign.Center)
                Text("Tap a verse number for translation and tafsir. Tap a word for its meaning.", Modifier.fillMaxWidth(), fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }

        // bottom bar: previous | play pause stop | repeat - + | next
        Surface(Modifier.fillMaxWidth(), tonalElevation = 3.dp) {
            Column(Modifier.padding(horizontal = 6.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text((if (paged && pages.isNotEmpty()) "Page ${pgi + 1}/${pages.size}   " else "") + "Ayah ${cur ?: "-"}: " +
                    when (st) { 1 -> "playing ${pass + 1}/$repeat"; 2 -> "paused"; 3 -> "loading..."; else -> "stopped" }, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Pill("<", { prevBtn() }, enabled = canPrev)
                    Pill("Play", { playBtn() }, strong = true)
                    Pill("Pause", { pauseBtn() })
                    Pill("Stop", { stopBtn() })
                    Pill("-", { cfg.put("s_repeat", (repeat - 1).coerceAtLeast(1)) })
                    Text("${repeat}x", fontSize = 13.sp)
                    Pill("+", { cfg.put("s_repeat", (repeat + 1).coerceAtMost(100)) })
                    Pill(">", { nextBtn() }, enabled = canNext)
                }
            }
        }
    }

    // ----- popups -----
    verseSel?.let { k ->
        val a = ayahs.firstOrNull { it.key == k }
        if (a != null) AlertDialog(onDismissRequest = { verseSel = null }, title = { Text("Verse $k") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(if (script == "Indo-Pak" && a.ind.isNotEmpty()) a.ind else a.ar, Modifier.fillMaxWidth(), fontSize = (arSize * 0.9f).sp,
                    fontFamily = family, textAlign = TextAlign.End)
                Spacer(Modifier.height(8.dp))
                if (showEn || !showTa) Text(a.en, fontSize = trSize.sp)
                if (showTa) Text(a.ta.ifEmpty { "(Tamil translation not available)" }, fontSize = trSize.sp)
            } },
            confirmButton = { TextButton({ tafKey = k; verseSel = null }) { Text("Tafsir") } },
            dismissButton = { TextButton({ verseSel = null }) { Text("Close") } })
    }
    wordSel?.let { sel ->
        val (k, wi) = sel.split("|")
        val w = ayahs.firstOrNull { it.key == k }?.words?.getOrNull(wi.toInt())
        if (w != null) AlertDialog(onDismissRequest = { wordSel = null }, title = { Text("Word ${wi.toInt() + 1} of verse $k") },
            text = { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar, fontSize = (arSize * 1.2f).sp, fontFamily = family)
                Spacer(Modifier.height(8.dp))
                Text("English: " + w.en.ifEmpty { "not available" })
                Text("Tamil: " + w.ta.ifEmpty { "not available (import the Tamil word file in Settings)" })
            } },
            confirmButton = { TextButton({ wordSel = null }) { Text("Close") } })
    }
    tafKey?.let { k ->
        val tid = cfg.i("s_tafsir", 0)
        var txt by remember(k, tid) { mutableStateOf("Loading...") }
        LaunchedEffect(k, tid) {
            txt = if (tid == 0) "Choose a tafsir in Settings."
            else try { Api.tafsir(ctx, tid, k).ifBlank { "No text for this verse in the selected tafsir." } }
            catch (e: Exception) { "Could not load. Connect to the internet once; it is saved afterwards." }
        }
        AlertDialog(onDismissRequest = { tafKey = null }, title = { Text("Tafsir $k") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { Text(txt, fontSize = trSize.sp) } },
            confirmButton = { TextButton({ tafKey = null }) { Text("Close") } })
    }
    markFor?.let { key ->
        AlertDialog(onDismissRequest = { markFor = null },
            title = { Text("Last memorized verse: $key") },
            text = { Column {
                OutlinedTextField(nameInput, { nameInput = it }, label = { Text("Student name") }, singleLine = true)
                if (students.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.forEach { st2 -> AssistChip({ nameInput = st2.name }, { Text(st2.name) }) } }
            } },
            confirmButton = { TextButton({ if (nameInput.isNotBlank()) { onMark(nameInput, key); markFor = null } }) { Text("Save") } },
            dismissButton = { TextButton({ markFor = null }) { Text("Cancel") } })
    }
}

fun memorizedAll(ayahs: List<Ayah>, marks: Map<String, Int>) =
    ayahs.isNotEmpty() && ayahs.all { (((marks[it.key] ?: 0) shr 2) and 1) == 1 }

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f)); Switch(checked, onChange) }

@Composable
fun Head(t: String) = Text(t, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

@Composable
fun SettingsScreen(cfg: Cfg, reciters: List<Reciter>, surahs: List<Surah>, tafsirs: List<Triple<Int, String, String>>, onImport: () -> Unit, onBack: () -> Unit) {
    var rm by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var prog by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    val ar = cfg.f("s_ar", 26f); val tr = cfg.f("s_tr", 14f)
    val script = cfg.s("s_script", "Uthmani")
    Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack) { Text("Back") }; Text("Settings", style = MaterialTheme.typography.titleLarge) }

        Head("Theme (eye comfort)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            THEMES.forEachIndexed { i, n -> FilterChip(cfg.i("s_theme", 1) == i, { cfg.put("s_theme", i) }, { Text(n) }) } }

        Head("Arabic text size: ${ar.toInt()}")
        Slider(ar, { cfg.put("s_ar", it) }, valueRange = 18f..48f)
        Head("Translation text size: ${tr.toInt()}")
        Slider(tr, { cfg.put("s_tr", it) }, valueRange = 11f..24f)
        Text("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", Modifier.fillMaxWidth(), fontSize = ar.sp,
            fontFamily = FONTS[cfg.i("s_font2", 0).coerceIn(0, FONTS.size - 1)].second, textAlign = TextAlign.Center)
        Text("In the name of Allah, the Most Gracious, the Most Merciful", fontSize = tr.sp)

        Head("Script")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Uthmani", "Indo-Pak").forEach { n -> FilterChip(script == n, {
                cfg.put("s_script", n)
                if (n == "Indo-Pak") cfg.put("s_font2", 3) else if (cfg.i("s_font2", 0) == 3) cfg.put("s_font2", 0) }, { Text(n) }) } }
        Head("Arabic font (fonts are inside the app, no download needed)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FONTS.forEachIndexed { i, f -> FilterChip(cfg.i("s_font2", 0) == i, { cfg.put("s_font2", i) }, { Text(f.first) }) } }

        Head("Reciter")
        Box {
            OutlinedButton({ rm = true }) { Text(reciters.firstOrNull { it.id == cfg.i("s_rec", 7) }?.name ?: "Reciter #${cfg.i("s_rec", 7)}", maxLines = 1) }
            DropdownMenu(rm, { rm = false }) { reciters.forEach { r ->
                DropdownMenuItem({ Text(r.name) }, { cfg.put("s_rec", r.id); rm = false }) } }
        }
        Head("Audio repeat: ×${cfg.i("s_repeat", 3)}")
        Slider(cfg.i("s_repeat", 3).coerceIn(1, 10).toFloat(), { cfg.put("s_repeat", it.toInt()) }, valueRange = 1f..10f, steps = 8)

        Head("Revise memorized ayahs every")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3, 5, 7, 14).forEach { d -> FilterChip(cfg.i("s_revDays", 3) == d, { cfg.put("s_revDays", d) }, { Text("$d d") }) } }

        SwitchRow("Keep screen on", cfg.b("s_keepOn", false)) { cfg.put("s_keepOn", it) }
        SwitchRow("Teacher mode (students tab, mark last verse)", cfg.b("s_teacher", false)) { cfg.put("s_teacher", it) }
        SwitchRow("Show translator names", cfg.b("s_tn", true)) { cfg.put("s_tn", it) }
        Text("Choose which items show on the surah screen from the Tools menu at the top of each surah.", fontSize = 12.sp)

        Head("Start in")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("memorize" to "Memorize view", "page" to "Page view", "scroll" to "Scroll view").forEach { (k, n) ->
                FilterChip(cfg.s("s_view", "memorize") == k, { cfg.put("s_view", k) }, { Text(n) }) } }
        SwitchRow("Memorize view shows one page at a time", cfg.b("s_memPage", true)) { cfg.put("s_memPage", it) }
        Head("Lines per page: ${cfg.i("s_lines", 15)}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 8, 10, 15, 20, 30).forEach { n -> FilterChip(cfg.i("s_lines", 15) == n, { cfg.put("s_lines", n) }, { Text("$n") }) } }
        Text("Pages are built from whole verses at about 8 to 9 words per line, so they are close to, but not identical with, the printed mushaf pages.", fontSize = 12.sp)

        Head("Tafsir")
        var tm by remember { mutableStateOf(false) }
        Box {
            OutlinedButton({ tm = true }) { Text(tafsirs.firstOrNull { it.first == cfg.i("s_tafsir", 0) }?.let { "${it.second} - ${it.third}" } ?: "Choose tafsir", maxLines = 1) }
            DropdownMenu(tm, { tm = false }) { tafsirs.sortedBy { it.second }.forEach { t ->
                DropdownMenuItem({ Text("${t.second} - ${t.third}") }, { cfg.put("s_tafsir", t.first); tm = false }) } }
        }
        Text("Tap Tafsir under any verse. A tafsir is saved on the phone after you open it once.", fontSize = 12.sp)

        Head("Offline Quran")
        Text("Saves all 114 surahs (Arabic, translations, word meanings) on this phone so the app works without internet. Audio is downloaded per surah, for the selected reciter, inside each surah.", fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ job = scope.launch {
                try {
                    surahs.forEachIndexed { i, sr -> prog = "Downloading ${i + 1}/${surahs.size}: ${sr.name}"; Api.ayahs(ctx, sr.id) }
                    prog = "Done. All text is saved for offline use."
                } catch (e: CancellationException) { prog = "Cancelled"
                } catch (e: Exception) { prog = "Stopped. Check internet and try again." }
            } }, enabled = surahs.isNotEmpty() && job?.isActive != true) { Text("Download all text") }
            if (job?.isActive == true) OutlinedButton({ job?.cancel() }) { Text("Cancel") }
        }
        if (prog.isNotEmpty()) Text(prog, fontSize = 12.sp)

        Head("Tamil word by word")
        Text("Import a JSON file {\"1:1:1\": \"meaning\", ...} (surah:ayah:word). Use data you have permission to use, for example from Darul Huda / TamililQuran.", fontSize = 12.sp)
        OutlinedButton(onImport) { Text("Import Tamil word file") }

        Head("About")
        Text("Text, translations and audio come from the Quran.com API. Fonts: SIL Open Font License.", fontSize = 12.sp)
    }
}
