@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.nestmora.hifz

import android.Manifest
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
import androidx.compose.ui.text.AnnotatedString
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
data class Word(val ar: String, val ind: String, val en: String, val ta: String = "", val page: Int = 0, val line: Int = 0)
data class Ayah(val key: String, val num: Int, val ar: String, val ind: String, val en: String, val ta: String, val words: List<Word>,
                 val taj: List<List<Pair<String, String>>>? = null)
data class Reciter(val id: Int, val name: String)
data class Stu(val name: String, val last: String, val date: Long, val log: List<String>)

fun today() = System.currentTimeMillis() / 86400000
fun ago(d: Long): String = when (val n = today() - d) { 0L -> "today"; 1L -> "yesterday"; else -> "$n days ago" }

val CHECKS = listOf("Listened", "Learned", "Memorized", "Recent revision", "Old revision")
val FONTS_U: List<Pair<String, FontFamily>> = listOf(
    "Amiri Quran" to FontFamily(Font(R.font.amiri_quran)),
    "Scheherazade" to FontFamily(Font(R.font.scheherazade_new)),
    "Noto Naskh" to FontFamily(Font(R.font.noto_naskh_arabic)),
    "Amiri" to FontFamily(Font(R.font.amiri)),
    "Lateef" to FontFamily(Font(R.font.lateef)),
    "Noto Sans Arabic" to FontFamily(Font(R.font.noto_sans_arabic)),
    "Noto Kufi" to FontFamily(Font(R.font.noto_kufi_arabic)))
val FONTS_I: List<Pair<String, FontFamily>> = listOf(
    "Noto Nastaliq" to FontFamily(Font(R.font.noto_nastaliq_urdu)),
    "Gulzar Nastaliq" to FontFamily(Font(R.font.gulzar)),
    "Lateef" to FontFamily(Font(R.font.lateef)),
    "Scheherazade" to FontFamily(Font(R.font.scheherazade_new)),
    "Noto Naskh" to FontFamily(Font(R.font.noto_naskh_arabic)))
fun fontList(script: String) = if (script == "Indo-Pak") FONTS_I else FONTS_U
fun fontKey(script: String) = if (script == "Indo-Pak") "s_fontI" else "s_fontU"
fun fontFor(cfg: Cfg): FontFamily {
    val sc = cfg.s("s_script", "Uthmani"); val l = fontList(sc)
    return l[cfg.i(fontKey(sc), 0).coerceIn(0, l.size - 1)].second
}
val THEMES = listOf("White", "Sepia", "Soft green", "Dark", "Black", "Night blue", "Paper cream", "Grey", "Custom", "Royal green")
val BG_PALETTE = listOf(0xFFFFFFFF, 0xFFFFF8E1, 0xFFFFFDE7, 0xFFF4ECD8, 0xFFE8F5E9, 0xFFE3EDDC, 0xFFE3F2FD, 0xFFEDE7F6,
    0xFFFCE4EC, 0xFFECEFF1, 0xFF263238, 0xFF212121, 0xFF0D1B2A, 0xFF0B2A1E, 0xFF2B1B12, 0xFF000000)
val FG_PALETTE = listOf(0xFF000000, 0xFF3B2F1E, 0xFF1B3A24, 0xFF12263A, 0xFF424242, 0xFFFFFFFF, 0xFFF5E9CF, 0xFFD7EBD3)

val TAJ_COLORS: Map<String, Long> = mapOf(
    "ham_wasl" to 0xFFAAAAAA, "slnt" to 0xFFAAAAAA, "laam_shamsiyah" to 0xFFAAAAAA,
    "madda_normal" to 0xFF2F6BFF, "madda_permissible" to 0xFF1E40D8, "madda_necessary" to 0xFFB71C1C, "madda_obligatory" to 0xFFC62828,
    "qlq" to 0xFFE53935, "ikhf" to 0xFF2E9E4F, "ikhf_shfw" to 0xFF43A047, "iqlb" to 0xFF26BFFD, "ghn" to 0xFFFF7E1E,
    "idgh_ghn" to 0xFF169777, "idgh_w_ghn" to 0xFF169200, "idgh_mus" to 0xFFA1A1A1, "idgh_mutq" to 0xFFA1A1A1,
    "idghm_shfw" to 0xFF58B800, "idgh_shfw" to 0xFF58B800)
fun tajColor(c: String): Long? {
    TAJ_COLORS[c]?.let { return it }
    if (c.isEmpty() || c == "end") return null
    val k = c.lowercase()
    return when {
        k.contains("madd") -> 0xFF2F6BFF
        k.contains("qlq") || k.contains("qalq") -> 0xFFE53935
        k.contains("ghn") || k.contains("ghun") -> 0xFFFF7E1E
        k.contains("slnt") || k.contains("sil") || k.contains("wasl") || k.contains("laam") -> 0xFFAAAAAA
        else -> 0xFF2E9E4F
    }
}
fun mkShadow(c: Color, px: Float): Shadow? = if (px > 0f) Shadow(c, Offset(px, 0f), 0f) else null
fun boldPxFor(level: Int, density: Float): Float = when (level) { 0 -> 0f; 1 -> 0.45f * density; else -> 0.9f * density }
val TAJ_KEYS = listOf("ham_wasl", "slnt", "laam_shamsiyah", "madda_normal", "madda_permissible", "madda_necessary", "madda_obligatory",
    "qlq", "ikhf", "ikhf_shfw", "iqlb", "ghn", "idgh_ghn", "idgh_w_ghn", "idgh_mus", "idgh_mutq", "idghm_shfw")
val LH = mapOf("Amiri Quran" to 1.95f, "Scheherazade" to 1.8f, "Noto Naskh" to 1.85f, "Amiri" to 1.9f, "Lateef" to 1.5f,
    "Noto Sans Arabic" to 1.75f, "Noto Kufi" to 1.85f, "Noto Nastaliq" to 2.2f, "Gulzar Nastaliq" to 2.3f)
val FS = mapOf("Amiri Quran" to 1.0f, "Scheherazade" to 0.98f, "Noto Naskh" to 0.99f, "Amiri" to 1.0f, "Lateef" to 1.3f,
    "Noto Sans Arabic" to 0.96f, "Noto Kufi" to 0.9f, "Noto Nastaliq" to 1.15f, "Gulzar Nastaliq" to 1.15f)
fun fscaleFor(cfg: Cfg): Float {
    val sc = cfg.s("s_script", "Uthmani"); val l = fontList(sc)
    return FS[l[cfg.i(fontKey(sc), 0).coerceIn(0, l.size - 1)].first] ?: 1f
}
fun lhFor(cfg: Cfg): Float {
    val sc = cfg.s("s_script", "Uthmani"); val l = fontList(sc)
    return LH[l[cfg.i(fontKey(sc), 0).coerceIn(0, l.size - 1)].first] ?: 1.9f
}
fun loadBm(p: SharedPreferences): List<String> = try {
    val a = JSONArray(p.getString("bookmarks", "[]")!!); (0 until a.length()).map { a.getString(it) }
} catch (e: Exception) { emptyList() }
fun toggleBm(p: SharedPreferences, l: List<String>, key: String): List<String> {
    val out = if (key in l) l - key else l + key
    p.edit().putString("bookmarks", JSONArray(out).toString()).apply(); return out
}
val TAJ_LEGEND: List<Pair<String, Long>> = listOf(
    "Hamzat al-wasl" to 0xFFAAAAAA, "Silent letter" to 0xFFAAAAAA, "Lam shamsiyah" to 0xFFAAAAAA,
    "Madd, natural (2 counts)" to 0xFF2F6BFF, "Madd, permissible (2, 4 or 6)" to 0xFF1E40D8, "Madd, necessary (6 counts)" to 0xFFB71C1C,
    "Madd, obligatory (4 or 5)" to 0xFFC62828, "Qalqalah" to 0xFFE53935, "Ikhfa" to 0xFF2E9E4F, "Ikhfa shafawi" to 0xFF43A047,
    "Iqlab" to 0xFF26BFFD, "Ghunnah" to 0xFFFF7E1E, "Idgham with ghunnah" to 0xFF169777, "Idgham without ghunnah" to 0xFF169200,
    "Idgham mutajanisayn" to 0xFFA1A1A1, "Idgham mutaqaribayn" to 0xFFA1A1A1, "Idgham shafawi" to 0xFF58B800)

// "<tajweed class=ham_wasl>x</tajweed>word ..." -> list of words, each a list of (text, rule); null if it does not match the word count
fun parseTaj(raw: String?, n: Int): List<List<Pair<String, String>>>? {
    if (raw.isNullOrBlank()) return null
    val words = ArrayList<List<Pair<String, String>>>()
    var curW = ArrayList<Pair<String, String>>()
    var cls = ""; var isEnd = false
    val re = Regex("<(/?)(\\w+)([^>]*)>|([^<\\s]+)|(\\s+)")
    val clsRe = Regex("class\\s*=\\s*[\"']?([\\w-]+)")
    for (m in re.findAll(raw)) {
        val g = m.groupValues
        when {
            g[2].isNotEmpty() -> {
                if (g[1] == "/") { cls = ""; isEnd = false }
                else { cls = clsRe.find(g[3])?.groupValues?.get(1) ?: ""; isEnd = cls == "end" }
            }
            g[4].isNotEmpty() -> if (!isEnd) curW.add(g[4] to cls)
            else -> if (cls.isEmpty() && curW.isNotEmpty()) { words.add(curW); curW = ArrayList() }
        }
    }
    if (curW.isNotEmpty()) words.add(curW)
    return if (words.isNotEmpty()) fixTaj(words) else null
}
fun isMark(ch: Char): Boolean { val k = ch.code; return k in 0x064B..0x065F || k == 0x0670 || k in 0x06D6..0x06ED || k == 0x0640 }
fun fixTaj(words: List<List<Pair<String, String>>>): List<List<Pair<String, String>>> = words.map { w ->
    val segs = w.toMutableList()
    for (i in 1 until segs.size) {
        val t = segs[i].first; val c = segs[i].second
        val pt = segs[i - 1].first; val pc = segs[i - 1].second
        if (c.isNotEmpty() && c != "end" && t.isNotEmpty() && isMark(t[0]) && pc.isEmpty() && pt.isNotEmpty()) {
            var j = pt.length - 1
            while (j > 0 && isMark(pt[j])) j--
            if (!isMark(pt[j])) { segs[i - 1] = pt.substring(0, j) to pc; segs[i] = pt.substring(j) + t to c }
        }
    }
    segs.filter { it.first.isNotEmpty() }
}
fun AnnotatedString.Builder.tajWord(segs: List<Pair<String, String>>, boldPx: Float = 0f) {
    segs.forEach { (t, c) -> val col = tajColor(c)
        if (col != null) withStyle(SpanStyle(color = Color(col), shadow = mkShadow(Color(col), boldPx))) { append(t) } else append(t) }
}
fun splitPages(ayahs: List<Ayah>, lines: Int): List<List<Ayah>> {
    val budget = lines * 8.5
    val out = ArrayList<List<Ayah>>(); var curP = ArrayList<Ayah>(); var w = 0
    for (a in ayahs) {
        val n = a.words.size.coerceAtLeast(1)
        if (curP.isNotEmpty() && w + n > budget) { out.add(curP); curP = ArrayList(); w = 0 }
        curP.add(a); w += n
    }
    if (curP.isNotEmpty()) out.add(curP)
    return out
}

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

fun mk(dark: Boolean, bg: Color, fg: Color, card: Color, sel: Color, prim: Color): ColorScheme {
    val onP = if (dark) Color.Black else Color.White
    return if (dark) darkColorScheme(primary = prim, onPrimary = onP, background = bg, surface = bg, onBackground = fg, onSurface = fg,
        surfaceVariant = card, onSurfaceVariant = fg, secondaryContainer = sel, onSecondaryContainer = fg)
    else lightColorScheme(primary = prim, onPrimary = onP, background = bg, surface = bg, onBackground = fg, onSurface = fg,
        surfaceVariant = card, onSurfaceVariant = fg, secondaryContainer = sel, onSecondaryContainer = fg)
}
fun scheme(t: Int, bg: Int, fg: Int): ColorScheme = when (t) {
    0 -> mk(false, Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFFF2F2F2), Color(0xFFE0E0E0), Color(0xFF1B5E20))
    1 -> mk(false, Color(0xFFF4ECD8), Color(0xFF3B2F1E), Color(0xFFEADFC4), Color(0xFFDCCBA5), Color(0xFF8A5A2B))
    2 -> mk(false, Color(0xFFE3EDDC), Color(0xFF22301F), Color(0xFFD3E2CB), Color(0xFFBFD6B5), Color(0xFF3F6B3A))
    3 -> mk(true, Color(0xFF121212), Color(0xFFE6E1D6), Color(0xFF1E1E1E), Color(0xFF33402F), Color(0xFFA8D5A2))
    4 -> mk(true, Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF1A1A1A), Color(0xFF2E2E2E), Color(0xFFA5D6A7))
    5 -> mk(true, Color(0xFF0D1B2A), Color(0xFFE0E6ED), Color(0xFF16283C), Color(0xFF22405F), Color(0xFF90CAF9))
    6 -> mk(false, Color(0xFFFFF8E1), Color(0xFF2B2B2B), Color(0xFFF6EBC8), Color(0xFFEBDDAE), Color(0xFF6D4C41))
    9 -> mk(false, Color(0xFFF6EBD3), Color(0xFF1F2D24), Color(0xFFFBF3DC), Color(0xFFF1E3BF), Color(0xFF14503A))
    7 -> mk(false, Color(0xFFECEFF1), Color(0xFF1C1C1C), Color(0xFFDDE2E5), Color(0xFFC7CED2), Color(0xFF37474F))
    else -> {
        val b = Color(bg); val dark = b.luminance() < 0.5f
        val f = if (fg == 0) (if (dark) Color(0xFFEDEDED) else Color(0xFF111111)) else Color(fg)
        mk(dark, b, f, lerp(b, f, 0.08f), lerp(b, f, 0.18f), if (dark) Color(0xFFA5D6A7) else Color(0xFF1B5E20))
    }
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
            val txt = ctx.assets.open("wbw_ta.json").bufferedReader().readText()
            val j = JSONObject(txt)
            for (k in j.keys()) { val v = j.get(k); m[k] = if (v is JSONObject) v.optString("text") else v.toString() }
        } catch (e: Exception) { }
        taCache = m
        return m
    }
    // Tamil word meanings from the API, used only if it really returns Tamil
    private suspend fun taApi(ctx: Context, id: Int): Map<String, String> {
        val flag = File(ctx.filesDir, "no_ta_api")
        if (flag.exists()) return emptyMap()
        val m: Map<String, String>? = try {
            val v = get(ctx, "$B/verses/by_chapter/$id?language=ta&words=true&per_page=300").getJSONArray("verses")
            val r = HashMap<String, String>()
            for (i in 0 until v.length()) {
                val o = v.getJSONObject(i); val w = o.getJSONArray("words")
                for (j in 0 until w.length()) {
                    val x = w.getJSONObject(j); val t = x.optJSONObject("translation")
                    if (x.optString("char_type_name") == "word" && t != null && t.optString("language_name").equals("tamil", true))
                        r["${o.getString("verse_key")}:${x.optInt("position")}"] = t.optString("text")
                }
            }
            r
        } catch (e: Exception) { null }
        if (m != null && m.isEmpty()) try { flag.writeText("1") } catch (e: Exception) { }  // API has no Tamil: stop asking
        return m ?: emptyMap()
    }
    private suspend fun tajweed(ctx: Context, id: Int): Map<String, String> = try {
        val v = get(ctx, "$B/quran/verses/uthmani_tajweed?chapter_number=$id").getJSONArray("verses")
        (0 until v.length()).associate { val o = v.getJSONObject(it); o.getString("verse_key") to o.optString("text_uthmani_tajweed") }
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
    private val mem = LinkedHashMap<Int, List<Ayah>>()
    fun cached(id: Int) = mem.containsKey(id)
    private fun parse(v: org.json.JSONArray, wta: Map<String, String>, tj: Map<String, String>): List<Ayah> =
        (0 until v.length()).map { i ->
            val o = v.getJSONObject(i)
            var en = ""; var tam = ""
            val t = o.getJSONArray("translations")
            for (j in 0 until t.length()) { val x = t.getJSONObject(j)
                if (x.getInt("resource_id") == 20) en = clean(x.getString("text")) else tam = clean(x.getString("text")) }
            val w = o.getJSONArray("words")
            val key = o.getString("verse_key")
            val words = (0 until w.length()).map { w.getJSONObject(it) }.filter { it.optString("char_type_name") == "word" }
                .map { Word(it.optString("text_uthmani"), it.optString("text_indopak"),
                    it.optJSONObject("translation")?.optString("text") ?: "",
                    wta["$key:${it.optInt("position")}"] ?: "", it.optInt("page_number"), it.optInt("line_number")) }
            Ayah(key, o.getInt("verse_number"), o.getString("text_uthmani"), o.optString("text_indopak"), en, tam, words,
                parseTaj(tj[key], words.size))
        }
    private suspend fun url(ctx: Context, id: Int, extra: String): JSONObject {
        val ta = try { tamilId(ctx) } catch (e: Exception) { null }
        val tr = if (ta != null) "20,$ta" else "20"
        return get(ctx, "$B/verses/by_chapter/$id?language=en&words=true&word_fields=text_uthmani,text_indopak,line_number,page_number&fields=text_uthmani,text_indopak&translations=$tr&$extra")
    }
    // First 30 verses only: small download so a long surah opens at once
    suspend fun firstChunk(ctx: Context, id: Int): List<Ayah> {
        mem[id]?.let { return it }
        val v = url(ctx, id, "per_page=30&page=1").getJSONArray("verses")
        return withContext(Dispatchers.Default) { parse(v, taWords(ctx), emptyMap()) }
    }
    suspend fun ayahs(ctx: Context, id: Int): List<Ayah> {
        mem[id]?.let { return it }
        val res = coroutineScope {
            val dTa = async { taApi(ctx, id) }
            val dTj = async { tajweed(ctx, id) }
            val v = url(ctx, id, "per_page=300").getJSONArray("verses")
            val tw = withContext(Dispatchers.IO) { taWords(ctx) }
            val ta0 = dTa.await()
            val wta = if (ta0.isEmpty()) tw else ta0 + tw
            val tj = dTj.await()
            withContext(Dispatchers.Default) { parse(v, wta, tj) }
        }
        if (mem.size >= 8) mem.remove(mem.keys.first())
        mem[id] = res
        return res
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
        window.statusBarColor = 0xFF0B3B2E.toInt()
        val prefs = getSharedPreferences("p", 0)
        val cfg = Cfg(prefs)
        setContent {
            MaterialTheme(colorScheme = scheme(cfg.i("s_theme", 9), cfg.i("s_bg", -1), 0)) {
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
    var bookmarks by remember { mutableStateOf(loadBm(prefs)) }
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
    if (settings) { SettingsScreen(cfg, reciters, surahs, tafsirs) { settings = false }; return }
    open?.let { s ->
        key(s.id) {
            AyahScreen(s, cfg, prefs, reciters, students, bookmarks, { k -> bookmarks = toggleBm(prefs, bookmarks, k) }, { n, k -> students = markStu(prefs, students, n, k) },
                { d -> open = surahs.firstOrNull { it.id == s.id + d } ?: open }, { settings = true }) { open = null }
        }
        return
    }

    val t = if (!teacher && tab == 2) 0 else tab
    Column(Modifier.fillMaxSize()) {
        Banner(Modifier.fillMaxWidth(), MaterialTheme.colorScheme.background, null) { settings = true }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("Surahs", { tab = 0 }, selected = t == 0, icon = Icons.Filled.MenuBook)
            Pill("Today", { tab = 1 }, selected = t == 1, icon = Icons.Filled.History)
            if (teacher) Pill("Students", { tab = 2 }, selected = t == 2, icon = Icons.Filled.Description)
            Pill("Bookmarks", { tab = 3 }, selected = t == 3, icon = Icons.Filled.Bookmark)
        }
        err?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
        when (t) {
            0 -> LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(surahs) { sr ->
                    val shape = RoundedCornerShape(20.dp)
                    Row(Modifier.fillMaxWidth().shadow(3.dp, shape).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, Gold.copy(alpha = 0.55f), shape).clickable { open = sr }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                            Text("${sr.id}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(sr.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold); Text("${sr.count} ayahs", fontSize = 12.sp) }
                        Text(sr.arabic, fontSize = 24.sp, fontFamily = FONTS_U[0].second)
                    }
                }
            }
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
            2 -> {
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
            else -> {
                if (bookmarks.isEmpty()) Text("No bookmarks yet. Long press a verse and choose Bookmark.", Modifier.padding(16.dp))
                LazyColumn { items(bookmarks) { k ->
                    val sn = surahs.firstOrNull { it.id == k.substringBefore(":").toIntOrNull() }?.name ?: ""
                    ListItem(headlineContent = { Text("$k  $sn") },
                        trailingContent = { TextButton({ bookmarks = toggleBm(prefs, bookmarks, k) }) { Text("Remove") } },
                        modifier = Modifier.clickable {
                            prefs.edit().putString("jump_key", k).apply()
                            open = surahs.firstOrNull { it.id == k.substringBefore(":").toInt() } })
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

val Gold = Color(0xFFC9A24B)
val CHECK_ICONS: List<ImageVector> = listOf(Icons.Filled.VolumeUp, Icons.Filled.MenuBook, Icons.Filled.Bookmark, Icons.Filled.History, Icons.Filled.Schedule)
fun speedText(v: Float) = (if (v % 1f == 0f) v.toInt().toString() else v.toString()) + "x"

fun DrawScope.mosque(cx: Float, base: Float, u: Float, c: Color) {
    drawRect(c, Offset(cx - 5 * u, base - 3 * u), Size(10 * u, 3 * u))
    val dome = Path().apply {
        moveTo(cx - 3.5f * u, base - 3 * u)
        cubicTo(cx - 3.5f * u, base - 8f * u, cx + 3.5f * u, base - 8f * u, cx + 3.5f * u, base - 3 * u); close() }
    drawPath(dome, c)
    drawRect(c, Offset(cx - 0.15f * u, base - 9.6f * u), Size(0.3f * u, 2f * u))
    listOf(-6.5f, 6.5f).forEach { dx ->
        drawRect(c, Offset(cx + dx * u - 0.55f * u, base - 9 * u), Size(1.1f * u, 9 * u))
        val tip = Path().apply { moveTo(cx + dx * u - 0.8f * u, base - 9 * u); lineTo(cx + dx * u, base - 11f * u); lineTo(cx + dx * u + 0.8f * u, base - 9 * u); close() }
        drawPath(tip, c)
    }
}

fun DrawScope.cardArt(cardBg: Color, prim: Color) {
    val w = size.width; val h = size.height; val band = 46.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(prim, prim.copy(alpha = 0.75f)), 0f, band), Offset.Zero, Size(w, band))
    val arch = Path().apply {
        moveTo(w * 0.16f, band); cubicTo(w * 0.3f, band, w * 0.38f, band * 0.4f, w * 0.5f, band * 0.3f)
        cubicTo(w * 0.62f, band * 0.4f, w * 0.7f, band, w * 0.84f, band); close() }
    drawPath(arch, cardBg)
    val hill = Path().apply {
        moveTo(0f, h); lineTo(0f, h - 34.dp.toPx())
        cubicTo(w * 0.25f, h - 56.dp.toPx(), w * 0.4f, h - 26.dp.toPx(), w * 0.5f, h - 32.dp.toPx())
        cubicTo(w * 0.65f, h - 40.dp.toPx(), w * 0.8f, h - 58.dp.toPx(), w, h - 36.dp.toPx()); lineTo(w, h); close() }
    drawPath(hill, prim.copy(alpha = 0.14f))
    mosque(w * 0.5f, h - 4.dp.toPx(), 3.6.dp.toPx(), prim.copy(alpha = 0.22f))
}

@Composable
fun Banner(modifier: Modifier, bg: Color, onBack: (() -> Unit)?, onSettings: (() -> Unit)?) {
    Box(modifier.height(120.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B3B2E), Color(0xFF0E4A3A), Color(0xFF2E7A60), Color(0xFFCDBB86)), 0f, h))
            listOf(0.08f to 0.12f, 0.22f to 0.3f, 0.35f to 0.1f, 0.45f to 0.32f, 0.62f to 0.08f, 0.72f to 0.25f,
                0.86f to 0.12f, 0.94f to 0.34f, 0.14f to 0.5f, 0.8f to 0.45f).forEach { (x, y) ->
                drawCircle(Color.White.copy(alpha = 0.85f), 1.6.dp.toPx(), Offset(w * x, h * y)) }
            val r = 20.dp.toPx(); val cx = w * 0.16f; val cy = h * 0.34f
            val outer = Path().apply { addOval(Rect(Offset(cx - r, cy - r), Size(2 * r, 2 * r))) }
            val inner = Path().apply { addOval(Rect(Offset(cx - r + r * 0.6f, cy - r - r * 0.12f), Size(2 * r, 2 * r))) }
            drawPath(Path.combine(PathOperation.Difference, outer, inner), Color(0xFFF3E3A8))
            val base = h * 0.8f; val dark = Color(0xFF0A3A2C)
            mosque(w * 0.14f, base, 5.dp.toPx(), dark); mosque(w * 0.3f, base + 6.dp.toPx(), 3.dp.toPx(), dark.copy(alpha = 0.8f))
            mosque(w * 0.86f, base, 5.dp.toPx(), dark); mosque(w * 0.7f, base + 6.dp.toPx(), 3.dp.toPx(), dark.copy(alpha = 0.8f))
            val lx = w * 0.9f
            drawLine(Color(0xFFC9A24B), Offset(lx, 0f), Offset(lx, h * 0.14f), 2.dp.toPx())
            drawRoundRect(Color(0xFFC9A24B), Offset(lx - 11.dp.toPx(), h * 0.14f), Size(22.dp.toPx(), 36.dp.toPx()), CornerRadius(7.dp.toPx()))
            drawCircle(Color(0xFFFFE9A0).copy(alpha = 0.85f), 7.dp.toPx(), Offset(lx, h * 0.14f + 18.dp.toPx()))
            drawRoundRect(bg, Offset(0f, h - 20.dp.toPx()), Size(w, 70.dp.toPx()), CornerRadius(24.dp.toPx()))
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("القرآن الكريم", fontSize = 28.sp, lineHeight = 36.sp, fontFamily = FONTS_U[0].second, color = Color(0xFFE8C766))
            Text("The Holy Quran", fontSize = 12.sp, fontFamily = FontFamily.Serif, color = Color(0xFFF3E7C0))
        }
        if (onBack != null) Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 2.dp).size(38.dp)
            .shadow(6.dp, CircleShape).clip(CircleShape).background(Color.White).clickable { onBack() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.ArrowBack, null, tint = Color(0xFF14503A)) }
        if (onSettings != null) Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 2.dp).size(38.dp)
            .shadow(6.dp, CircleShape).clip(CircleShape).background(Color.White).clickable { onSettings() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Settings, null, tint = Color(0xFF14503A)) }
    }
}

@Composable
fun Ornament() {
    Canvas(Modifier.fillMaxWidth().height(18.dp).padding(horizontal = 26.dp)) {
        val cy = size.height / 2; val cx = size.width / 2
        drawLine(Gold, Offset(0f, cy), Offset(cx - 16.dp.toPx(), cy), 1.5f)
        drawLine(Gold, Offset(cx + 16.dp.toPx(), cy), Offset(size.width, cy), 1.5f)
        val d = Path().apply { moveTo(cx, cy - 8.dp.toPx()); lineTo(cx + 8.dp.toPx(), cy); lineTo(cx, cy + 8.dp.toPx()); lineTo(cx - 8.dp.toPx(), cy); close() }
        drawPath(d, Gold)
        drawCircle(Color(0xFF14503A), 2.5.dp.toPx(), Offset(cx, cy))
    }
}

@Composable
fun Pill(label: String, onClick: () -> Unit, enabled: Boolean = true, strong: Boolean = false, selected: Boolean = false, icon: ImageVector? = null, small: Boolean = false) {
    val on = strong || selected
    val shape = RoundedCornerShape(50)
    val bg = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Row(Modifier.shadow(if (enabled) 3.dp else 0.dp, shape).clip(shape).background(bg.copy(alpha = if (enabled) 1f else 0.35f))
        .border(1.dp, Gold.copy(alpha = if (on) 0f else 0.55f), shape)
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = if (small) 12.dp else 14.dp, vertical = if (small) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = fg); Spacer(Modifier.width(6.dp)) }
        Text(label, fontSize = if (small) 12.sp else 13.sp, maxLines = 1, color = fg)
    }
}

@Composable
fun MiniChip(label: String, onClick: () -> Unit, selected: Boolean, icon: ImageVector) {
    val shape = RoundedCornerShape(50)
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.clip(shape).background(bg).border(1.dp, Gold.copy(alpha = if (selected) 0f else 0.7f), shape).clickable(onClick = onClick)
        .padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(12.dp), tint = fg); Spacer(Modifier.width(3.dp)); Text(label, fontSize = 10.sp, color = fg, maxLines = 1)
    }
}

@Composable
fun ReciteBtn(on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(Modifier.shadow(4.dp, shape).clip(shape).background(if (on) Color(0xFFC62828) else Color(0xFFE65100)).clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(if (on) "Stop recite" else "Recite check", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun HeadIcon(icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(34.dp).clip(CircleShape).background(if (selected) Color(0x33FFFFFF) else Color.Transparent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = if (selected) Color(0xFFE8C766) else Color.White) }
}

@Composable
fun MiniBtn(icon: ImageVector, onClick: () -> Unit, enabled: Boolean = true, strong: Boolean = false) {
    val bg = if (strong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (strong) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Box(Modifier.size(36.dp).shadow(if (enabled) 2.dp else 0.dp, CircleShape).clip(CircleShape).background(bg.copy(alpha = if (enabled) 1f else 0.4f))
        .clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = fg) }
}

@Composable
fun Modifier.swipePages(rtl: Boolean, onNext: () -> Unit, onPrev: () -> Unit): Modifier {
    val nx by rememberUpdatedState(onNext)
    val pv by rememberUpdatedState(onPrev)
    return pointerInput(rtl) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                val th = 80.dp.toPx()
                if (total > th) { if (rtl) nx() else pv() } else if (total < -th) { if (rtl) pv() else nx() }
            },
            onHorizontalDrag = { change, d -> change.consume(); total += d })
    }
}

@Composable
fun BarBtn(icon: ImageVector, label: String?, onClick: () -> Unit, enabled: Boolean = true, strong: Boolean = false) {
    val shape = RoundedCornerShape(20.dp)
    val bg = if (strong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (strong) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Column(Modifier.shadow(if (enabled) 3.dp else 0.dp, shape).clip(shape).background(bg.copy(alpha = if (enabled) 1f else 0.4f))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(22.dp), tint = fg)
        if (label != null) Text(label, fontSize = 10.sp, color = fg, maxLines = 1)
    }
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

fun hitChar(l: TextLayoutResult, pos: Offset, text: AnnotatedString): Int? {
    val o = l.getOffsetForPosition(pos)
    var best = -1; var bestD = Float.MAX_VALUE
    for (c in (o - 3)..(o + 2)) {
        if (c < 0 || c >= text.length) continue
        if (text[c].isWhitespace() && text.getStringAnnotations("v", c, c + 1).isEmpty()) continue
        val r = l.getBoundingBox(c)
        val dx = if (pos.x < r.left) r.left - pos.x else if (pos.x > r.right) pos.x - r.right else 0f
        val dy = if (pos.y < r.top) r.top - pos.y else if (pos.y > r.bottom) pos.y - r.bottom else 0f
        val d = dx * dx + dy * dy
        if (d < bestD) { bestD = d; best = c }
    }
    return if (best >= 0) best else null
}

@Composable
fun ReadBlock(chunk: List<Ayah>, script: String, family: FontFamily, arSize: Float, lh: Float, taj: Boolean, curKey: String?, playing: Boolean,
              marked: Set<String>, color: Color, boldPx: Float, onVerse: (String) -> Unit, onWord: (String) -> Unit, onLong: (String) -> Unit) {
    val hl = MaterialTheme.colorScheme.secondaryContainer
    val pri = MaterialTheme.colorScheme.primary
    val text = remember(chunk, script, taj, curKey, playing, hl, pri, marked, arSize, boldPx) {
        buildAnnotatedString {
            chunk.forEach { a ->
                val begin = length
                if (a.words.isEmpty()) append(a.ar + " ")
                val tjl = if (taj) a.taj else null
                if (tjl != null && tjl.isNotEmpty()) {
                    tjl.forEachIndexed { i, segs ->
                        pushStringAnnotation("w", "${a.key}|${minOf(i, (a.words.size - 1).coerceAtLeast(0))}")
                        tajWord(segs, boldPx); if (i < tjl.size - 1) append(" ")
                        pop()
                    }
                } else a.words.forEachIndexed { wi, w ->
                    pushStringAnnotation("w", "${a.key}|$wi")
                    append(if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar)
                    if (wi < a.words.size - 1) append(" ")
                    pop()
                }
                pushStringAnnotation("v", a.key)
                append("\u00A0")
                withStyle(SpanStyle(color = if (a.key in marked) Gold else pri, fontSize = (arSize * 0.5f).sp, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Default, baselineShift = BaselineShift(0.15f))) { append("(" + a.num + ")") }
                append(" ")
                pop()
                if (a.key == curKey && playing) addStyle(SpanStyle(background = hl), begin, length)
            }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(text, Modifier.fillMaxWidth().pointerInput(text) {
        detectTapGestures(
            onLongPress = { pos ->
                val l = layout ?: return@detectTapGestures
                val c = hitChar(l, pos, text) ?: return@detectTapGestures
                val an = text.getStringAnnotations("v", c, c + 1).firstOrNull() ?: text.getStringAnnotations("w", c, c + 1).firstOrNull()
                if (an != null) onLong(an.item.substringBefore("|"))
            },
            onTap = { pos ->
                val l = layout ?: return@detectTapGestures
                val c = hitChar(l, pos, text) ?: return@detectTapGestures
                val v = text.getStringAnnotations("v", c, c + 1).firstOrNull()
                if (v != null) onVerse(v.item)
                else text.getStringAnnotations("w", c, c + 1).firstOrNull()?.let { onWord(it.item) }
            })
    }, onTextLayout = { layout = it },
        style = TextStyle(fontFamily = family, fontSize = arSize.sp, lineHeight = (arSize * lh).sp,
            textAlign = TextAlign.Justify, textDirection = TextDirection.Rtl, lineBreak = LineBreak.Paragraph, color = color, shadow = mkShadow(color, boldPx)))
}

data class MItem(val key: String, val idx: Int, val text: String, val segs: List<Pair<String, String>>?, val marker: Int = 0)
data class MPage(val no: Int, val lines: List<List<MItem>>)

// Real mushaf page and line numbers from the data; null if any word lacks them
fun buildMushaf(ayahs: List<Ayah>): List<MPage>? {
    if (ayahs.isEmpty()) return null
    val byPage = LinkedHashMap<Int, java.util.TreeMap<Int, MutableList<MItem>>>()
    for (a in ayahs) {
        if (a.words.isEmpty()) return null
        val tj = a.taj?.takeIf { it.size == a.words.size }
        for (i in a.words.indices) {
            val w = a.words[i]
            if (w.page <= 0 || w.line <= 0) return null
            val lines = byPage.getOrPut(w.page) { java.util.TreeMap() }
            val ln = lines.getOrPut(w.line) { ArrayList() }
            ln.add(MItem(a.key, i, w.ar, tj?.get(i)))
            if (i == a.words.size - 1) ln.add(MItem(a.key, i, "", null, a.num))
        }
    }
    return byPage.map { (no, lines) -> MPage(no, lines.values.toList()) }
}

@Composable
fun MushafWord(w: MItem, fs: Float, lhm: Float, family: FontFamily, taj: Boolean, hlOn: Boolean, hl: Color, color: Color, boldPx: Float, onTap: () -> Unit, onLong: () -> Unit) {
    val ann = remember(w, taj, boldPx) { buildAnnotatedString { val sg = if (taj) w.segs else null; if (sg != null) tajWord(sg, boldPx) else append(w.text) } }
    Text(ann, Modifier.background(if (hlOn) hl else Color.Transparent).pointerInput(w) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() }) },
        color = color, fontFamily = family, fontSize = fs.sp, lineHeight = (fs * lhm).sp, maxLines = 1, softWrap = false,
        style = TextStyle(shadow = mkShadow(color, boldPx)))
}

// Verse-end marker: eight-pointed star with a ringed medallion and the number inside
@Composable
fun VerseMarker(num: Int, fs: Float, lineDp: Dp, marked: Boolean, playing: Boolean, hl: Color, indic: Boolean, onTap: () -> Unit, onLong: () -> Unit) {
    val bs = with(LocalDensity.current) { (fs * 1.3f).sp.toDp() }
    val accent = if (marked) Gold else MaterialTheme.colorScheme.primary
    val face = MaterialTheme.colorScheme.background
    val txt = if (indic) arabicNum(num) else num.toString()
    Box(Modifier.height(lineDp).pointerInput(num) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() }) }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(bs), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                val r = size.minDimension / 2
                if (playing) drawCircle(hl, r)
                val star = Path().apply {
                    for (k in 0 until 16) {
                        val ang = k * Math.PI / 8 - Math.PI / 2
                        val rad = if (k % 2 == 0) r * 0.98f else r * 0.78f
                        val x = center.x + (rad * Math.cos(ang)).toFloat(); val y = center.y + (rad * Math.sin(ang)).toFloat()
                        if (k == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, Gold.copy(alpha = 0.28f))
                drawPath(star, Gold, style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(face, r * 0.62f)
                drawCircle(accent, r * 0.62f, style = Stroke(width = 1.5.dp.toPx()))
            }
            Text(txt, fontSize = (fs * (if (txt.length >= 3) 0.34f else if (txt.length == 2) 0.44f else 0.5f)).sp, fontWeight = FontWeight.Bold,
                color = accent, maxLines = 1, softWrap = false)
        }
    }
}

// One mushaf page. Same size for every font. If every printed line fits it is drawn line by line,
// otherwise the page text is packed into evenly filled rows so there are no big gaps.
@Composable
fun MushafPage(page: MPage, family: FontFamily, baseSize: Float, fontScale: Float, lh: Float, taj: Boolean, curKey: String?, playing: Boolean,
               marked: Set<String>, indic: Boolean, color: Color, boldPx: Float, onVerse: (String) -> Unit, onWord: (String) -> Unit, onLong: (String) -> Unit) {
    val hl = MaterialTheme.colorScheme.secondaryContainer
    val tm = rememberTextMeasurer()
    val density = LocalDensity.current
    val refFamily = FONTS_U[0].second
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availPx = with(density) { maxWidth.toPx() } * 0.985f
        val ref = 26f
        // Amiri Quran is the reference: it sets the page size, so all fonts get the same size
        val info = remember(page, availPx) {
            val st = TextStyle(fontFamily = refFamily, fontSize = ref.sp)
            val refPx = with(density) { ref.sp.toPx() }
            val ws = page.lines.map { ln ->
                val words = ln.filter { it.marker == 0 }.joinToString(" ") { it.text }
                tm.measure(AnnotatedString(words), st).size.width + ln.count { it.marker > 0 } * refPx * 1.35f
            }
            val longest = ws.maxOrNull() ?: 1f
            Pair((ref * availPx / longest).coerceAtMost(46f), ws.map { it / longest })
        }
        val fs = info.first * (baseSize / 26f) * fontScale
        val gap = with(density) { (fs * 0.28f).sp.toDp() }
        val lineDp = with(density) { (fs * lh * 0.88f).sp.toDp() }
        val lay = remember(page, fs, availPx, family) {
            val st = TextStyle(fontFamily = family, fontSize = fs.sp)
            val fsPx = with(density) { fs.sp.toPx() }
            val items = page.lines.flatten()
            val widths = items.map { if (it.marker > 0) fsPx * 1.3f else tm.measure(AnnotatedString(it.text), st).size.width.toFloat() }
            val space = fsPx * 0.25f
            var k = 0
            val natural = page.lines.map { ln -> var w = 0f; for (j in ln.indices) w += widths[k + j]; k += ln.size; w + space * (ln.size - 1) }
            if (natural.all { it <= availPx }) Pair(page.lines, info.second.map { if (it >= 0.8f) 0 else 1 })
            else {
                val rowsIdx = ArrayList<ArrayList<Int>>()
                var curIdx = ArrayList<Int>(); var curW = 0f
                for (i in items.indices) {
                    val w = widths[i]
                    if (curIdx.isNotEmpty() && curW + space + w > availPx) {
                        if (items[i].marker > 0 && curIdx.size > 1) {
                            val last = curIdx.removeAt(curIdx.size - 1)
                            rowsIdx.add(curIdx); curIdx = arrayListOf(last); curW = widths[last]
                        } else { rowsIdx.add(curIdx); curIdx = ArrayList(); curW = 0f }
                    }
                    curW += (if (curIdx.isEmpty()) 0f else space) + w
                    curIdx.add(i)
                }
                if (curIdx.isNotEmpty()) rowsIdx.add(curIdx)
                Pair(rowsIdx.map { r -> r.map { items[it] } }, rowsIdx.indices.map { if (it < rowsIdx.size - 1) 0 else 2 })
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(Modifier.fillMaxWidth()) {
                lay.first.forEachIndexed { li, ln ->
                    val mode = lay.second[li]
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = when (mode) { 0 -> Arrangement.SpaceBetween; 1 -> Arrangement.spacedBy(gap, Alignment.CenterHorizontally); else -> Arrangement.spacedBy(gap) },
                        verticalAlignment = Alignment.CenterVertically) {
                        ln.forEach { w ->
                            val on = playing && w.key == curKey
                            if (w.marker > 0) VerseMarker(w.marker, fs, lineDp, w.key in marked, on, hl, indic, { onVerse(w.key) }, { onLong(w.key) })
                            else MushafWord(w, fs, lh * 0.88f, family, taj, on, hl, color, boldPx, { onWord("${w.key}|${w.idx}") }, { onLong(w.key) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Swatch(c: Color, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).background(c)
        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
        .clickable(onClick = onClick))
}

@Composable
fun AyahScreen(s: Surah, cfg: Cfg, prefs: SharedPreferences, reciters: List<Reciter>, students: List<Stu>, bookmarks: List<String>, onBookmark: (String) -> Unit,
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
    var speedMenu by remember { mutableStateOf<String?>(null) }
    var legend by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val marks = remember { mutableStateMapOf<String, Int>() }
    val revs = remember { mutableStateMapOf<String, Long>() }
    val mp = remember { MediaPlayer() }
    DisposableEffect(Unit) { onDispose { mp.release() } }

    val recId = cfg.i("s_rec", 7)
    val repeat = cfg.i("s_repeat", 3)
    val script = cfg.s("s_script", "Uthmani")
    val family = fontFor(cfg)
    val lh = lhFor(cfg)
    val bmSet = remember(bookmarks) { bookmarks.toSet() }
    val indic = cfg.b("s_indic", false)
    val qfg = cfg.i("s_qfg", 0)
    val qColor = if (qfg == 0) LocalContentColor.current else Color(qfg)
    val boldPx = boldPxFor(cfg.i("s_weight", 1), LocalDensity.current.density)
    val arSizeRaw = cfg.f("s_ar", 26f)
    val fscale = fscaleFor(cfg)
    val arSize = arSizeRaw * fscale
    val trSize = cfg.f("s_tr", 14f)
    val showEn = cfg.b("s_en", true); val showTa = cfg.b("s_ta", true)
    val wbw = cfg.b("s_wbw", false); val wbwTa = cfg.b("s_wbwTa", false)
    val hide = cfg.b("s_hide", false); val showNum = cfg.b("s_num", true)
    val showAudio = cfg.b("s_audio", true); val showCheck = cfg.b("s_check", true)
    val showTaf = cfg.b("s_taf", true)
    val teacher = cfg.b("s_teacher", false)
    val tajOn = cfg.b("s_taj", false) && script == "Uthmani"
    val view = cfg.s("s_view", "memorize")
    val swipeRtl = cfg.b("s_swipeRtl", true)
    val paged = view == "page" || (view == "memorize" && cfg.b("s_memPage", true))

    fun loadMarks() {
        ayahs.forEach { a ->
            marks[a.key] = prefs.getInt("c_${a.key}", 0)
            prefs.getLong("rev_${a.key}", 0).let { if (it > 0) revs[a.key] = it }
        }
    }
    LaunchedEffect(s.id, recId) {
        try {
            if (ayahs.isEmpty()) {
                if (s.count > 30 && !Api.cached(s.id)) {
                    try { ayahs = Api.firstChunk(ctx, s.id); loadMarks() } catch (e: Exception) { }
                }
                ayahs = Api.ayahs(ctx, s.id); loadMarks()
            }
            audio = try { Api.audio(ctx, s.id, recId) } catch (e: Exception) { emptyMap() }
            launch { try { if (s.id < 114) Api.ayahs(ctx, s.id + 1); if (s.id > 1) Api.ayahs(ctx, s.id - 1) } catch (e: Exception) { } }
        } catch (e: Exception) { err = "Network error: ${e.message}" }
    }

    // ----- pages -----
    val lines = cfg.i("s_lines", 15)
    val mush = remember(ayahs) { buildMushaf(ayahs) }
    val pages = remember(ayahs, lines, mush) {
        if (mush != null) mush.map { pg ->
            val ks = HashSet<String>(); pg.lines.forEach { l -> l.forEach { ks.add(it.key) } }
            ayahs.filter { it.key in ks }
        } else splitPages(ayahs, lines)
    }
    var pg by remember(s.id) { mutableStateOf(prefs.getInt("pg_${s.id}", 0)) }
    var focus by remember { mutableStateOf<String?>(null) }
    var pendingJump by remember { mutableStateOf<String?>(null) }
    var pendingScroll by remember { mutableStateOf<String?>(null) }
    val chunks = remember(ayahs) { splitPages(ayahs, 30) }
    val pgi = pg.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val shownAyahs = if (paged && pages.isNotEmpty()) pages[pgi] else ayahs
    val shownRef by rememberUpdatedState(shownAyahs)
    val listState = rememberLazyListState()
    val scrollState = rememberLazyListState()
    LaunchedEffect(pages.size) {
        val jk = prefs.getString("jump_key", null)
        if (jk != null && jk.startsWith("${s.id}:") && pages.isNotEmpty()) {
            val idx = pages.indexOfFirst { pp -> pp.any { it.key == jk } }
            if (idx >= 0) { pg = idx; prefs.edit().putInt("pg_${s.id}", idx).apply() }
            focus = jk
            if (cfg.s("s_view", "memorize") == "scroll") pendingScroll = jk else if (cfg.s("s_view", "memorize") == "memorize") pendingJump = jk
            prefs.edit().remove("jump_key").apply()
        }
    }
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
    fun applySpeed() { try { mp.playbackParams = mp.playbackParams.setSpeed(cfg.f("s_speed", 1f)) } catch (e: Exception) { } }
    fun start(key: String) {
        val lf = localFile(key)
        val src = if (lf.exists()) lf.absolutePath else audio[key]
        if (src == null) { Toast.makeText(ctx, "Audio not available. Connect to internet or download it.", Toast.LENGTH_SHORT).show(); return }
        cur = key; pass = 0; st = 3
        try {
            mp.reset(); mp.setDataSource(src)
            mp.setOnPreparedListener { it.start(); st = 1; applySpeed() }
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
    LaunchedEffect(pgi) { reciteOn = false; wst.clear(); if (pendingJump == null) listState.scrollToItem(0) }
    LaunchedEffect(view) {
        reciteOn = false; wst.clear()
        val f = focus
        if (f != null && ayahs.isNotEmpty()) {
            val i = pages.indexOfFirst { pp -> pp.any { it.key == f } }
            if (view == "page") { if (i >= 0) goPage(i) }
            else if (view == "memorize") { if (paged && i >= 0) goPage(i); pendingJump = f }
            else pendingScroll = f
        }
    }
    LaunchedEffect(pendingJump, shownAyahs, view) {
        val f = pendingJump
        if (f != null && view == "memorize") {
            val i = shownAyahs.indexOfFirst { it.key == f }
            if (i >= 0) { listState.scrollToItem(i); pendingJump = null }
        }
    }
    LaunchedEffect(view, pgi, shownAyahs) {
        if (view == "memorize") snapshotFlow { listState.firstVisibleItemIndex }.collect { i ->
            if (pendingJump == null) shownAyahs.getOrNull(i)?.let { focus = it.key }
        }
    }
    LaunchedEffect(view, pgi) {
        if (view == "page") {
            val f = focus; val pa = pages.getOrNull(pgi)
            if (pa != null && (f == null || pa.none { it.key == f })) focus = pa.firstOrNull()?.key
        }
    }
    LaunchedEffect(pendingScroll, mush, ayahs, view) {
        val f = pendingScroll
        if (f != null && view == "scroll" && ayahs.isNotEmpty()) {
            val ms = mush
            val idx = if (ms != null && script == "Uthmani") ms.indexOfFirst { pm -> pm.lines.any { l -> l.any { it.key == f } } }
                      else chunks.indexOfFirst { c -> c.any { it.key == f } }
            if (idx >= 0) { scrollState.scrollToItem(idx); pendingScroll = null }
        }
    }
    LaunchedEffect(view, mush, ayahs) {
        if (view == "scroll" && ayahs.isNotEmpty()) snapshotFlow { scrollState.firstVisibleItemIndex }.collect { i ->
            if (pendingScroll == null) {
                val ms = mush
                if (ms != null && script == "Uthmani") {
                    val pm = ms.getOrNull(i)
                    if (pm != null && pm.lines.none { l -> l.any { it.key == focus } }) focus = pm.lines.firstOrNull()?.firstOrNull()?.key
                } else {
                    val c = chunks.getOrNull(i)
                    if (c != null && c.none { it.key == focus }) focus = c.firstOrNull()?.key
                }
            }
        }
    }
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
    val curNum = (cur ?: focus)?.substringAfter(":")?.toIntOrNull() ?: shownAyahs.firstOrNull()?.num ?: 1

    val prim = MaterialTheme.colorScheme.primary
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val speedLabel = speedText(cfg.f("s_speed", 1f))
    val cardShape = RoundedCornerShape(28.dp)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF0B3B2E)).height(44.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            HeadIcon(Icons.Filled.ArrowBack, false) { onBack() }
            Text("${s.id}. ${s.name}  ($curNum/${s.count})", Modifier.weight(1f).clickable { onBack() }.padding(horizontal = 6.dp),
                color = Color(0xFFE8C766), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            HeadIcon(Icons.Filled.MenuBook, view == "memorize") { cfg.put("s_view", "memorize") }
            HeadIcon(Icons.Filled.Description, view == "page") { cfg.put("s_view", "page") }
            HeadIcon(Icons.Filled.ViewDay, view == "scroll") { cfg.put("s_view", "scroll") }
            Box {
                HeadIcon(Icons.Filled.Tune, false) { menu = true }
                DropdownMenu(menu, { menu = false }) {
                    SizeRow("Arabic size", arSizeRaw, 18f, 48f) { cfg.put("s_ar", it) }
                    if (view == "memorize") SizeRow("Translation size", trSize, 11f, 24f) { cfg.put("s_tr", it) }
                    HorizontalDivider()
                    ToolItem(cfg, "s_en", "English translation", true)
                    ToolItem(cfg, "s_ta", "Tamil translation", true)
                    ToolItem(cfg, "s_taj", "Tajweed colors (Uthmani script)", false)
                    DropdownMenuItem({ Text("Tajweed colour guide") }, { menu = false; legend = true })
                    if (view == "memorize") {
                        ToolItem(cfg, "s_wbw", "Word by word: English", false)
                        ToolItem(cfg, "s_wbwTa", "Word by word: Tamil", false)
                        ToolItem(cfg, "s_hide", "Hide Arabic (test yourself)", false)
                        ToolItem(cfg, "s_num", "Verse number", true)
                        ToolItem(cfg, "s_audio", "Play this ayah button", true)
                        ToolItem(cfg, "s_check", "Checklist", true)
                        ToolItem(cfg, "s_taf", "Tafsir button", true)
                        ToolItem(cfg, "s_tn", "Translator names", false)
                    }
                    HorizontalDivider()
                    DropdownMenuItem({ Text(if (dlBusy) "Cancel audio download" else if (ayahs.isNotEmpty() && dlCount == ayahs.size) "Audio saved offline" else "Download audio, this surah ($dlCount/${ayahs.size} saved)") },
                        { menu = false; if (dlBusy) dlJob?.cancel() else if (ayahs.isNotEmpty() && dlCount < ayahs.size) download() })
                    if (dlCount > 0 && !dlBusy) DropdownMenuItem({ Text("Delete saved audio of this surah") },
                        { menu = false; ayahs.forEach { localFile(it.key).delete() }; refreshDl() })
                }
            }
            HeadIcon(Icons.Filled.Settings, false) { onSettings() }
        }
        if (dlBusy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
        err?.let { Text(it, Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.error) }
        if (ayahs.isEmpty() && err == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 12.dp))

        if (view == "memorize") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(progress = { if (ayahs.isEmpty()) 0f else done.toFloat() / ayahs.size }, modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                Spacer(Modifier.width(8.dp))
                Text(if (memorizedAll(ayahs, marks)) "Memorized - complete" else "Memorized $done / ${ayahs.size}", fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                ReciteBtn(reciteOn) { toggleRecite() }
            }
            if (cfg.b("s_tn", false)) Text("Translations: EN Sahih International" + (if (Api.taName.isNotEmpty()) " · TA ${Api.taName}" else ""),
                Modifier.padding(horizontal = 14.dp), fontSize = 11.sp)
            if (rMsg.isNotEmpty()) Text(rMsg, Modifier.fillMaxWidth(), fontSize = 11.sp, textAlign = TextAlign.Center)
            LazyColumn((if (paged) Modifier.weight(1f).swipePages(swipeRtl, { nextBtn() }, { prevBtn() }) else Modifier.weight(1f)),
                state = listState, verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                items(shownAyahs, key = { it.key }) { a ->
                    var shown by remember(hide) { mutableStateOf(!hide) }
                    val mark = marks[a.key] ?: 0
                    val pins = students.filter { it.last == a.key }.joinToString { it.name }
                    val ws = wst[a.key]
                    val isRec = reciteOn && shownAyahs.getOrNull(rIdx)?.key == a.key
                    Box(Modifier.fillMaxWidth().shadow(4.dp, cardShape).clip(cardShape)
                        .background(if (isRec) MaterialTheme.colorScheme.secondaryContainer else cardBg)
                        .border(1.dp, Gold.copy(alpha = 0.6f), cardShape)
                        .pointerInput(a.key) { detectTapGestures(onLongPress = { menuFor = a.key }) }) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (showNum) Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBF3DC))
                                    .border(1.dp, Gold, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 3.dp)) {
                                    Text(a.key, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3B2F1E)) }
                                if (showTaf) Box(Modifier.padding(start = 8.dp).size(28.dp).clip(CircleShape).background(Color(0xFFFBF3DC))
                                    .border(1.dp, Gold, CircleShape).clickable { tafKey = a.key }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.MenuBook, null, Modifier.size(15.dp), tint = Color(0xFF14503A)) }
                                if (a.key in bookmarks) Icon(Icons.Filled.Bookmark, null, Modifier.padding(start = 6.dp).size(20.dp), tint = Gold)
                                Spacer(Modifier.weight(1f))
                                if (showAudio) Row(Modifier.shadow(2.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color(0xFFFBF3DC))
                                    .padding(horizontal = 12.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(22.dp).clickable { start(a.key) }, tint = Color(0xFF14503A))
                                    Spacer(Modifier.width(8.dp))
                                    Box {
                                        Row(Modifier.clickable { speedMenu = a.key }, verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Speed, null, Modifier.size(16.dp), tint = Color(0xFF5B4B2E)); Spacer(Modifier.width(4.dp))
                                            Text(speedLabel, fontSize = 13.sp, color = Color(0xFF3B2F1E))
                                            Icon(Icons.Filled.ArrowDropDown, null, tint = Color(0xFF3B2F1E))
                                        }
                                        DropdownMenu(speedMenu == a.key, { speedMenu = null }) {
                                            listOf(0.75f, 1f, 1.25f, 1.5f).forEach { v ->
                                                DropdownMenuItem({ Text(speedText(v)) }, { cfg.put("s_speed", v); speedMenu = null; if (st == 1) applySpeed() }) }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            revs[a.key]?.let { Text("revised ${ago(it)}", fontSize = 11.sp) }
                            if (pins.isNotEmpty()) Text("Last verse of: $pins", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            if (reciteOn || ws != null) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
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
                                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                                        a.words.forEach { w -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar, fontSize = (arSize * 0.9f).sp, fontFamily = family)
                                            if (wbw && w.en.isNotEmpty()) Text(w.en, fontSize = (trSize * 0.8f).sp)
                                            if (wbwTa) Text(w.ta.ifEmpty { "–" }, fontSize = (trSize * 0.8f).sp)
                                        } }
                                    }
                                }
                                if (wbwTa && a.words.all { it.ta.isEmpty() })
                                    Text("Tamil word meaning not available for this verse.", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            } else if (shown && tajOn && a.taj != null) {
                                val tjw = a.taj.orEmpty()
                                val tt = remember(a.key, boldPx) { buildAnnotatedString { tjw.forEachIndexed { i, w -> tajWord(w, boldPx); if (i < tjw.size - 1) append(" ") } } }
                                Text(tt, fontSize = arSize.sp, lineHeight = (arSize * lh).sp, fontFamily = family,
                                    textAlign = TextAlign.Center, color = qColor, style = TextStyle(shadow = mkShadow(qColor, boldPx)), modifier = Modifier.fillMaxWidth().pointerInput(a.key) { detectTapGestures(onTap = { shown = !shown }, onLongPress = { menuFor = a.key }) })
                            } else Text(if (shown) (if (script == "Indo-Pak" && a.ind.isNotEmpty()) a.ind else a.ar) else "Tap to reveal",
                                fontSize = arSize.sp, lineHeight = (arSize * lh).sp, fontFamily = family,
                                textAlign = TextAlign.Center, color = qColor, style = TextStyle(shadow = mkShadow(qColor, boldPx)), modifier = Modifier.fillMaxWidth().pointerInput(a.key) { detectTapGestures(onTap = { shown = !shown }, onLongPress = { menuFor = a.key }) })
                            Spacer(Modifier.height(6.dp))
                            Ornament()
                            Spacer(Modifier.height(6.dp))
                            if (showEn) Text(a.en, fontSize = trSize.sp, textAlign = TextAlign.Center)
                            if (showTa) Text(a.ta.ifEmpty { "(Tamil translation not available)" }, fontSize = trSize.sp, textAlign = TextAlign.Center)
                            if (showCheck) {
                                Spacer(Modifier.height(8.dp))
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Mark as:", fontSize = 10.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        for (i in 0..2) { val on = ((mark shr i) and 1) == 1
                                            MiniChip(CHECKS[i], { toggle(a.key, i) }, on, if (on) Icons.Filled.Check else CHECK_ICONS[i]) }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        for (i in 3..4) { val on = ((mark shr i) and 1) == 1
                                            MiniChip(CHECKS[i], { toggle(a.key, i) }, on, if (on) Icons.Filled.Check else CHECK_ICONS[i]) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (view == "page") {
            Crossfade(targetState = pgi, modifier = Modifier.weight(1f).swipePages(swipeRtl, { nextBtn() }, { prevBtn() })) { p ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Box(Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(cardBg)
                        .border(1.dp, Gold.copy(alpha = 0.6f), RoundedCornerShape(18.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                        val mpg = if (mush != null && script == "Uthmani") mush.getOrNull(p) else null
                        if (mpg != null) MushafPage(mpg, family, arSizeRaw, fscale, lh, tajOn, cur, st != 0, bmSet, indic, qColor, boldPx, { verseSel = it }, { wordSel = it }, { menuFor = it })
                        else ReadBlock(pages.getOrNull(p) ?: emptyList(), script, family, arSize, lh, tajOn, cur, st != 0, bmSet, qColor, boldPx, { verseSel = it }, { wordSel = it }, { menuFor = it })
                    }
                    if (pages.isNotEmpty()) Text(if (mush != null && script == "Uthmani") "Page ${mush.getOrNull(p)?.no ?: ""}" else "${p + 1} / ${pages.size}", Modifier.fillMaxWidth().padding(top = 4.dp), fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), state = scrollState, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                val ms = mush
                if (ms != null && script == "Uthmani") items(ms.size) { i ->
                    Column(Modifier.fillMaxWidth()) {
                        MushafPage(ms[i], family, arSizeRaw, fscale, lh, tajOn, cur, st != 0, bmSet, indic, qColor, boldPx, { verseSel = it }, { wordSel = it }, { menuFor = it })
                        Text("Page ${ms[i].no}", Modifier.fillMaxWidth().padding(vertical = 6.dp), fontSize = 10.sp, textAlign = TextAlign.Center)
                    }
                } else items(chunks.size) { i -> ReadBlock(chunks[i], script, family, arSize, lh, tajOn, cur, st != 0, bmSet, qColor, boldPx, { verseSel = it }, { wordSel = it }, { menuFor = it }) }
            }
        }

        // slim footer: previous | play pause stop | repeat - + | next
        Surface(Modifier.fillMaxWidth().shadow(8.dp), color = MaterialTheme.colorScheme.background) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                MiniBtn(Icons.Filled.ArrowBack, { prevBtn() }, enabled = canPrev)
                MiniBtn(Icons.Filled.PlayArrow, { playBtn() }, strong = true)
                MiniBtn(Icons.Filled.Pause, { pauseBtn() })
                MiniBtn(Icons.Filled.Stop, { stopBtn() })
                MiniBtn(Icons.Filled.Remove, { cfg.put("s_repeat", (repeat - 1).coerceAtLeast(1)) })
                Text("${repeat}x", fontSize = 13.sp)
                MiniBtn(Icons.Filled.Add, { cfg.put("s_repeat", (repeat + 1).coerceAtMost(100)) })
                MiniBtn(Icons.Filled.ArrowForward, { nextBtn() }, enabled = canNext)
            }
        }
    }

    // ----- popups -----
    if (legend) {
        val found = remember(shownAyahs) { shownAyahs.flatMap { it.taj.orEmpty().flatten() }.groupingBy { it.second }.eachCount() }
        val hasData = shownAyahs.any { it.taj != null }
        val extra = found.filter { (k, _) -> k.isNotEmpty() && k != "end" && k !in TAJ_COLORS }
        AlertDialog(onDismissRequest = { legend = false }, title = { Text("Tajweed colour guide") },
            text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (hasData) "The number is how many times the rule appears on the current page." else "No tajweed data loaded for this surah yet. Connect to the internet once.", fontSize = 11.sp)
                TAJ_LEGEND.forEachIndexed { i, (n, c) ->
                    val cnt = (found[TAJ_KEYS[i]] ?: 0) + (if (TAJ_KEYS[i] == "idghm_shfw") (found["idgh_shfw"] ?: 0) else 0)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(Color(c)))
                        Spacer(Modifier.width(10.dp))
                        Text(n, Modifier.weight(1f), fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = if (cnt > 0) 1f else 0.45f))
                        Text("$cnt", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                extra.forEach { (k, v) -> Text("Other rule in the data: $k ($v)", fontSize = 12.sp) }
            } },
            confirmButton = { TextButton({ legend = false }) { Text("Close") } })
    }
    menuFor?.let { k ->
        AlertDialog(onDismissRequest = { menuFor = null }, title = { Text("Verse $k") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(if (k in bookmarks) "Remove bookmark" else "Bookmark this verse", { onBookmark(k); menuFor = null }, icon = Icons.Filled.Bookmark)
                Pill("Translation", { verseSel = k; menuFor = null }, icon = Icons.Filled.Description)
                Pill("Tafsir", { tafKey = k; menuFor = null }, icon = Icons.Filled.MenuBook)
                Pill("Play this verse", { start(k); menuFor = null }, icon = Icons.Filled.PlayArrow)
                if (teacher) Pill("Mark as student's last verse", { nameInput = ""; markFor = k; menuFor = null })
            } },
            confirmButton = { TextButton({ menuFor = null }) { Text("Close") } })
    }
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
                if (showEn || !showTa) Text(w.en.ifEmpty { "-" }, fontSize = (trSize * 1.15f).sp, textAlign = TextAlign.Center)
                if (showTa) Text(w.ta.ifEmpty { "-" }, fontSize = (trSize * 1.15f).sp, textAlign = TextAlign.Center)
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
fun SettingsScreen(cfg: Cfg, reciters: List<Reciter>, surahs: List<Surah>, tafsirs: List<Triple<Int, String, String>>, onBack: () -> Unit) {
    var rm by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var prog by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    val ar = cfg.f("s_ar", 26f); val tr = cfg.f("s_tr", 14f)
    val qcol = if (cfg.i("s_qfg", 0) == 0) LocalContentColor.current else Color(cfg.i("s_qfg", 0))
    val boldPxS = boldPxFor(cfg.i("s_weight", 1), LocalDensity.current.density)
    val script = cfg.s("s_script", "Uthmani")
    Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack) { Text("Back") }; Text("Settings", style = MaterialTheme.typography.titleLarge) }

        Head("Theme (eye comfort)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            THEMES.forEachIndexed { i, n -> FilterChip(cfg.i("s_theme", 9) == i, { cfg.put("s_theme", i) }, { Text(n) }) } }
        Head("Custom background colour (tap a colour to use it)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BG_PALETTE.forEach { c -> val col = Color(c)
                Swatch(col, cfg.i("s_theme", 9) == 8 && cfg.i("s_bg", -1) == col.toArgb()) { cfg.put("s_bg", col.toArgb()); cfg.put("s_theme", 8) } } }
        Head("Quran text colour (Arabic text only)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Auto", { cfg.put("s_qfg", 0) }, selected = cfg.i("s_qfg", 0) == 0)
            FG_PALETTE.forEach { c -> val col = Color(c)
                Swatch(col, cfg.i("s_qfg", 0) == col.toArgb()) { cfg.put("s_qfg", col.toArgb()) } } }
        Head("Arabic text weight")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Regular", "Medium", "Bold").forEachIndexed { i, n -> FilterChip(cfg.i("s_weight", 1) == i, { cfg.put("s_weight", i) }, { Text(n) }) } }
        Head("Arabic text size: ${ar.toInt()}")
        Slider(ar, { cfg.put("s_ar", it) }, valueRange = 18f..48f)
        Head("Translation text size: ${tr.toInt()}")
        Slider(tr, { cfg.put("s_tr", it) }, valueRange = 11f..24f)
        Text(if (script == "Indo-Pak") "بِسۡمِ اللهِ الرَّحۡمٰنِ الرَّحِيۡمِ" else "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", Modifier.fillMaxWidth(), fontSize = (ar * fscaleFor(cfg)).sp,
            fontFamily = fontFor(cfg), textAlign = TextAlign.Center, color = qcol, style = TextStyle(shadow = mkShadow(qcol, boldPxS)))
        Text("In the name of Allah, the Most Gracious, the Most Merciful", fontSize = tr.sp)

        Head("Script")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Uthmani", "Indo-Pak").forEach { n -> FilterChip(script == n, { cfg.put("s_script", n) }, { Text(n) }) } }
        val fl = fontList(script)
        Head("Arabic font for $script script (fonts are inside the app)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fl.forEachIndexed { i, f -> FilterChip(cfg.i(fontKey(script), 0).coerceIn(0, fl.size - 1) == i, { cfg.put(fontKey(script), i) }, { Text(f.first) }) } }

        Head("Tajweed colors")
        SwitchRow("Show tajweed colors (Uthmani script only)", cfg.b("s_taj", false)) { cfg.put("s_taj", it) }
        TAJ_LEGEND.forEach { (n, c) -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(c))); Spacer(Modifier.width(8.dp)); Text(n, fontSize = 12.sp) } }
        Text("Colours follow the rules sent by Quran.com and may differ from a printed tajweed mushaf.", fontSize = 11.sp)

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
        SwitchRow("Swipe right for next page (Arabic book style)", cfg.b("s_swipeRtl", true)) { cfg.put("s_swipeRtl", it) }
        SwitchRow("Verse markers in Arabic-Indic digits (off = 1 2 3)", cfg.b("s_indic", false)) { cfg.put("s_indic", it) }
        SwitchRow("Teacher mode (students tab, mark last verse)", cfg.b("s_teacher", false)) { cfg.put("s_teacher", it) }
        SwitchRow("Show translator names", cfg.b("s_tn", false)) { cfg.put("s_tn", it) }
        Text("Choose which items show on the surah screen from the Tools menu at the top of each surah.", fontSize = 12.sp)

        Head("Start in")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("memorize" to "Memorize view", "page" to "Page view", "scroll" to "Scroll view").forEach { (k, n) ->
                FilterChip(cfg.s("s_view", "memorize") == k, { cfg.put("s_view", k) }, { Text(n) }) } }
        SwitchRow("Memorize view shows one page at a time", cfg.b("s_memPage", true)) { cfg.put("s_memPage", it) }
        Head("Lines per page: ${cfg.i("s_lines", 15)}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 8, 10, 15, 20, 30).forEach { n -> FilterChip(cfg.i("s_lines", 15) == n, { cfg.put("s_lines", n) }, { Text("$n") }) } }
        Text("Uthmani script uses the exact printed mushaf pages and lines. This setting is used only for Indo-Pak script or when page data is missing.", fontSize = 12.sp)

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

        Head("About")
        Text("Text, translations and audio come from the Quran.com API. Fonts: SIL Open Font License.", fontSize = 12.sp)
    }
}
