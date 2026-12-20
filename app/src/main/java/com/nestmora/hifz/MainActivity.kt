package com.nestmora.hifz

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URL

data class Surah(val id: Int, val name: String, val arabic: String, val count: Int)
data class Word(val ar: String, val ind: String, val en: String, val ta: String = "")
data class Ayah(val key: String, val num: Int, val ar: String, val ind: String, val en: String, val ta: String, val words: List<Word>)
data class Reciter(val id: Int, val name: String)

object Api {
    private const val B = "https://api.quran.com/api/v4"
    private suspend fun get(ctx: Context, url: String): JSONObject = withContext(Dispatchers.IO) {
        val f = File(ctx.cacheDir, "c_" + url.hashCode())
        if (f.exists()) return@withContext JSONObject(f.readText())
        val t = URL(url).readText()
        f.writeText(t)
        JSONObject(t)
    }
    private var taCache: Map<String, String>? = null
    // Optional Tamil word-by-word file: assets/wbw_ta.json, {"surah:ayah:word": "meaning"}
    private fun taWords(ctx: Context): Map<String, String> {
        taCache?.let { return it }
        val m = try {
            val j = JSONObject(ctx.assets.open("wbw_ta.json").bufferedReader().readText())
            j.keys().asSequence().associateWith { j.getString(it) }
        } catch (e: Exception) { emptyMap() }
        taCache = m
        return m
    }
    private fun clean(s: String) = Regex("<[^>]*>").replace(s, "").trim()

    suspend fun surahs(ctx: Context): List<Surah> {
        val a = get(ctx, "$B/chapters?language=en").getJSONArray("chapters")
        return (0 until a.length()).map { val o = a.getJSONObject(it)
            Surah(o.getInt("id"), o.getString("name_simple"), o.getString("name_arabic"), o.getInt("verses_count")) }
    }
    // Picks first Tamil translation in the Quran.com list; English = Sahih International (20)
    private suspend fun tamilId(ctx: Context): Int? {
        val a = get(ctx, "$B/resources/translations").getJSONArray("translations")
        for (i in 0 until a.length()) { val o = a.getJSONObject(i)
            if (o.optString("language_name").equals("tamil", true)) return o.getInt("id") }
        return null
    }
    suspend fun ayahs(ctx: Context, id: Int): List<Ayah> {
        val wta = taWords(ctx)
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
                .map { Word(it.optString("text_uthmani"), it.optString("text_indopak"), it.optJSONObject("translation")?.optString("text") ?: "",
                    wta["${o.getString("verse_key")}:${it.optInt("position")}"] ?: "") }
            Ayah(o.getString("verse_key"), o.getInt("verse_number"), o.getString("text_uthmani"), o.optString("text_indopak"), en, tam, words)
        }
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

val INTERVALS = intArrayOf(0, 1, 3, 7, 14, 30)
fun today() = System.currentTimeMillis() / 86400000

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { App() } } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val ctx = LocalContext.current
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var open by remember { mutableStateOf<Surah?>(null) }
    var tab by remember { mutableStateOf(0) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { try { surahs = Api.surahs(ctx) } catch (e: Exception) { err = "Network error: ${e.message}" } }
    open?.let { AyahScreen(it) { open = null }; return }
    Column(Modifier.statusBarsPadding()) {
        TabRow(tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Surahs") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Today") })
        }
        err?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
        if (tab == 0) LazyColumn { items(surahs) { s ->
            ListItem(
                headlineContent = { Text("${s.id}. ${s.name}") },
                supportingContent = { Text("${s.count} ayahs") },
                trailingContent = { Text(s.arabic, fontSize = 22.sp) },
                modifier = Modifier.clickable { open = s })
            HorizontalDivider()
        } } else {
            val prefs = ctx.getSharedPreferences("p", 0)
            val due = remember(tab, open) { prefs.all.filter { it.key.startsWith("due_") && (it.value as Long) <= today() }
                .keys.map { it.removePrefix("due_") }.sortedBy { it.substringBefore(":").toInt() * 1000 + it.substringAfter(":").toInt() } }
            if (due.isEmpty()) Text("Nothing due. Open a surah and start with new ayahs.", Modifier.padding(16.dp))
            LazyColumn { items(due) { k ->
                ListItem(headlineContent = { Text("Review $k") }, supportingContent = { Text("Tap to open surah") },
                    modifier = Modifier.clickable { open = surahs.firstOrNull { it.id == k.substringBefore(":").toInt() } })
                HorizontalDivider()
            } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahScreen(s: Surah, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("p", 0) }
    var ayahs by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var audio by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var err by remember { mutableStateOf<String?>(null) }
    var lang by remember { mutableStateOf("EN") }
    var hide by remember { mutableStateOf(false) }
    var wbw by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf(3) }
    val fonts = remember { listOf<Pair<String, FontFamily?>>(
        "System" to null,
        "Amiri Quran" to FontFamily(Font(R.font.amiri_quran)),
        "Scheherazade" to FontFamily(Font(R.font.scheherazade_new)),
        "Noto Naskh" to FontFamily(Font(R.font.noto_naskh_arabic)),
        "Nastaliq" to FontFamily(Font(R.font.noto_nastaliq_urdu))) }
    var script by remember { mutableStateOf(prefs.getString("script", "Uthmani")!!) }
    var fontIdx by remember { mutableStateOf(prefs.getInt("font", 1)) }
    var reciters by remember { mutableStateOf<List<Reciter>>(emptyList()) }
    var recId by remember { mutableStateOf(prefs.getInt("rec", 7)) }
    var menu by remember { mutableStateOf(false) }
    val family = fonts[fontIdx].second
    fun arabic(a: Ayah) = if (script == "Indo-Pak" && a.ind.isNotEmpty()) a.ind else a.ar
    val box = remember { mutableStateMapOf<String, Int>() }
    val mp = remember { MediaPlayer() }
    DisposableEffect(Unit) { onDispose { mp.release() } }
    LaunchedEffect(s.id, recId) {
        try {
            if (ayahs.isEmpty()) ayahs = Api.ayahs(ctx, s.id)
            audio = try { Api.audio(ctx, s.id, recId) } catch (e: Exception) { emptyMap() }
            reciters = try { Api.reciters(ctx) } catch (e: Exception) { emptyList() }
            ayahs.forEach { box[it.key] = prefs.getInt("box_${it.key}", -1) }
        } catch (e: Exception) { err = "Network error: ${e.message}" }
    }
    fun play(key: String) {
        val u = audio[key] ?: return
        var n = 0
        mp.reset(); mp.setDataSource(u)
        mp.setOnPreparedListener { it.start() }
        mp.setOnCompletionListener { if (++n < repeat) { it.seekTo(0); it.start() } }
        mp.prepareAsync()
    }
    fun rate(key: String, ok: Boolean) {
        val b = if (ok) minOf((box[key] ?: -1) + 1, 5).coerceAtLeast(0) else 0
        box[key] = b
        prefs.edit().putInt("box_$key", b).putLong("due_$key", today() + INTERVALS[b]).apply()
    }
    val memorized = ayahs.isNotEmpty() && ayahs.all { (box[it.key] ?: -1) >= 3 }

    Column(Modifier.statusBarsPadding().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack) { Text("‹ Back") }
            Text("${s.id}. ${s.name}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (memorized) Text("✓ Memorized", color = MaterialTheme.colorScheme.primary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("EN", "TA", "BOTH").forEach { FilterChip(lang == it, { lang = it }, { Text(it) }) }
            FilterChip(hide, { hide = !hide }, { Text("Hide Arabic") })
            FilterChip(wbw, { wbw = !wbw }, { Text("Word by word") })
            FilterChip(false, { repeat = if (repeat >= 10) 1 else repeat + 1 }, { Text("Repeat ×$repeat") })
            FilterChip(false, { script = if (script == "Uthmani") "Indo-Pak" else "Uthmani"
                prefs.edit().putString("script", script).apply()
                if (script == "Indo-Pak" && fontIdx != 4) fontIdx = 4 else if (script == "Uthmani" && fontIdx == 4) fontIdx = 1
                prefs.edit().putInt("font", fontIdx).apply() }, { Text("Script: $script") })
            FilterChip(false, { fontIdx = (fontIdx + 1) % fonts.size; prefs.edit().putInt("font", fontIdx).apply() },
                { Text("Font: ${fonts[fontIdx].first}") })
            Box {
                FilterChip(false, { menu = true }, { Text("Reciter: ${reciters.firstOrNull { it.id == recId }?.name ?: "#$recId"}", maxLines = 1) })
                DropdownMenu(menu, { menu = false }) {
                    reciters.forEach { r -> DropdownMenuItem({ Text(r.name) }, {
                        recId = r.id; prefs.edit().putInt("rec", r.id).apply(); menu = false }) }
                }
            }
        }
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (ayahs.isEmpty() && err == null) CircularProgressIndicator(Modifier.padding(24.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(ayahs, key = { it.key }) { a ->
                var shown by remember(hide) { mutableStateOf(!hide) }
                val b = box[a.key] ?: -1
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text("${a.key}   ${listOf("new", "learning", "learning", "good", "strong", "strong", "strong").get(b + 1)}",
                        style = MaterialTheme.typography.labelMedium)
                    if (wbw && shown) {
                        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                a.words.forEach { w -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (script == "Indo-Pak" && w.ind.isNotEmpty()) w.ind else w.ar, fontSize = 24.sp, fontFamily = family); Text(w.en, fontSize = 11.sp)
                                    if (w.ta.isNotEmpty()) Text(w.ta, fontSize = 11.sp) } }
                            }
                        }
                    } else Text(if (shown) arabic(a) else "• • • tap to reveal • • •", fontSize = 26.sp, lineHeight = if (script == "Indo-Pak") 64.sp else 44.sp, fontFamily = family,
                        textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().clickable { shown = !shown })
                    Spacer(Modifier.height(6.dp))
                    if (lang != "TA") Text(a.en, fontSize = 14.sp)
                    if (lang != "EN") Text(a.ta.ifEmpty { "(Tamil translation not available)" }, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton({ play(a.key) }) { Text("▶ Play") }
                        TextButton({ rate(a.key, true) }) { Text("Recalled") }
                        TextButton({ rate(a.key, false) }) { Text("Forgot") }
                    }
                } }
            }
        }
    }
}
