package com.abdoutv.player

import androidx.compose.ui.unit.LayoutDirection

object AppLang {
    var current: String = "ar"

    val isRtl: Boolean
        get() = current == "ar"

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    private val strings: Map<String, Map<String, String>> = mapOf(
        "app_name" to mapOf("ar" to "عبدو تي في", "en" to "Abdou TV", "fr" to "Abdou TV"),
        "login_sub" to mapOf("ar" to "أدخل بيانات اشتراك Xtream Codes", "en" to "Enter your Xtream Codes subscription", "fr" to "Entrez votre abonnement Xtream Codes"),
        "server_name_hint" to mapOf("ar" to "اسم السيرفر (اختياري)", "en" to "Server Name (Optional)", "fr" to "Nom du serveur (Optionnel)"),
        "server_url" to mapOf("ar" to "رابط السيرفر (Host URL)", "en" to "Server URL (Host)", "fr" to "URL du serveur (Hôte)"),
        "username" to mapOf("ar" to "اسم المستخدم (Username)", "en" to "Username", "fr" to "Nom d'utilisateur"),
        "password" to mapOf("ar" to "كلمة المرور (Password)", "en" to "Password", "fr" to "Mot de passe"),
        "connect_btn" to mapOf("ar" to "اتصال وتشغيل البث", "en" to "Connect & Watch", "fr" to "Se connecter et regarder"),
        "fill_all" to mapOf("ar" to "يرجى ملء الرابط واسم المستخدم وكلمة المرور", "en" to "Please fill URL, username and password", "fr" to "Veuillez remplir l'URL, le nom et le mot de passe"),
        "conn_failed" to mapOf("ar" to "تعذّر الاتصال بالسيرفر، تأكد من البيانات", "en" to "Connection failed, check credentials", "fr" to "Échec de connexion, vérifiez vos identifiants"),
        "groups" to mapOf("ar" to "المجموعات", "en" to "Groups", "fr" to "Groupes"),
        "favorites" to mapOf("ar" to "★ المفضلة", "en" to "★ Favorites", "fr" to "★ Favoris"),
        "no_channels" to mapOf("ar" to "لا توجد قنوات", "en" to "No channels", "fr" to "Aucune chaîne"),
        "no_signal" to mapOf("ar" to "لا توجد إشارة", "en" to "No Signal", "fr" to "Aucun signal"),
        "server_expired" to mapOf("ar" to "انتهت صلاحية السيرفر", "en" to "Server Expired", "fr" to "Abonnement expiré"),
        "no_internet" to mapOf("ar" to "لا يوجد إنترنت", "en" to "No Internet Connection", "fr" to "Pas de connexion Internet"),
        "live_broadcast" to mapOf("ar" to "بث مباشر", "en" to "Live Broadcast", "fr" to "Diffusion en direct"),
        "settings_title" to mapOf("ar" to "إعدادات عبدو تي في", "en" to "Abdou TV Settings", "fr" to "Paramètres Abdou TV"),
        "saved_servers_sec" to mapOf("ar" to "السيرفرات المحفوظة والاشتراك", "en" to "Saved Servers & Subscription", "fr" to "Serveurs enregistrés et abonnement"),
        "add_server" to mapOf("ar" to "إضافة سيرفر جديد", "en" to "Add New Server", "fr" to "Ajouter un serveur"),
        "edit_server" to mapOf("ar" to "تعديل بيانات السيرفر", "en" to "Edit Server Details", "fr" to "Modifier le serveur"),
        "save_and_run" to mapOf("ar" to "حفظ وتشغيل", "en" to "Save & Connect", "fr" to "Enregistrer et lancer"),
        "save" to mapOf("ar" to "حفظ", "en" to "Save", "fr" to "Enregistrer"),
        "cancel" to mapOf("ar" to "إلغاء", "en" to "Cancel", "fr" to "Annuler"),
        "status" to mapOf("ar" to "الحالة", "en" to "Status", "fr" to "Statut"),
        "expiry" to mapOf("ar" to "الانتهاء", "en" to "Expiry", "fr" to "Expiration"),
        "active" to mapOf("ar" to "نشط", "en" to "Active", "fr" to "Actif"),
        "unlimited" to mapOf("ar" to "غير محدود", "en" to "Unlimited", "fr" to "Illimité"),
        "checking" to mapOf("ar" to "جاري الفحص...", "en" to "Checking...", "fr" to "Vérification..."),
        "fetch_failed" to mapOf("ar" to "تعذر جلب الحالة", "en" to "Unable to fetch status", "fr" to "Impossible de récupérer le statut"),
        "lang_sec" to mapOf("ar" to "لغة التطبيق", "en" to "App Language", "fr" to "Langue de l'application"),
        "theme_sec" to mapOf("ar" to "الثيم والمظهر", "en" to "Theme & Appearance", "fr" to "Thème et apparence"),
        "theme_dark" to mapOf("ar" to "الداكن الكلاسيكي (أحمر)", "en" to "Classic Dark (Red)", "fr" to "Sombre Classique (Rouge)"),
        "theme_blue" to mapOf("ar" to "الليلي الملكي (أزرق)", "en" to "Royal Night (Blue)", "fr" to "Nuit Royale (Bleu)"),
        "format_sec" to mapOf("ar" to "صيغة البث", "en" to "Stream Format", "fr" to "Format de diffusion"),
        "format_ts_sub" to mapOf("ar" to "الأسرع والأكثر استقراراً", "en" to "Fastest & most stable", "fr" to "Le plus rapide et stable"),
        "format_hls_sub" to mapOf("ar" to "متوافق مع الشبكات المتقطعة", "en" to "Best for unstable networks", "fr" to "Idéal pour réseaux instables"),
        "aspect_sec" to mapOf("ar" to "حجم شاشة العرض", "en" to "Screen Aspect Ratio", "fr" to "Format d'écran"),
        "aspect_fill" to mapOf("ar" to "ملء الشاشة بالكامل (Fill)", "en" to "Full Screen Stretch (Fill)", "fr" to "Plein écran étiré (Fill)"),
        "aspect_fit" to mapOf("ar" to "الأبعاد الأصلية (Fit)", "en" to "Original Aspect (Fit)", "fr" to "Format d'origine (Fit)"),
        "banner_sec" to mapOf("ar" to "مدة ظهور شريط المعلومات", "en" to "Info Banner Duration", "fr" to "Durée de la bannière info"),
        "sec_3" to mapOf("ar" to "3 ثوانٍ", "en" to "3 Seconds", "fr" to "3 Secondes"),
        "sec_5" to mapOf("ar" to "5 ثوانٍ", "en" to "5 Seconds", "fr" to "5 Secondes"),
        "sec_8" to mapOf("ar" to "8 ثوانٍ", "en" to "8 Seconds", "fr" to "8 Secondes"),
        "sec_10" to mapOf("ar" to "10 ثوانٍ", "en" to "10 Seconds", "fr" to "10 Secondes"),
        "ua_sec" to mapOf("ar" to "تعريف المشغّل (User-Agent)", "en" to "Player User-Agent", "fr" to "Agent utilisateur (User-Agent)"),
        "manage_sec" to mapOf("ar" to "إدارة المحتوى", "en" to "Content Management", "fr" to "Gestion du contenu"),
        "manage_tile" to mapOf("ar" to "إخفاء وإظهار المجموعات والقنوات", "en" to "Hide & Show Groups and Channels", "fr" to "Masquer et afficher groupes et chaînes"),
        "manage_fav_sec" to mapOf("ar" to "إدارة قنوات المفضلة", "en" to "Manage Favorite Channels", "fr" to "Gérer les chaînes favorites"),
        "manage_fav_sub" to mapOf("ar" to "حذف القنوات من المفضلة الموحدة", "en" to "Remove channels from global favorites", "fr" to "Supprimer des chaînes des favoris"),
        "no_favs_yet" to mapOf("ar" to "لا توجد قنوات في المفضلة حالياً", "en" to "No favorite channels yet", "fr" to "Aucune chaîne favorite pour le moment"),
        "sync_sec" to mapOf("ar" to "المزامنة والحساب", "en" to "Sync & Account", "fr" to "Synchronisation et compte"),
        "clear_cache" to mapOf("ar" to "تحديث القنوات ومسح الكاش", "en" to "Refresh Channels & Clear Cache", "fr" to "Actualiser les chaînes et vider le cache"),
        "logout_all" to mapOf("ar" to "تسجيل الخروج وحذف الكل", "en" to "Logout & Delete All", "fr" to "Déconnexion et tout supprimer"),
        "manage_title" to mapOf("ar" to "إدارة المجموعات والقنوات", "en" to "Manage Groups & Channels", "fr" to "Gérer les groupes et chaînes"),
        "all_groups" to mapOf("ar" to "كل المجموعات", "en" to "All Groups", "fr" to "Tous les groupes"),
        "search_hint" to mapOf("ar" to "ابحث عن مجموعة أو قناة...", "en" to "Search group or channel...", "fr" to "Rechercher un groupe ou une chaîne...")
    )

    private val days: Map<String, List<String>> = mapOf(
        "ar" to listOf("الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"),
        "en" to listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
        "fr" to listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")
    )

    fun t(key: String): String = strings[key]?.get(current) ?: strings[key]?.get("ar") ?: key

    fun dayName(monZeroIdx: Int): String = (days[current] ?: days["ar"]!!)[monZeroIdx.coerceIn(0, 6)]

    fun period(hour24: Int): String {
        val isAm = hour24 < 12
        return when (current) {
            "en" -> if (isAm) "AM" else "PM"
            "fr" -> if (isAm) "Matin" else "Soir"
            else -> if (isAm) "صباحاً" else "مساءً"
        }
    }
}
