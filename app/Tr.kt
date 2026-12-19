package com.sayari.mohamed.musicplayer.util

/**
 * نظام الترجمة: النصوص مكتوبة بالعربية في الكود، وتُترجم وقت العرض.
 * - الترجمة الحرفية تنطبق على النص كاملًا (مع تجاهل الرموز في أوله).
 * - قواعد ديناميكية تنطبق على أنماط فيها أرقام أو «» فقط.
 * @author SAYARI Mohamed
 */
object Tr {
    @Volatile var lang = "ar"

    private val arabic = Regex("[\u0600-\u06FF]")
    private val prefixRx = Regex("^([^\\p{L}\\p{N}]*)(.*)$", RegexOption.DOT_MATCHES_ALL)
    private val exact = HashMap<String, Array<String>>()
    private val rules = ArrayList<Triple<Regex, String, String>>()

    private val cache = object : LinkedHashMap<String, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > 2000
    }

    private fun e(ar: String, fr: String, en: String) {
        exact[ar] = arrayOf(fr, en)
    }

    private fun r(rx: String, fr: String, en: String) {
        rules.add(Triple(Regex(rx), fr, en))
    }

    fun t(s: CharSequence?): CharSequence? = if (s is String) t(s) else s

    fun t(s: String): String {
        if (lang == "ar" || s.isEmpty() || !arabic.containsMatchIn(s)) return s
        val key = "$lang|$s"
        cache[key]?.let { return it }
        val idx = if (lang == "fr") 0 else 1
        var out: String
        val direct = exact[s]
        if (direct != null) out = direct[idx]
        else {
            val m = prefixRx.matchEntire(s)
            val pre = m?.groupValues?.get(1) ?: ""
            val rest = m?.groupValues?.get(2) ?: s
            val ex2 = if (pre.isNotEmpty()) exact[rest] else null
            if (ex2 != null) out = pre + ex2[idx]
            else {
                out = s
                for ((rx, fr, en) in rules) out = rx.replace(out, if (idx == 0) fr else en)
            }
        }
        cache[key] = out
        return out
    }

    init {
        r("""سيتوقف التشغيل بعد (\d+) دقيقة""", "La lecture s'arrêtera dans \$1 min", "Playback will stop in \$1 min")
        r("""من (\d+) أغنية معروضة""", "sur \$1 titres affichés", "of \$1 songs shown")
        r("""قائمة الانتظار \((\d+)\)""", "File d'attente (\$1)", "Queue (\$1)")
        r("""المجلدات \((\d+)\)""", "Dossiers (\$1)", "Folders (\$1)")
        r("""قوائمي \((\d+)\)""", "Mes playlists (\$1)", "My playlists (\$1)")
        r("""عرض كل الروابط \((\d+)\)""", "Voir tous les liens (\$1)", "View all links (\$1)")
        r("""(\d+) رابط \(حتى (\d+)\)""", "\$1 liens (max \$2)", "\$1 links (up to \$2)")
        r("""(\d+) رابط محفوظ""", "\$1 liens enregistrés", "\$1 saved links")
        r("""(\d+) أغنية — لا تظهر إلا من هنا""", "\$1 titres — visibles ici uniquement", "\$1 songs — visible only here")
        r("""(\d+) أغنية حاليًا""", "\$1 titres actuellement", "\$1 songs right now")
        r("""أُضيفت (\d+) إلى المفضلة""", "\$1 ajoutés aux favoris", "\$1 added to favorites")
        r("""أُضيفت (\d+) إلى «(.*)»""", "\$1 ajoutés à «\$2»", "\$1 added to «\$2»")
        r("""نُقلت (\d+) إلى «(.*)»""", "\$1 déplacés vers «\$2»", "\$1 moved to «\$2»")
        r("""أُخفيت (\d+) — تجدها في الإعدادات ← الأغاني المخفية""",
            "\$1 masqués — retrouvez-les dans Réglages ← Titres masqués",
            "\$1 hidden — find them in Settings ← Hidden songs")
        r("""أُظهرت (\d+)""", "\$1 affichés", "\$1 unhidden")
        r("""أُضيفت إلى «(.*)»""", "Ajouté à «\$1»", "Added to «\$1»")
        r("""تم إنشاء «(.*)»""", "«\$1» créé", "«\$1» created")
        r("""تم الدمج في «(.*)»""", "Fusionné dans «\$1»", "Merged into «\$1»")
        r("""دمج «(.*)» في""", "Fusionner «\$1» dans", "Merge «\$1» into")
        r("""إزالة «(.*)» من السجل؟""", "Retirer «\$1» de l'historique ?", "Remove «\$1» from history?")
        r("""حذف المجلد «(.*)»؟ ستعود أغانيه إلى تصنيفها الأصلي""",
            "Supprimer le dossier «\$1» ? Ses titres retrouveront leur classement d'origine",
            "Delete folder «\$1»? Its songs go back to their original category")
        r("""حذف القائمة «(.*)»؟""", "Supprimer la playlist «\$1» ?", "Delete playlist «\$1»?")
        r("""(.*) \(نسخة( \d+)?\)""", "\$1 (copie\$2)", "\$1 (copy\$2)")
        r("""أقل من (\d+) دقائق""", "Moins de \$1 min", "Under \$1 min")
        r("""من (\d+) إلى (\d+) دقائق""", "De \$1 à \$2 min", "\$1 to \$2 min")
        r("""أكثر من (\d+) دقائق""", "Plus de \$1 min", "Over \$1 min")
        r("""(\d+) س (\d+) د(?![\u0600-\u06FF])""", "\$1 h \$2 min", "\$1 h \$2 min")
        r("""(\d+) دقيقة""", "\$1 min", "\$1 min")
        r("""(\d+) د(?![\u0600-\u06FF])""", "\$1 min", "\$1 min")
        r("""(\d+) محدد""", "\$1 sélectionné(s)", "\$1 selected")
        r("""(\d+) أغنية""", "\$1 titres", "\$1 songs")
        r("""(\d+) مجلد""", "\$1 dossiers", "\$1 folders")
        r("""الإصدار (\S+)""", "Version \$1", "Version \$1")
        r("""فنان غير معروف""", "Artiste inconnu", "Unknown artist")
        r("""ألبوم غير معروف""", "Album inconnu", "Unknown album")
        r("""بدون عنوان""", "Sans titre", "Untitled")

        e("الافتراضي", "Par défaut", "Default")
        e("العنوان", "Titre", "Title")
        e("الفنان", "Artiste", "Artist")
        e("الأحدث", "Plus récent", "Newest")
        e("الأكثر تشغيلًا", "Plus écouté", "Most played")
        e("المدة", "Durée", "Duration")
        e("تحديد الكل", "Tout sélectionner", "Select all")
        e("إلغاء الكل", "Tout désélectionner", "Deselect all")
        e("ابحث عن أغنية أو فنان", "Rechercher un titre ou un artiste", "Search a song or artist")
        e("تشغيل", "Lire", "Play")
        e("مفضلة", "Favori", "Favorite")
        e("قائمة", "Playlist", "Playlist")
        e("نقل", "Déplacer", "Move")
        e("إزالة", "Retirer", "Remove")
        e("إخفاء", "Masquer", "Hide")
        e("إظهار", "Afficher", "Unhide")
        e("قيد التشغيل", "En lecture", "Now playing")
        e("أُزيلت من المفضلة", "Retiré des favoris", "Removed from favorites")
        e("إلغاء", "Annuler", "Cancel")
        e("مجلد جديد", "Nouveau dossier", "New folder")
        e("إنشاء", "Créer", "Create")
        e("نقل إلى", "Déplacer vers", "Move to")
        e("قائمة جديدة", "Nouvelle playlist", "New playlist")
        e("إضافة إلى قائمة", "Ajouter à une playlist", "Add to playlist")
        e("الاسم موجود مسبقًا", "Ce nom existe déjà", "Name already exists")
        e("حذف", "Supprimer", "Delete")
        e("حفظ", "Enregistrer", "Save")
        e("استعادة", "Restaurer", "Restore")
        e("تشغيل الكل", "Tout lire", "Play all")
        e("عشوائي", "Aléatoire", "Shuffle")
        e("إضافة إلى المفضلة", "Ajouter aux favoris", "Add to favorites")
        e("إزالة من المفضلة", "Retirer des favoris", "Remove from favorites")
        e("إضافة إلى قائمة تشغيل", "Ajouter à une playlist", "Add to playlist")
        e("نقل إلى مجلد", "Déplacer vers un dossier", "Move to folder")
        e("تعديل المعلومات والغلاف", "Modifier infos et pochette", "Edit info and cover")
        e("إظهار في القوائم", "Afficher dans les listes", "Show in lists")
        e("إخفاء من القوائم", "Masquer des listes", "Hide from lists")
        e("تحريك للأعلى", "Monter", "Move up")
        e("تحريك للأسفل", "Descendre", "Move down")
        e("إزالة من القائمة", "Retirer de la liste", "Remove from list")
        e("إلغاء المؤقت", "Annuler la minuterie", "Cancel timer")
        e("مؤقت النوم", "Minuterie de sommeil", "Sleep timer")
        e("أُلغي المؤقت", "Minuterie annulée", "Timer cancelled")
        e("غير معروف", "Inconnu", "Unknown")
        e("اسمح بالوصول إلى الملفات الصوتية من الإعدادات", "Autorisez l'accès aux fichiers audio dans les réglages", "Allow access to audio files in Settings")
        e("لا توجد ملفات MP3 على الجهاز بعد", "Aucun fichier MP3 sur l'appareil", "No MP3 files on this device yet")
        e("المجلدات", "Dossiers", "Folders")
        e("أُضيفت مؤخرًا", "Ajoutés récemment", "Recently added")
        e("استمعت مؤخرًا", "Écoutés récemment", "Recently played")
        e("الأكثر استماعًا", "Les plus écoutés", "Most listened")
        e("كل الأغاني", "Tous les titres", "All songs")
        e("استكشف", "Explorer", "Explore")
        e("تصفّح حسب المدة أو الفنان", "Parcourir par durée ou artiste", "Browse by length or artist")
        e("حسب مدة الأغنية", "Par durée", "By song length")
        e("الفنانون", "Artistes", "Artists")
        e("الألبومات", "Albums", "Albums")
        e("المكتبة", "Bibliothèque", "Library")
        e("روابط YouTube", "Liens YouTube", "YouTube links")
        e("فارغ", "Vide", "Empty")
        e("لا توجد مجلدات بعد", "Aucun dossier", "No folders yet")
        e("قوائم التشغيل", "Playlists", "Playlists")
        e("المفضلة وقوائمك الخاصة", "Favoris et vos playlists", "Favorites and your playlists")
        e("المفضلة", "Favoris", "Favorites")
        e("قوائم ذكية", "Listes intelligentes", "Smart lists")
        e("أعلى 50 حسب عدد مرات التشغيل", "Top 50 par nombre d'écoutes", "Top 50 by play count")
        e("أُضيفت حديثًا", "Ajoutés récemment", "Recently added")
        e("أحدث 50 أغنية على جهازك", "50 derniers titres de votre appareil", "Latest 50 songs on your device")
        e("منسيّة", "Oubliés", "Forgotten")
        e("أغانٍ لم تسمعها منذ مدة", "Titres non écoutés depuis longtemps", "Songs you haven't played in a while")
        e("أنشئ قائمة، أو حدّد أغاني بنقر مطوّل ثم اختر «＋ قائمة»",
            "Créez une playlist, ou maintenez appuyé sur des titres puis choisissez «＋ Playlist»",
            "Create a playlist, or long-press songs and choose «＋ Playlist»")
        e("الإعدادات", "Réglages", "Settings")
        e("غير مفعّل", "Désactivée", "Off")
        e("التشغيل", "Lecture", "Playback")
        e("متوقف", "Désactivé", "Off")
        e("خفيف", "Léger", "Light")
        e("متوسط", "Moyen", "Medium")
        e("قوي", "Fort", "Strong")
        e("الصوت", "Son", "Sound")
        e("المعادل الصوتي", "Égaliseur", "Equalizer")
        e("تعزيز الباص", "Renfort des basses", "Bass boost")
        e("سرعة التشغيل", "Vitesse de lecture", "Playback speed")
        e("تلاشي بين الأغاني", "Fondu entre les titres", "Fade between songs")
        e("تطبيع مستوى الصوت (ReplayGain)", "Normalisation du volume (ReplayGain)", "Volume normalization (ReplayGain)")
        e("المظهر", "Apparence", "Appearance")
        e("ثيم ديناميكي من غلاف الأغنية", "Thème dynamique selon la pochette", "Dynamic theme from cover art")
        e("الخصوصية", "Confidentialité", "Privacy")
        e("الأغاني المخفية", "Titres masqués", "Hidden songs")
        e("النسخ الاحتياطي", "Sauvegarde", "Backup")
        e("حفظ نسخة احتياطية", "Enregistrer une sauvegarde", "Save a backup")
        e("المفضلة والقوائم والمجلدات والإحصائيات", "Favoris, playlists, dossiers et statistiques", "Favorites, playlists, folders and stats")
        e("استعادة نسخة احتياطية", "Restaurer une sauvegarde", "Restore a backup")
        e("يستبدل بياناتك الحالية", "Remplace vos données actuelles", "Replaces your current data")
        e("إعادة مسح الأغاني", "Réanalyser les titres", "Rescan songs")
        e("جارٍ المسح…", "Analyse en cours…", "Scanning…")
        e("مسح إحصائيات الاستماع", "Effacer les statistiques d'écoute", "Clear listening stats")
        e("الأكثر استماعًا وما استمعت مؤخرًا", "Les plus écoutés et récents", "Most listened and recently played")
        e("مسح الإحصائيات؟", "Effacer les statistiques ?", "Clear stats?")
        e("مسح", "Effacer", "Clear")
        e("تم المسح", "Effacé", "Cleared")
        e("نتائج البحث", "Résultats", "Search results")
        e("لا توجد نتائج", "Aucun résultat", "No results")
        e("منسيّة منذ مدة", "Oubliés depuis longtemps", "Forgotten for a while")
        e("المجلد فارغ — حدّد أغاني بنقر مطوّل ثم اختر «نقل»",
            "Dossier vide — maintenez appuyé sur des titres puis choisissez «Déplacer»",
            "Empty folder — long-press songs and choose «Move»")
        e("لم تضف أي أغنية إلى المفضلة بعد", "Aucun favori pour l'instant", "No favorites yet")
        e("لا توجد أغانٍ مخفية — أخفِ أغنية من قائمتها ⋮ أو بالتحديد المطوّل",
            "Aucun titre masqué — masquez-en un via ⋮ ou la sélection longue",
            "No hidden songs — hide one from its ⋮ menu or by long-press selection")
        e("القائمة فارغة — حدّد أغاني بنقر مطوّل ثم اختر «＋ قائمة»",
            "Playlist vide — maintenez appuyé sur des titres puis «＋ Playlist»",
            "Empty playlist — long-press songs then «＋ Playlist»")
        e("لا توجد أغانٍ هنا", "Aucun titre ici", "No songs here")
        e("الكل", "Tous", "All")
        e("يعمل الصوت أثناء بقاء التطبيق مفتوحًا فقط (قيد من YouTube)",
            "Le son ne joue que lorsque l'app est ouverte (limite de YouTube)",
            "Audio plays only while the app is open (a YouTube restriction)")
        e("رابط YouTube", "Lien YouTube", "YouTube link")
        e("رابط YouTube غير صالح", "Lien YouTube invalide", "Invalid YouTube link")
        e("لا يوجد رابط YouTube صالح في المحتوى المشارك", "Aucun lien YouTube valide dans le contenu partagé", "No valid YouTube link in the shared content")
        e("تشغيل عشوائي", "Lecture aléatoire", "Shuffle play")
        e("القائمة فارغة", "La playlist est vide", "The playlist is empty")
        e("إعادة تسمية", "Renommer", "Rename")
        e("اسم جديد", "Nouveau nom", "New name")
        e("نسخ", "Dupliquer", "Duplicate")
        e("دمج في قائمة أخرى", "Fusionner dans une autre playlist", "Merge into another playlist")
        e("تشغيل الآن", "Lire maintenant", "Play now")
        e("قائمة YouTube", "Playlist YouTube", "YouTube playlist")
        e("قائمة تشغيل YouTube", "Playlist YouTube", "YouTube playlist")
        e("فيديو YouTube", "Vidéo YouTube", "YouTube video")
        e("تشغيل رابط YouTube", "Lire un lien YouTube", "Play a YouTube link")
        e("الصق رابط فيديو أو قائمة تشغيل", "Collez un lien de vidéo ou de playlist", "Paste a video or playlist link")
        e("السجل الكامل", "Historique complet", "Full history")
        e("رابط جديد", "Nouveau lien", "New link")
        e("لا توجد روابط محفوظة بعد", "Aucun lien enregistré", "No saved links yet")
        e("تغيير الغلاف", "Changer la pochette", "Change cover")
        e("تعديل المعلومات", "Modifier les infos", "Edit info")
        e("استعادة الأصل", "Rétablir l'original", "Restore original")
        e("تعذّر قراءة الصورة", "Impossible de lire l'image", "Couldn't read the image")
        e("تم تغيير الغلاف", "Pochette modifiée", "Cover changed")
        e("الكلمات", "Paroles", "Lyrics")
        e("جارٍ التحميل…", "Chargement…", "Loading…")
        e("لا توجد كلمات لهذه الأغنية\nاضغط 📂 لاستيراد ملف .lrc",
            "Pas de paroles pour ce titre\nAppuyez sur 📂 pour importer un fichier .lrc",
            "No lyrics for this song\nTap 📂 to import an .lrc file")
        e("الملف لا يحتوي كلمات", "Le fichier ne contient pas de paroles", "The file has no lyrics")
        e("تم استيراد الكلمات", "Paroles importées", "Lyrics imported")
        e("تعذّر قراءة الملف", "Impossible de lire le fichier", "Couldn't read the file")
        e("مفعّل ●", "Activé ●", "On ●")
        e("متوقف ○", "Désactivé ○", "Off ○")
        e("تم حفظ النسخة الاحتياطية", "Sauvegarde enregistrée", "Backup saved")
        e("تعذّر حفظ الملف", "Impossible d'enregistrer le fichier", "Couldn't save the file")
        e("استعادة النسخة؟ ستُستبدل المفضلة والقوائم والمجلدات والإحصائيات الحالية",
            "Restaurer la sauvegarde ? Vos favoris, playlists, dossiers et statistiques actuels seront remplacés",
            "Restore backup? Your current favorites, playlists, folders and stats will be replaced")
        e("تمت الاستعادة", "Restauration terminée", "Restored")
        e("ملف النسخة غير صالح", "Fichier de sauvegarde invalide", "Invalid backup file")
        e("قصيرة", "Courts", "Short")
        e("متوسطة", "Moyens", "Medium")
        e("طويلة", "Longs", "Long")
        e("طويلة جدًا", "Très longs", "Very long")
        e("أغانٍ قصيرة", "Titres courts", "Short songs")
        e("أغانٍ متوسطة", "Titres moyens", "Medium songs")
        e("أغانٍ طويلة", "Titres longs", "Long songs")
        e("أغانٍ طويلة جدًا", "Titres très longs", "Very long songs")
        e("عادي", "Normal", "Flat")
        e("روك", "Rock", "Rock")
        e("بوب", "Pop", "Pop")
        e("صوت بشري", "Voix", "Vocal")
        e("جاز", "Jazz", "Jazz")
        e("كلاسيك", "Classique", "Classical")
        e("هيب هوب", "Hip-hop", "Hip-hop")
        e("إلكتروني", "Électro", "Electronic")
        e("يستبدل", "Remplace", "Replaces")
    }
}
