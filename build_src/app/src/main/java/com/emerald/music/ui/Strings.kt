package com.emerald.music.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** Language choice stored in Prefs: "system", "en" or "ar". */
val LocalLang = staticCompositionLocalOf { "system" }

private val ar: Map<String, String> = mapOf(
    "Home" to "الرئيسية",
    "Library" to "المكتبة",
    "Search" to "بحث",
    "See all" to "عرض الكل",
    "Recently added" to "أضيف حديثًا",
    "Recently played" to "شُغّلت حديثًا",
    "Most played" to "الأكثر تشغيلًا",
    "Albums" to "الألبومات",
    "Artists" to "الفنانون",
    "Folders" to "المجلدات",
    "Playlists" to "قوائم التشغيل",
    "Songs" to "الأغاني",
    "Album" to "ألبوم",
    "Artist" to "فنان",
    "Folder" to "مجلد",
    "Favourites" to "المفضلة",
    "Favourite" to "مفضلة",
    "Add to favourites" to "أضف إلى المفضلة",
    "Remove from favourites" to "إزالة من المفضلة",
    "No favourites yet" to "لا توجد مفضلات بعد",
    "Tap the heart on any song to keep it here." to "اضغط على القلب في أي أغنية لتحفظها هنا.",
    "No music yet" to "لا توجد موسيقى بعد",
    "Copy songs to your phone and pull to rescan from Settings." to "انقل أغانيك إلى الهاتف ثم أعد الفحص من الإعدادات.",
    "Scanning…" to "جاري الفحص…",
    "Rescan" to "إعادة الفحص",
    "Search songs, artists, albums" to "ابحث عن أغنية أو فنان أو ألبوم",
    "Nothing playing" to "لا شيء يعمل الآن",
    "Now playing" to "يُشغّل الآن",
    "NOW PLAYING" to "يُشغّل الآن",
    "Play" to "تشغيل",
    "Play all" to "تشغيل الكل",
    "Play next" to "شغّل التالي",
    "Play pause" to "تشغيل أو إيقاف",
    "Next" to "التالي",
    "Previous" to "السابق",
    "Shuffle" to "عشوائي",
    "Repeat" to "تكرار",
    "Queue" to "قائمة الانتظار",
    "Add to queue" to "أضف إلى قائمة الانتظار",
    "Lyrics" to "الكلمات",
    "Sleep timer" to "مؤقّت النوم",
    "Start 30m" to "ابدأ ٣٠ دقيقة",
    "Cancel timer" to "إلغاء المؤقّت",
    "Stops playback automatically" to "يوقف التشغيل تلقائيًا",
    "Speed" to "السرعة",
    "Playback speed" to "سرعة التشغيل",
    "Sound studio" to "استوديو الصوت",
    "Equalizer" to "موازن الصوت",
    "Bass boost" to "تعزيز الباس",
    "Virtualizer" to "توسيع الصوت",
    "Equalizer presets, bass boost, virtualizer" to "إعدادات جاهزة وتعزيز الباس وتوسيع الصوت",
    "Equalizer, bass boost and virtualizer" to "موازن الصوت وتعزيز الباس وتوسيع الصوت",
    "Audio effects become available once playback starts on this device." to "تظهر مؤثرات الصوت بعد بدء التشغيل على هذا الجهاز.",
    "Enabled automatically for supported formats" to "يعمل تلقائيًا مع الصيغ المدعومة",
    "Crossfade" to "الانتقال التدريجي",
    "Gapless playback" to "تشغيل بدون فواصل",
    "Off" to "إيقاف",
    "On" to "تشغيل",
    "Cancel" to "إلغاء",
    "Save" to "حفظ",
    "Delete" to "حذف",
    "Remove" to "إزالة",
    "Rename" to "إعادة تسمية",
    "Rename playlist" to "إعادة تسمية القائمة",
    "New playlist" to "قائمة جديدة",
    "Playlist name" to "اسم القائمة",
    "Your playlists" to "قوائمك",
    "Empty playlist" to "قائمة فارغة",
    "Playlist not found" to "القائمة غير موجودة",
    "Long-press a song in your library to add it here." to "اضغط مطولًا على أغنية في المكتبة لإضافتها هنا.",
    "Pick a song from your library" to "اختر أغنية من مكتبتك",
    "Create" to "إنشاء",
    "Close" to "إغلاق",
    "Back" to "رجوع",
    "Back 10s" to "رجوع ١٠ ثوان",
    "Forward 10s" to "تقدّم ١٠ ثوان",
    "Open" to "فتح",
    "Sort" to "ترتيب",
    "Name" to "الاسم",
    "Duration" to "المدة",
    "Date added" to "تاريخ الإضافة",
    "It may have been deleted." to "ربما تم حذفه.",
    "Emerald Music" to "إميرالد ميوزيك",
    "Settings" to "الإعدادات",
    "Dark theme" to "الوضع الداكن",
    "Deep black and charcoal with emerald accents" to "أسود عميق مع لمسات زمردية",
    "Move up" to "تحريك لأعلى",
    "Move down" to "تحريك لأسفل",
    "Track" to "مقطع",
    "Band" to "نطاق",
    "Language" to "اللغة",
    "System language" to "لغة الجهاز",
    "English" to "الإنجليزية",
    "Arabic" to "العربية",
    "Updates" to "التحديثات",
    "Check for updates" to "التحقق من التحديثات",
    "Update available" to "يوجد تحديث جديد",
    "Update now" to "حدّث الآن",
    "Downloading…" to "جاري التنزيل…",
    "Version" to "الإصدار",
    "You have the latest version" to "أنت على آخر إصدار",
    "Could not check for updates" to "تعذّر التحقق من التحديثات",
    "Later" to "لاحقًا",
    "New version available" to "إصدار جديد متاح",
    "Install" to "تثبيت",
    "Allow installs from this app, then tap Install again." to "اسمح بالتثبيت من هذا التطبيق ثم اضغط تثبيت مرة أخرى.",
    "Retry" to "إعادة المحاولة",
    "What's new" to "ما الجديد",
    "not scanned yet" to "لم يتم الفحص بعد",
    "Not running" to "غير مُشغّل",
    "Local playback only. No account, no tracking, nothing leaves your phone." to "تشغيل محلي فقط. بدون حساب، بدون تتبع، ولا شيء يخرج من هاتفك.",
    "Download failed" to "فشل التنزيل",
    "Could not reach the update server" to "تعذّر الوصول لسيرفر التحديثات",
    "last scan found" to "آخر فحص وجد"
)

/** Translate a UI string into the active language. */
@Composable
fun s(en: String): String {
    if (!arabic()) return en
    return ar[en] ?: en
}

@Composable
fun arabic(): Boolean {
    val choice = LocalLang.current
    if (choice == "ar") return true
    if (choice == "en") return false
    val langs = LocalConfiguration.current.locales
    val code = if (langs.isEmpty) "" else langs[0].language
    return code == "ar"
}

@Composable
fun songsText(n: Int): String = if (arabic()) "$n أغنية" else if (n == 1) "1 song" else "$n songs"

@Composable
fun albumsText(n: Int): String = if (arabic()) "$n ألبوم" else if (n == 1) "1 album" else "$n albums"

@Composable
fun playsText(n: Int): String = if (arabic()) "$n تشغيل" else if (n == 1) "1 play" else "$n plays"

@Composable
fun secondsText(n: Int): String =
    if (arabic()) "$n ثانية انتقال بين الأغاني" else "$n seconds fade between tracks"

@Composable
fun minutesText(n: Int): String = if (arabic()) "$n دقيقة" else "$n minutes"

@Composable
fun AppLocale(lang: String, content: @Composable () -> Unit) {
    val dir = if (lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    val resolved = if (lang == "system") {
        val code = LocalConfiguration.current.locales.let { if (it.isEmpty) "" else it[0].language }
        if (code == "ar") "ar" else "en"
    } else lang
    val direction = if (resolved == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLang provides lang, LocalLayoutDirection provides direction) {
        content()
    }
}
