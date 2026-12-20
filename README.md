# Hifz – Quran memorization app (Android)

Kotlin + Jetpack Compose. Data from Quran.com API v4 (cached on device).

## Build
- Android Studio: open the folder, Run.
- GitHub: push to `main`, open **Actions → Build APK**, download `hifz-debug-apk`.

## Tamil word-by-word (optional)
Put a file at `app/src/main/assets/wbw_ta.json`:

    { "1:1:1": "meaning of word 1", "1:1:2": "...", ... }

Key = `surah:ayah:word` (word numbering starts at 1). Shown under the English meaning.
Only add data you have permission to use (confirm the licence with the source).

## Fonts and reciters
- Scripts: Uthmani and Indo-Pak (text from Quran.com API). Fonts in `res/font` (Amiri Quran, Scheherazade New, Noto Naskh Arabic, Noto Nastaliq Urdu) are SIL OFL licensed.
- Reciters: the full list is loaded from Quran.com at runtime; pick one in the app.
