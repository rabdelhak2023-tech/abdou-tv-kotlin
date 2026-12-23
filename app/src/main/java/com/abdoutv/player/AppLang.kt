package com.abdoutv.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection

object AppLang {
    var current by mutableStateOf("ar")

    val isRtl: Boolean get() = current == "ar"
    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    private val daysAr = listOf("الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
    private val daysEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val daysFr = listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")

    fun dayName(dayOfWeekZeroBasedMon: Int): String {
        val idx = dayOfWeekZeroBasedMon.coerceIn(0, 6)
        return when (current) {
            "en" -> daysEn[idx]
            "fr" -> daysFr[idx]
            else -> daysAr[idx]
        }
    }

    fun period(hour24: Int): String {
        return if (current == "ar") {
            if (hour24 >= 12) "م" else "ص"
        } else {
            if (hour24 >= 12) "PM" else "AM"
        }
    }

    fun t(key: String): String = strings[current]?.get(key) ?: strings["ar"]?.get(key) ?: key

    private val strings = mapOf(
        "ar" to mapOf(
            "app_name" to "عبدو تي في",
            "login_title" to "تفعيل البث المباشر",
            "server_url" to "رابط السيرفر (http://domain:port)",
            "username" to "اسم المستخدم (Username)",
            "password" to "كلمة المرور (Password)",
            "login_btn" to "دخول ومشاهدة",
            "main_server" to "السيرفر الرئيسي",
            "groups" to "المجموعات",
            "channels" to "القنوات",
            "favorites" to "❤️ المفضلة",
            "no_channels" to "لا توجد قنوات",
            "general" to "عام",
            "live_broadcast" to "البث المباشر",
            "settings_title" to "إعدادات التطبيق",
            "sub_status_sec" to "حالة الاشتراك والسيرفر الحالي",
            "checking" to "جاري الفحص...",
            "unlimited" to "غير محدود",
            "active" to "نشط (Active)",
            "unknown" to "غير معروف",
            "fetch_failed" to "تعذر جلب الحالة",
            "status" to "الحالة",
            "expiry" to "الانتهاء",
            "connections" to "المتصلون",
            "user_label" to "المستخدم",
            "saved_servers_sec" to "السيرفرات المحفوظة والتبديل",
            "active_badge" to "نشط",
            "add_server" to "إضافة سيرفر ثاني / جديد",
            "edit_server" to "تعديل السيرفر",
            "server_name_hint" to "اسم السيرفر",
            "save_and_run" to "حفظ وتشغيل",
            "cancel" to "إلغاء",
            "save" to "حفظ",
            "delete" to "حذف",
            "lang_sec" to "لغة التطبيق (Language)",
            "theme_sec" to "مظهر ولون التطبيق",
            "theme_dark" to "الوضع الداكن الكلاسيكي (أسود وأحمر)",
            "theme_blue" to "الوضع الليلي الملكي (أزرق داكن)",
            "manage_sec" to "إدارة القنوات والمجموعات",
            "manage_tile" to "ترتيب وحذف وتعديل أسماء القنوات والمجموعات",
            "format_sec" to "صيغة البث الافتراضية",
            "format_ts_sub" to "الأعلى جودة والأسرع في التنقل",
            "format_hls_sub" to "صيغة HLS المتكيفة",
            "aspect_sec" to "حجم شاشة العرض",
            "aspect_fill" to "ملء الشاشة بالكامل (Fill Screen)",
            "aspect_fit" to "الأبعاد الأصلية للقناة (Original Fit)",
            "banner_sec" to "مدة ظهور شريط معلومات القناة",
            "sec_3" to "3 ثوانٍ (سريع)",
            "sec_5" to "5 ثوانٍ (متوسط)",
            "sec_8" to "8 ثوانٍ (طويل)",
            "ua_sec" to "تعريف المشغّل (User-Agent)",
            "sync_sec" to "المزامنة والصيانة",
            "clear_cache" to "مسح الكاش المحلي واستعادة القنوات",
            "logout_all" to "تسجيل الخروج وحذف الكل",
            "search_group" to "ابحث عن مجموعة...",
            "search_channel" to "ابحث عن قناة...",
            "show_all" to "إظهار الكل",
            "hide_all" to "إخفاء الكل",
            "edit_name" to "تعديل الاسم"
        ),
        "en" to mapOf(
            "app_name" to "Abdou TV",
            "login_title" to "Activate Live Stream",
            "server_url" to "Server URL (http://domain:port)",
            "username" to "Username",
            "password" to "Password",
            "login_btn" to "Login & Watch",
            "main_server" to "Main Server",
            "groups" to "Groups",
            "channels" to "Channels",
            "favorites" to "❤️ Favorites",
            "no_channels" to "No channels found",
            "general" to "General",
            "live_broadcast" to "Live Broadcast",
            "settings_title" to "App Settings",
            "sub_status_sec" to "Subscription & Current Server",
            "checking" to "Checking...",
            "unlimited" to "Unlimited",
            "active" to "Active",
            "unknown" to "Unknown",
            "fetch_failed" to "Failed to fetch status",
            "status" to "Status",
            "expiry" to "Expires",
            "connections" to "Connections",
            "user_label" to "User",
            "saved_servers_sec" to "Saved Servers & Switch",
            "active_badge" to "Active",
            "add_server" to "Add Second / New Server",
            "edit_server" to "Edit Server",
            "server_name_hint" to "Server Name",
            "save_and_run" to "Save & Connect",
            "cancel" to "Cancel",
            "save" to "Save",
            "delete" to "Delete",
            "lang_sec" to "App Language",
            "theme_sec" to "App Theme & Color",
            "theme_dark" to "Classic Dark (Black & Red)",
            "theme_blue" to "Royal Night (Deep Blue)",
            "manage_sec" to "Channels & Groups Management",
            "manage_tile" to "Reorder, hide, and rename channels & groups",
            "format_sec" to "Default Stream Format",
            "format_ts_sub" to "Highest quality & fastest zapping",
            "format_hls_sub" to "Adaptive HLS stream",
            "aspect_sec" to "Screen Aspect Ratio",
            "aspect_fill" to "Fill Screen",
            "aspect_fit" to "Original Fit",
            "banner_sec" to "Info Banner Duration",
            "sec_3" to "3 Seconds (Fast)",
            "sec_5" to "5 Seconds (Medium)",
            "sec_8" to "8 Seconds (Long)",
            "ua_sec" to "Player User-Agent",
            "sync_sec" to "Sync & Maintenance",
            "clear_cache" to "Clear Local Cache & Restore Channels",
            "logout_all" to "Logout & Clear All Data",
            "search_group" to "Search group...",
            "search_channel" to "Search channel...",
            "show_all" to "Show All",
            "hide_all" to "Hide All",
            "edit_name" to "Rename"
        ),
        "fr" to mapOf(
            "app_name" to "Abdou TV",
            "login_title" to "Activer le Direct",
            "server_url" to "URL du serveur (http://domain:port)",
            "username" to "Nom d'utilisateur",
            "password" to "Mot de passe",
            "login_btn" to "Connexion et Regarder",
            "main_server" to "Serveur Principal",
            "groups" to "Groupes",
            "channels" to "Chaînes",
            "favorites" to "❤️ Favoris",
            "no_channels" to "Aucune chaîne trouvée",
            "general" to "Général",
            "live_broadcast" to "Diffusion en Direct",
            "settings_title" to "Paramètres",
            "sub_status_sec" to "Abonnement et Serveur Actuel",
            "checking" to "Vérification...",
            "unlimited" to "Illimité",
            "active" to "Actif (Active)",
            "unknown" to "Inconnu",
            "fetch_failed" to "Échec de vérification",
            "status" to "Statut",
            "expiry" to "Expiration",
            "connections" to "Connexions",
            "user_label" to "Utilisateur",
            "saved_servers_sec" to "Serveurs Enregistrés",
            "active_badge" to "Actif",
            "add_server" to "Ajouter un Nouveau Serveur",
            "edit_server" to "Modifier le Serveur",
            "server_name_hint" to "Nom du serveur",
            "save_and_run" to "Enregistrer et Lancer",
            "cancel" to "Annuler",
            "save" to "Enregistrer",
            "delete" to "Supprimer",
            "lang_sec" to "Langue de l'application",
            "theme_sec" to "Thème et Couleur",
            "theme_dark" to "Sombre Classique (Noir et Rouge)",
            "theme_blue" to "Nuit Royale (Bleu Foncé)",
            "manage_sec" to "Gestion des Chaînes et Groupes",
            "manage_tile" to "Trier, masquer et renommer chaînes et groupes",
            "format_sec" to "Format de Flux par Défaut",
            "format_ts_sub" to "Meilleure qualité et zapping rapide",
            "format_hls_sub" to "Flux HLS adaptatif",
            "aspect_sec" to "Format d'Affichage",
            "aspect_fill" to "Plein Écran (Fill Screen)",
            "aspect_fit" to "Taille Originale (Original Fit)",
            "banner_sec" to "Durée de la Bannière Info",
            "sec_3" to "3 Secondes (Rapide)",
            "sec_5" to "5 Secondes (Moyen)",
            "sec_8" to "8 Secondes (Long)",
            "ua_sec" to "User-Agent du Lecteur",
            "sync_sec" to "Synchronisation et Maintenance",
            "clear_cache" to "Vider le Cache et Restaurer",
            "logout_all" to "Déconnexion et Tout Effacer",
            "search_group" to "Rechercher un groupe...",
            "search_channel" to "Rechercher une chaîne...",
            "show_all" to "Tout Afficher",
            "hide_all" to "Tout Masquer",
            "edit_name" to "Renommer"
        )
    )
}
