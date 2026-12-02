package com.example.bubblelevel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class OrientationState(
    val pitch: Float = 0f,
    val roll: Float = 0f,
    val wallAngle: Float = 0f,
    val offLevel: Float = 0f,
    val isLevel: Boolean = false
)

enum class LevelMode { SURFACE, WALL }
enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppStrings(
    val level: String = "LEVEL",
    val surface: String = "SURFACE",
    val wall: String = "WALL",
    val pitch: String = "PITCH",
    val roll: String = "ROLL",
    val angle: String = "ANGLE",
    val offLevel: String = "OFF-LEVEL",
    val calibrated: String = "LEVEL CALIBRATED",
    val failed: String = "CALIBRATION FAILED",
    val reset: String = "CALIBRATION RESET",
    val settings: String = "SETTINGS",
    val keepScreenOn: String = "Keep Screen On",
    val rotateScreen: String = "Rotate Screen",
    val soundAlert: String = "Sound Alert",
    val vibrationAlert: String = "Vibration Alert",
    val language: String = "Language",
    val colorTheme: String = "Color Theme",
    val dark: String = "Dark",
    val light: String = "Light",
    val system: String = "System",
    val calibrate: String = "Calibrate",
    val flashlight: String = "Flashlight",
    val lock: String = "Lock",
    val ruler: String = "Ruler",
    val menu: String = "Menu",
    val back: String = "Back",
    val rulerTitle: String = "RULER",
    val cm: String = "CM",
    val inch: String = "INCH",
    val levelPill: String = "LEVEL"
)

class BubbleLevelViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    val availableLanguages = listOf(
        "Bulgarian", "Chinese Simplified", "Chinese Traditional", "Czech", "Danish",
        "Dutch", "English", "Estonian", "Filipino", "Finnish", "French", "German",
        "Greek", "Hindi", "Hungarian", "Indonesian", "Italian", "Japanese", "Korean",
        "Latvian", "Lithuanian", "Polish", "Portuguese", "Romanian", "Russian",
        "Serbian", "Slovak", "Spanish", "Swedish", "Thai", "Turkish", "Ukrainian",
        "Vietnamese"
    )

    private val _currentLanguage = MutableStateFlow("English")
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.DARK)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    val strings: StateFlow<AppStrings> = _currentLanguage.map { 
        getStringsForLanguage(it) 
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), getStringsForLanguage("English"))

    private fun getStringsForLanguage(lang: String): AppStrings {
        return when (lang) {
            "German" -> AppStrings(
                level = "LIBELLE", surface = "FLÄCHE", wall = "WAND",
                pitch = "NEIGUNG", roll = "ROLLEN", angle = "WINKEL", offLevel = "ABWEICHUNG",
                calibrated = "KALIBRIERT", failed = "FEHLER", reset = "ZURÜCKGESETZT",
                settings = "EINSTELLUNGEN", keepScreenOn = "Bildschirm an", rotateScreen = "Bildschirm drehen",
                soundAlert = "Tonsignal", vibrationAlert = "Vibration", language = "Sprache",
                colorTheme = "Farbschema", dark = "Dunkel", light = "Hell", system = "System",
                calibrate = "Kalibrieren", flashlight = "Taschenlampe", lock = "Sperren",
                ruler = "Lineal", menu = "Menü", back = "Zurück",
                rulerTitle = "LINEAL", cm = "CM", inch = "ZOLL", levelPill = "LIBELLE"
            )
            "French" -> AppStrings(
                level = "NIVEAU", surface = "SURFACE", wall = "MUR",
                pitch = "TANGAGE", roll = "ROULIS", angle = "ANGLE", offLevel = "DÉCALAGE",
                calibrated = "CALIBRÉ", failed = "ÉCHEC", reset = "RÉINITIALISÉ",
                settings = "RÉGLAGES", keepScreenOn = "Écran actif", rotateScreen = "Rotation",
                soundAlert = "Alerte sonore", vibrationAlert = "Vibreur", language = "Langue",
                colorTheme = "Thème", dark = "Sombre", light = "Clair", system = "Système",
                calibrate = "Calibrer", flashlight = "Lampe", lock = "Verrouiller",
                ruler = "Règle", menu = "Menu", back = "Retour",
                rulerTitle = "RÈGLE", cm = "CM", inch = "POUCE", levelPill = "NIVEAU"
            )
            "Italian" -> AppStrings(
                level = "LIVELLO", surface = "SUPERFICIE", wall = "PARETE",
                pitch = "BECCHEGGIO", roll = "ROLLIO", angle = "ANGOLO", offLevel = "FUORI LIVELLO",
                calibrated = "CALIBRATO", failed = "FALLITO", reset = "RESETTATO",
                settings = "IMPOSTAZIONI", keepScreenOn = "Schermo attivo", rotateScreen = "Ruota schermo",
                soundAlert = "Avviso sonoro", vibrationAlert = "Vibrazione", language = "Lingua",
                colorTheme = "Tema", dark = "Scuro", light = "Chiaro", system = "Sistema",
                calibrate = "Calibra", flashlight = "Torcia", lock = "Blocca",
                ruler = "Righello", menu = "Menu", back = "Indietro",
                rulerTitle = "RIGHELLO", cm = "CM", inch = "POLLICE", levelPill = "LIVELLO"
            )
            "Polish" -> AppStrings(
                level = "POZIOMICA", surface = "POWIERZCHNIA", wall = "ŚCIANA",
                pitch = "POCHYLENIE", roll = "PRZECHYLENIE", angle = "KĄT", offLevel = "ODCHYLENIE",
                calibrated = "SKALIBROWANO", failed = "BŁĄD", reset = "RESET",
                settings = "USTAWIENIA", keepScreenOn = "Ekran włączony", rotateScreen = "Obróć ekran",
                soundAlert = "Dźwięk", vibrationAlert = "Wibracje", language = "Język",
                colorTheme = "Motyw", dark = "Ciemny", light = "Jasny", system = "Systemowy",
                calibrate = "Kalibruj", flashlight = "Latarka", lock = "Blokada",
                ruler = "Linijka", menu = "Menu", back = "Wstecz",
                rulerTitle = "LINIJKA", cm = "CM", inch = "CAL", levelPill = "POZIOM"
            )
            "Chinese Simplified" -> AppStrings(
                level = "水平仪", surface = "表面", wall = "墙面",
                pitch = "俯仰角", roll = "横滚角", angle = "角度", offLevel = "偏差",
                calibrated = "校准完成", failed = "校准失败", reset = "重置校准",
                settings = "设置", keepScreenOn = "屏幕常亮", rotateScreen = "旋转屏幕",
                soundAlert = "声音警报", vibrationAlert = "振动警报", language = "语言",
                colorTheme = "色彩主题", dark = "深色", light = "浅色", system = "系统",
                calibrate = "校准", flashlight = "手电筒", lock = "锁定",
                ruler = "直尺", menu = "菜单", back = "返回",
                rulerTitle = "直尺", cm = "厘米", inch = "英寸", levelPill = "水平"
            )
            "Chinese Traditional" -> AppStrings(
                level = "水平儀", surface = "表面", wall = "牆面",
                pitch = "俯仰角", roll = "橫滾角", angle = "角度", offLevel = "偏差",
                calibrated = "校準完成", failed = "校準失敗", reset = "重置校準",
                settings = "設置", keepScreenOn = "螢幕常亮", rotateScreen = "旋轉螢幕",
                soundAlert = "聲音警報", vibrationAlert = "振動警報", language = "語言",
                colorTheme = "色彩主題", dark = "深色", light = "淺色", system = "系統",
                calibrate = "校準", flashlight = "手電筒", lock = "鎖定",
                ruler = "直尺", menu = "菜單", back = "返回",
                rulerTitle = "直尺", cm = "厘米", inch = "英寸", levelPill = "水平"
            )
            "Japanese" -> AppStrings(
                level = "水準器", surface = "表面", wall = "壁面",
                pitch = "ピッチ", roll = "ロール", angle = "角度", offLevel = "偏差",
                calibrated = "校正済み", failed = "校正失敗", reset = "校正リセット",
                settings = "設定", keepScreenOn = "画面を常時点灯", rotateScreen = "画面を回転",
                soundAlert = "サウンド通知", vibrationAlert = "バイブレーション", language = "言語",
                colorTheme = "テーマ", dark = "ダーク", light = "ライト", system = "システム設定",
                calibrate = "校正する", flashlight = "ライト", lock = "ロック",
                ruler = "定規", menu = "メニュー", back = "戻る",
                rulerTitle = "定規", cm = "cm", inch = "インチ", levelPill = "水平"
            )
            "Korean" -> AppStrings(
                level = "수평계", surface = "표면", wall = "벽면",
                pitch = "피치", roll = "롤", angle = "각도", offLevel = "편차",
                calibrated = "교정 완료", failed = "교정 실패", reset = "교정 초기화",
                settings = "설정", keepScreenOn = "화면 켜짐 유지", rotateScreen = "화면 회전",
                soundAlert = "소리 알림", vibrationAlert = "진동 알림", language = "언어",
                colorTheme = "테마", dark = "어둡게", light = "밝게", system = "시스템",
                calibrate = "교정", flashlight = "플래시", lock = "잠금",
                ruler = "자", menu = "메뉴", back = "뒤로",
                rulerTitle = "자", cm = "cm", inch = "인치", levelPill = "수평"
            )
            "Hindi" -> AppStrings(
                level = "स्पिरिट लेवल", surface = "सतह", wall = "दीवार",
                pitch = "पिच", roll = "रोल", angle = "कोण", offLevel = "असंतुलन",
                calibrated = "कैलिब्रेटेड", failed = "कैलिब्रेशन विफल", reset = "कैलिब्रेशन रीसेट",
                settings = "सेटिंग्स", keepScreenOn = "स्क्रीन ऑन रखें", rotateScreen = "स्क्रीन घुमाएँ",
                soundAlert = "ध्वनि चेतावनी", vibrationAlert = "कंपन चेतावनी", language = "भाषा",
                colorTheme = "थीम", dark = "डार्क", light = "लाइट", system = "सिस्टम",
                calibrate = "कैलिब्रेट", flashlight = "फ्लैशलाइट", lock = "लॉक",
                ruler = "रूलर", menu = "मेनू", back = "पीछे",
                rulerTitle = "रूलर", cm = "सेमी", inch = "इंच", levelPill = "लेवल"
            )
            "Portuguese" -> AppStrings(
                level = "NÍVEL", surface = "SUPERFÍCIE", wall = "PAREDE",
                pitch = "INCLINAÇÃO", roll = "ROTAÇÃO", angle = "ÂNGULO", offLevel = "DESNIVELADO",
                calibrated = "CALIBRADO", failed = "FALHA NA CALIBRAÇÃO", reset = "CALIBRAÇÃO RESETADA",
                settings = "CONFIGURAÇÕES", keepScreenOn = "Manter tela ligada", rotateScreen = "Girar tela",
                soundAlert = "Alerta sonoro", vibrationAlert = "Vibração", language = "Idioma",
                colorTheme = "Tema", dark = "Escuro", light = "Claro", system = "Sistema",
                calibrate = "Calibrar", flashlight = "Lanterna", lock = "Bloquear",
                ruler = "Régua", menu = "Menu", back = "Voltar",
                rulerTitle = "RÉGUA", cm = "CM", inch = "POL", levelPill = "NÍVEL"
            )
            "Spanish" -> AppStrings(
                level = "NIVEL", surface = "SUPERFICIE", wall = "PARED",
                pitch = "INCLINACIÓN", roll = "ROTACIÓN", angle = "ÁNGULO", offLevel = "DESNIVELADO",
                calibrated = "CALIBRADO", failed = "FALLO DE CALIBRACIÓN", reset = "CALIBRACIÓN RESETEADA",
                settings = "AJUSTES", keepScreenOn = "Mantener pantalla activa", rotateScreen = "Rotar pantalla",
                soundAlert = "Alerta sonora", vibrationAlert = "Vibración", language = "Idioma",
                colorTheme = "Tema", dark = "Oscuro", light = "Claro", system = "Sistema",
                calibrate = "Calibrar", flashlight = "Linterna", lock = "Bloquear",
                ruler = "Regla", menu = "Menú", back = "Atrás",
                rulerTitle = "REGLA", cm = "CM", inch = "PULG", levelPill = "NIVEL"
            )
            "Indonesian" -> AppStrings(
                level = "WATERPASS", surface = "PERMUKAAN", wall = "DINDING",
                pitch = "PITCH", roll = "ROLL", angle = "SUDUT", offLevel = "TIDAK RATA",
                calibrated = "TERKALIBRASI", failed = "KALIBRASI GAGAL", reset = "RESET KALIBRASI",
                settings = "PENGATURAN", keepScreenOn = "Layar Tetap Nyala", rotateScreen = "Rotasi Layar",
                soundAlert = "Peringatan Suara", vibrationAlert = "Getaran", language = "Bahasa",
                colorTheme = "Tema Warna", dark = "Gelap", light = "Terang", system = "Sistem",
                calibrate = "Kalibrasi", flashlight = "Senter", lock = "Kunci",
                ruler = "Penggaris", menu = "Menu", back = "Kembali",
                rulerTitle = "PENGGARIS", cm = "CM", inch = "INCI", levelPill = "LEVEL"
            )
            "Russian" -> AppStrings(
                level = "УРОВЕНЬ", surface = "ПОВЕРХНОСТЬ", wall = "СТЕНА",
                pitch = "ТАНГАЖ", roll = "КРЕН", angle = "УГОЛ", offLevel = "ОТКЛОНЕНИЕ",
                calibrated = "ОТКАЛИБРОВАНО", failed = "ОШИБКА КАЛИБРОВКИ", reset = "СБРОС КАЛИБРОВКИ",
                settings = "НАСТРОЙКИ", keepScreenOn = "Не выключать экран", rotateScreen = "Поворот экрана",
                soundAlert = "Звуковой сигнал", vibrationAlert = "Вибросигнал", language = "Язык",
                colorTheme = "Тема", dark = "Темная", light = "Светлая", system = "Системная",
                calibrate = "Калибровать", flashlight = "Фонарик", lock = "Блок.",
                ruler = "Линейка", menu = "Меню", back = "Назад",
                rulerTitle = "ЛИНЕЙКА", cm = "СМ", inch = "ДЮЙМ", levelPill = "УРОВЕНЬ"
            )
            "Vietnamese" -> AppStrings(
                level = "THƯỚC THỦY", surface = "BỀ MẶT", wall = "TƯỜNG",
                pitch = "ĐỘ DỐC dọc", roll = "ĐỘ NGHIÊNG ngang", angle = "GÓC", offLevel = "LỆCH",
                calibrated = "ĐÃ HIỆU CHUẨN", failed = "HIỆU CHUẨN LỖI", reset = "ĐẶT LẠI HIỆU CHUẨN",
                settings = "CÀI ĐẶT", keepScreenOn = "Giữ màn hình sáng", rotateScreen = "Xoay màn hình",
                soundAlert = "Cảnh báo âm thanh", vibrationAlert = "Rung", language = "Ngôn ngữ",
                colorTheme = "Chủ đề", dark = "Tối", light = "Sáng", system = "Hệ thống",
                calibrate = "Hiệu chuẩn", flashlight = "Đèn pin", lock = "Khóa",
                ruler = "Thước kẻ", menu = "Menu", back = "Quay lại",
                rulerTitle = "THƯỚC KẺ", cm = "CM", inch = "INCH", levelPill = "CÂN BẰNG"
            )
            "Turkish" -> AppStrings(
                level = "SU TERAZİSİ", surface = "YÜZEY", wall = "DUVAR",
                pitch = "YUNUSLAMA", roll = "YALPA", angle = "AÇI", offLevel = "DENGESİZ",
                calibrated = "KALİBRE EDİLDİ", failed = "KALİBRASYON HATASI", reset = "KALİBRASYON SIFIRLANDI",
                settings = "AYARLAR", keepScreenOn = "Ekranı Açık Tut", rotateScreen = "Ekranı Döndür",
                soundAlert = "Sesli Uyarı", vibrationAlert = "Titreşim", language = "Dil",
                colorTheme = "Tema", dark = "Koyu", light = "Açık", system = "Sistem",
                calibrate = "Kalibre Et", flashlight = "Fener", lock = "Kilitle",
                ruler = "Cetvel", menu = "Menü", back = "Geri",
                rulerTitle = "CETVEL", cm = "CM", inch = "İNÇ", levelPill = "DÜZEY"
            )
            "Thai" -> AppStrings(
                level = "ระดับน้ำ", surface = "พื้นผิว", wall = "ผนัง",
                pitch = "มุมเงย", roll = "มุมเอียง", angle = "องศา", offLevel = "ไม่ขนาน",
                calibrated = "ปรับตั้งแล้ว", failed = "การปรับตั้งล้มเหลว", reset = "รีเซ็ตการปรับตั้ง",
                settings = "การตั้งค่า", keepScreenOn = "เปิดหน้าจอค้างไว้", rotateScreen = "หมุนหน้าจอ",
                soundAlert = "แจ้งเตือนด้วยเสียง", vibrationAlert = "สั่น", language = "ภาษา",
                colorTheme = "ธีม", dark = "มืด", light = "สว่าง", system = "ระบบ",
                calibrate = "ปรับตั้ง", flashlight = "ไฟฉาย", lock = "ล็อก",
                ruler = "ไม้บรรทัด", menu = "เมนู", back = "กลับ",
                rulerTitle = "ไม้บรรทัด", cm = "ซม.", inch = "นิ้ว", levelPill = "ระดับ"
            )
            "Dutch" -> AppStrings(
                level = "WATERPAS", surface = "OPPERVLAK", wall = "MUUR",
                pitch = "PITCH", roll = "ROLL", angle = "HOEK", offLevel = "UIT HET LOOD",
                calibrated = "GEKALIBREERD", failed = "KALIBRATIE MISLUKT", reset = "KALIBRATIE RESET",
                settings = "INSTELLINGEN", keepScreenOn = "Scherm aan houden", rotateScreen = "Scherm draaien",
                soundAlert = "Geluidssignaal", vibrationAlert = "Trillen", language = "Taal",
                colorTheme = "Thema", dark = "Donker", light = "Licht", system = "Systeem",
                calibrate = "Kalibreren", flashlight = "Zaklamp", lock = "Vergrendel",
                ruler = "Liniaal", menu = "Menu", back = "Terug",
                rulerTitle = "LINIAAL", cm = "CM", inch = "INCH", levelPill = "NIVEAU"
            )
            "Bulgarian" -> AppStrings(
                level = "НИВЕЛИР", surface = "ПОВЪРХНОСТ", wall = "СТЕНА",
                pitch = "НАКЛОН", roll = "ЗАВЪРТАНЕ", angle = "ЪГЪЛ", offLevel = "ОТКЛОНЕНИЕ",
                calibrated = "КАЛИБРИРАН", failed = "ГРЕШКА ПРИ КАЛИБРИРАНЕ", reset = "НУЛИРАНЕ",
                settings = "НАСТРОЙКИ", keepScreenOn = "Екранът включен", rotateScreen = "Завъртане на екрана",
                soundAlert = "Звуков сигнал", vibrationAlert = "Вибрация", language = "Език",
                colorTheme = "Тема", dark = "Тъмна", light = "Светла", system = "Системна",
                calibrate = "Калибриране", flashlight = "Фенерче", lock = "Заключване",
                ruler = "Линия", menu = "Меню", back = "Назад",
                rulerTitle = "ЛИНИЯ", cm = "СМ", inch = "ИНЧ", levelPill = "НИВО"
            )
            "Czech" -> AppStrings(
                level = "VODOVÁHA", surface = "POVRCH", wall = "STĚNA",
                pitch = "PODÉLNÝ SKLON", roll = "PŘÍČNÝ SKLON", angle = "ÚHEL", offLevel = "ODCHYLKA",
                calibrated = "KALIBROVÁNO", failed = "KALIBRACE SELHALA", reset = "RESET KALIBRACE",
                settings = "NASTAVENÍ", keepScreenOn = "Ponechat zapnutý displej", rotateScreen = "Otáčet obrazovku",
                soundAlert = "Zvukové upozornění", vibrationAlert = "Vibrace", language = "Jazyk",
                colorTheme = "Motiv", dark = "Tmavý", light = "Světlý", system = "Systém",
                calibrate = "Kalibrovat", flashlight = "Svítilna", lock = "Zamknout",
                ruler = "Pravítko", menu = "Nabídka", back = "Zpět",
                rulerTitle = "PRAVÍTKO", cm = "CM", inch = "PALCE", levelPill = "ÚROVEŇ"
            )
            "Danish" -> AppStrings(
                level = "VATERPAS", surface = "OVERFLADE", wall = "VÆG",
                pitch = "PITCH", roll = "RUL", angle = "VINKEL", offLevel = "SKÆVT",
                calibrated = "KALIBRERET", failed = "KALIBRERING FEJLEDE", reset = "NULSTIL KALIBRERING",
                settings = "INDSTILLINGER", keepScreenOn = "Skærm altid tændt", rotateScreen = "Roter skærm",
                soundAlert = "Lydadvarsel", vibrationAlert = "Vibration", language = "Sprog",
                colorTheme = "Tema", dark = "Mørkt", light = "Lyst", system = "System",
                calibrate = "Kalibrer", flashlight = "Lommelygte", lock = "Lås",
                ruler = "Lineal", menu = "Menu", back = "Tilbage",
                rulerTitle = "LINEAL", cm = "CM", inch = "TOMMER", levelPill = "NIVEAU"
            )
            "Estonian" -> AppStrings(
                level = "VESILOOD", surface = "PIND", wall = "SEIN",
                pitch = "PÜSTKALLE", roll = "KÜLGKALLE", angle = "NURK", offLevel = "KALDES",
                calibrated = "KALIBREERITUD", failed = "KALIBREERIMINE EBAÕNNESTUS", reset = "LÄHTESTA KALIBREERIMINE",
                settings = "SEADED", keepScreenOn = "Hoia ekraan sees", rotateScreen = "Pööra ekraani",
                soundAlert = "Helimärguanne", vibrationAlert = "Vibratsioon", language = "Keel",
                colorTheme = "Teema", dark = "Tume", light = "Hele", system = "Süsteem",
                calibrate = "Kalibreeri", flashlight = "Taskulamp", lock = "Lukusta",
                ruler = "Joonlaud", menu = "Menüü", back = "Tagasi",
                rulerTitle = "JOONLAUD", cm = "CM", inch = "TOLLI", levelPill = "LOODIS"
            )
            "Finnish" -> AppStrings(
                level = "VESIVAA'AN", surface = "PINTA", wall = "SEINÄ",
                pitch = "PITKITTÄISKALTEVUUS", roll = "POIKITTAISKALTEVUUS", angle = "KULMA", offLevel = "VINOSSA",
                calibrated = "KALIBROITU", failed = "KALIBROINTI EPÄONNISTUI", reset = "NOLLAA KALIBROINTI",
                settings = "ASETUKSET", keepScreenOn = "Pidä näyttö päällä", rotateScreen = "Kierrä näyttöä",
                soundAlert = "Ääni-ilmoitus", vibrationAlert = "Värinä", language = "Kieli",
                colorTheme = "Teema", dark = "Tumma", light = "Vaalea", system = "Järjestelmä",
                calibrate = "Kalibroi", flashlight = "Taskulamppu", lock = "Lukitse",
                ruler = "Viivain", menu = "Valikko", back = "Takaisin",
                rulerTitle = "VIIVAIN", cm = "CM", inch = "TUUMAA", levelPill = "TASO"
            )
            "Swedish" -> AppStrings(
                level = "VATTENPASS", surface = "YTA", wall = "VÄGG",
                pitch = "LUTNING", roll = "RULLNING", angle = "VINKEL", offLevel = "OSJÄMNT",
                calibrated = "KALIBRERAD", failed = "KALIBRERING MISSLYCKADES", reset = "ÅTERSTÄLL KALIBRERING",
                settings = "INSTÄLLNINGAR", keepScreenOn = "Håll skärmen tänd", rotateScreen = "Rotera skärmen",
                soundAlert = "Ljudvarning", vibrationAlert = "Vibration", language = "Språk",
                colorTheme = "Tema", dark = "Mörkt", light = "Ljust", system = "System",
                calibrate = "Kalibrera", flashlight = "Ficklampa", lock = "Lås",
                ruler = "Linjal", menu = "Meny", back = "Bakåt",
                rulerTitle = "LINJAL", cm = "CM", inch = "TUM", levelPill = "NIVÅ"
            )
            "Greek" -> AppStrings(
                level = "ΑΛΦΑΔΙ", surface = "ΕΠΙΦΑΝΕΙΑ", wall = "ΤΟΙΧΟΣ",
                pitch = "ΠΡΟΝΕΥΣΗ", roll = "ΔΙΑΤΟΙΧΙΣΜΟΣ", angle = "ΓΩΝΙΑ", offLevel = "ΕΚΤΟΣ ΕΠΙΠΕΔΟΥ",
                calibrated = "ΒΑΘΜΟΝΟΜΗΘΗΚΕ", failed = "ΑΠΟΤΥΧΙΑ ΒΑΘΜΟΝΟΜΗΣΗΣ", reset = "ΕΠΑΝΑΦΟΡΑ",
                settings = "ΡΥΘΜΙΣΕΙΣ", keepScreenOn = "Οθόνη πάντα αναμμένη", rotateScreen = "Περιστροφή οθόνης",
                soundAlert = "Ηχητική ειδοποίηση", vibrationAlert = "Δόνηση", language = "Γλώσσα",
                colorTheme = "Θέμα", dark = "Σκούρο", light = "Φωτεινό", system = "Σύστημα",
                calibrate = "Βαθμονόμηση", flashlight = "Φακός", lock = "Κλείδωμα",
                ruler = "Χάρακας", menu = "Μενού", back = "Πίσω",
                rulerTitle = "ΧΑΡΑΚΑΣ", cm = "CM", inch = "ΙΝΤΣΕΣ", levelPill = "ΕΠΙΠΕΔΟ"
            )
            "Hungarian" -> AppStrings(
                level = "VÍZMÉRTÉK", surface = "FELÜLET", wall = "FAL",
                pitch = "BÓLINTÁS", roll = "DŐLÉS", angle = "SZÖG", offLevel = "ELTÉRÉS",
                calibrated = "KALIBRÁLVA", failed = "KALIBRÁLÁS SIKERTELEN", reset = "KALIBRÁLÁS ALAPHELYZETBE",
                settings = "BEÁLLÍTÁSOK", keepScreenOn = "Képernyő ébren tartása", rotateScreen = "Képernyő forgatása",
                soundAlert = "Hangjelzés", vibrationAlert = "Rezgés", language = "Nyelv",
                colorTheme = "Téma", dark = "Sötét", light = "Világos", system = "Rendszer",
                calibrate = "Kalibrálás", flashlight = "Zseblámpa", lock = "Zárolás",
                ruler = "Vonalzó", menu = "Menü", back = "Vissza",
                rulerTitle = "VONALZÓ", cm = "CM", inch = "HÜVELYK", levelPill = "SZINT"
            )
            "Latvian" -> AppStrings(
                level = "LĪMEŅRĀDIS", surface = "VIRSMA", wall = "SIENA",
                pitch = "POZĪCIJA", roll = "SĀNSVERE", angle = "LEŅĶIS", offLevel = "NOVIRZE",
                calibrated = "KALIBRĒTS", failed = "KALIBRĒŠANAS КĻŪDA", reset = "ATIESTATĪT KALIBRĒŠANU",
                settings = "IESTATĪJUMI", keepScreenOn = "Turēt ekrānu ieslēgtu", rotateScreen = "Pagriezt ekrānu",
                soundAlert = "Skaņas signāls", vibrationAlert = "Vibrācija", language = "Valoda",
                colorTheme = "Motīvs", dark = "Tumšs", light = "Gaišs", system = "Sistēmas",
                calibrate = "Kalibrēt", flashlight = "Lukturi", lock = "Bloķēt",
                ruler = "Lineāls", menu = "Izvēlne", back = "Atpakaļ",
                rulerTitle = "LINEĀLS", cm = "CM", inch = "COLLAS", levelPill = "LĪMENIS"
            )
            "Lithuanian" -> AppStrings(
                level = "GULSČIUKAS", surface = "PAVIRŠIUS", wall = "SIENA",
                pitch = "POSVYRIS", roll = "SKERSTINIS POSVYRIS", angle = "KAMPAS", offLevel = "NUOKRYPIS",
                calibrated = "SUKALIBRUOTA", failed = "KALIBRAVIMAS NEPAVYKO", reset = "ATSTATYTI KALIBRAVIMĄ",
                settings = "NUSTATYMAI", keepScreenOn = "Neišjungti ekrano", rotateScreen = "Pasukti ekraną",
                soundAlert = "Garsinis signalas", vibrationAlert = "Vibracija", language = "Kalba",
                colorTheme = "Tema", dark = "Tamsi", light = "Šviesi", system = "Sistemos",
                calibrate = "Kalibruoti", flashlight = "Žibintuvėlis", lock = "Užrakinti",
                ruler = "Liniuotė", menu = "Meniu", back = "Atgal",
                rulerTitle = "LINIUOTĖ", cm = "CM", inch = "COLIAI", levelPill = "LYGIS"
            )
            "Romanian" -> AppStrings(
                level = "NIVELĂ", surface = "SUPRAFAȚĂ", wall = "PERETE",
                pitch = "TANGAJ", roll = "RULIU", angle = "UNGHI", offLevel = "ABATERE",
                calibrated = "CALIBRAT", failed = "CALIBRARE EȘUATĂ", reset = "RESETARE CALIBRARE",
                settings = "SETĂRI", keepScreenOn = "Menține ecranul aprins", rotateScreen = "Rotește ecranul",
                soundAlert = "Alertă sonoră", vibrationAlert = "Vibrație", language = "Limbă",
                colorTheme = "Temă", dark = "Întunecat", light = "Luminos", system = "Sistem",
                calibrate = "Calibrează", flashlight = "Lanternă", lock = "Blocare",
                ruler = "Riglă", menu = "Meniu", back = "Înapoi",
                rulerTitle = "RIGLĂ", cm = "CM", inch = "INCH", levelPill = "NIVEL"
            )
            "Filipino" -> AppStrings(
                level = "NIBEL", surface = "IBABAW", wall = "DINGDING",
                pitch = "PITCH", roll = "ROLL", angle = "ANGGULO", offLevel = "HINDI PANTAY",
                calibrated = "NA-CALIBRATE NA", failed = "FAILED ANG CALIBRATION", reset = "RESET ANG CALIBRATION",
                settings = "MGA SETTING", keepScreenOn = "Panatilihing bukas ang screen", rotateScreen = "I-rotate ang screen",
                soundAlert = "Sound Alert", vibrationAlert = "Vibration Alert", language = "Wika",
                colorTheme = "Tema", dark = "Madilim", light = "Maliwanag", system = "System",
                calibrate = "I-calibrate", flashlight = "Flashlight", lock = "I-lock",
                ruler = "Ruler", menu = "Menu", back = "Bumalik",
                rulerTitle = "RULER", cm = "CM", inch = "INCH", levelPill = "PANTAY"
            )
            "Serbian" -> AppStrings(
                level = "LIBELA", surface = "POVRŠINA", wall = "ZID",
                pitch = "NAGIB", roll = "VALJANJE", angle = "UGAO", offLevel = "ODSTUPANJE",
                calibrated = "KALIBRISANO", failed = "KALIBRACIJA NEUSPEŠNA", reset = "RESETOVANJE KALIBRACIJE",
                settings = "POSTAVKE", keepScreenOn = "Ekran uvek uključen", rotateScreen = "Rotiraj ekran",
                soundAlert = "Zvučni signal", vibrationAlert = "Vibracija", language = "Jezik",
                colorTheme = "Tema", dark = "Tamna", light = "Svetla", system = "Sistemska",
                calibrate = "Kalibriši", flashlight = "Baterijska lampa", lock = "Закључај",
                ruler = "Lenjir", menu = "Meni", back = "Nazad",
                rulerTitle = "LENJIR", cm = "CM", inch = "INČ", levelPill = "NIVO"
            )
            "Slovak" -> AppStrings(
                level = "VODOVÁHA", surface = "POVRCH", wall = "STENA",
                pitch = "SKLON", roll = "NAKLONENIE", angle = "UHOL", offLevel = "ODCHÝLKA",
                calibrated = "KALIBROVANÉ", failed = "KALIBRÁCIA ZLYHALA", reset = "RESET KALIBRÁCIE",
                settings = "NASTAVENIA", keepScreenOn = "Ponechať zapnutý displej", rotateScreen = "Otáčať obrazovku",
                soundAlert = "Zvukové upozornenie", vibrationAlert = "Vibrácie", language = "Jazyk",
                colorTheme = "Motív", dark = "Tmavý", light = "Svetlý", system = "Systém",
                calibrate = "Kalibrovať", flashlight = "Baterka", lock = "Zamknúť",
                ruler = "Pravítko", menu = "Ponuka", back = "Späť",
                rulerTitle = "PRAVÍTKO", cm = "CM", inch = "PALCE", levelPill = "ÚROVEŇ"
            )
            "Ukrainian" -> AppStrings(
                level = "РІВЕНЬ", surface = "ПОВЕРХНЯ", wall = "СТІНА",
                pitch = "ТАНГАЖ", roll = "КРЕН", angle = "КУТ", offLevel = "ВІДХИЛЕННЯ",
                calibrated = "ВІДКАЛІБРОВАНО", failed = "ПОМИЛКА КАЛІБРУВАННЯ", reset = "СКИДАННЯ КАЛІБРУВАННЯ",
                settings = "НАЛАШТУВАННЯ", keepScreenOn = "Тримати екран увімкненим", rotateScreen = "Поворот екрана",
                soundAlert = "Звуковий сигнал", vibrationAlert = "Вібросигнал", language = "Мова",
                colorTheme = "Тема", dark = "Темна", light = "Світла", system = "Системна",
                calibrate = "Калібрувати", flashlight = "Ліхтарик", lock = "Заблокувати",
                ruler = "Лінійка", menu = "Меню", back = "Назад",
                rulerTitle = "ЛІНІЙКА", cm = "СМ", inch = "ДЮЙМ", levelPill = "РІВЕНЬ"
            )
            else -> AppStrings() // Default English
        }
    }

    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _orientation = MutableStateFlow(OrientationState())
    val orientation: StateFlow<OrientationState> = _orientation.asStateFlow()

    private val _mode = MutableStateFlow(LevelMode.SURFACE)
    val mode: StateFlow<LevelMode> = _mode.asStateFlow()

    private val _calibrationEvent = MutableSharedFlow<CalibrationResult>()
    val calibrationEvent = _calibrationEvent.asSharedFlow()

    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isMenuOpen = MutableStateFlow(false)
    val isMenuOpen: StateFlow<Boolean> = _isMenuOpen.asStateFlow()

    private val _isRulerOpen = MutableStateFlow(false)
    val isRulerOpen: StateFlow<Boolean> = _isRulerOpen.asStateFlow()

    enum class RulerUnit { CM, INCH }
    private val _rulerUnit = MutableStateFlow(RulerUnit.CM)
    val rulerUnit: StateFlow<RulerUnit> = _rulerUnit.asStateFlow()

    private val _caliperPositionPx = MutableStateFlow(0f)
    val caliperPositionPx: StateFlow<Float> = _caliperPositionPx.asStateFlow()

    // Settings
    private val _keepScreenOn = MutableStateFlow(false)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _rotateScreenEnabled = MutableStateFlow(false)
    val rotateScreenEnabled: StateFlow<Boolean> = _rotateScreenEnabled.asStateFlow()

    private val _soundAlertEnabled = MutableStateFlow(true)
    val soundAlertEnabled: StateFlow<Boolean> = _soundAlertEnabled.asStateFlow()

    private val _vibrationAlertEnabled = MutableStateFlow(false)
    val vibrationAlertEnabled: StateFlow<Boolean> = _vibrationAlertEnabled.asStateFlow()

    private val cameraManager = application.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var cameraId: String? = null

    init {
        try {
            if (cameraManager.cameraIdList.isNotEmpty()) {
                cameraId = cameraManager.cameraIdList[0]
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    enum class CalibrationResult { SUCCESS, FAILURE, RESET }

    private var accelerometerReading = FloatArray(3)
    private var magnetometerReading = FloatArray(3)
    
    private var smoothedAccel = FloatArray(3)
    private var smoothedMag = FloatArray(3)

    private var pitchOffset = 0f
    private var rollOffset = 0f
    private var wallOffset = 0f
    
    private var rawPitch = 0f
    private var rawRoll = 0f
    private var rawWallAngle = 0f
    
    private val ALPHA = 0.15f 

    fun setMode(newMode: LevelMode) {
        _mode.value = newMode
        resetCalibrationInternal()
    }

    private fun resetCalibrationInternal() {
        pitchOffset = 0f
        rollOffset = 0f
        wallOffset = 0f
    }

    fun calibrate() {
        if (accelerometerReading.all { it == 0f }) {
            viewModelScope.launch { _calibrationEvent.emit(CalibrationResult.FAILURE) }
            return
        }
        pitchOffset = rawPitch
        rollOffset = rawRoll
        wallOffset = rawWallAngle
        viewModelScope.launch { _calibrationEvent.emit(CalibrationResult.SUCCESS) }
    }

    fun resetCalibration() {
        resetCalibrationInternal()
        viewModelScope.launch { _calibrationEvent.emit(CalibrationResult.RESET) }
    }

    fun toggleFlashlight() {
        val newState = !_isFlashlightOn.value
        cameraId?.let { id ->
            try {
                cameraManager.setTorchMode(id, newState)
                _isFlashlightOn.value = newState
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun toggleLock() {
        _isLocked.value = !_isLocked.value
    }

    fun toggleMenu() {
        _isMenuOpen.value = !_isMenuOpen.value
    }

    fun toggleRuler() {
        _isRulerOpen.value = !_isRulerOpen.value
    }

    fun setRulerUnit(unit: RulerUnit) {
        _rulerUnit.value = unit
    }

    fun setCaliperPositionPx(pos: Float) {
        _caliperPositionPx.value = pos
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _keepScreenOn.value = enabled
    }

    fun setRotateScreen(enabled: Boolean) {
        _rotateScreenEnabled.value = enabled
    }

    fun setSoundAlert(enabled: Boolean) {
        _soundAlertEnabled.value = enabled
    }

    fun setVibrationAlert(enabled: Boolean) {
        _vibrationAlertEnabled.value = enabled
    }

    fun setLanguage(language: String) {
        _currentLanguage.value = language
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    fun startListening() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        magnetometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            accelerometerReading = event.values.clone()
            smoothedAccel = applyLowPassFilter(accelerometerReading, smoothedAccel)
        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            magnetometerReading = event.values.clone()
            smoothedMag = applyLowPassFilter(magnetometerReading, smoothedMag)
        }

        updateOrientation()
    }

    private fun applyLowPassFilter(input: FloatArray, output: FloatArray): FloatArray {
        for (i in input.indices) {
            output[i] = output[i] + ALPHA * (input[i] - output[i])
        }
        return output
    }

    private fun updateOrientation() {
        if (_isLocked.value) return

        // Compute Wall Angle (based on gravity vector in X-Y plane)
        rawWallAngle = Math.toDegrees(atan2(smoothedAccel[0].toDouble(), smoothedAccel[1].toDouble())).toFloat()
        
        // Normalize wall angle to be near 0 if close to vertical or horizontal
        val wallAngleMod = (rawWallAngle + 45) % 90 - 45
        
        val rotationMatrix = FloatArray(9)
        val success = SensorManager.getRotationMatrix(rotationMatrix, null, smoothedAccel, smoothedMag)
        
        if (success) {
            val orientationAngles = FloatArray(3)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            
            rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            rawRoll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

            val calibratedPitch = rawPitch - pitchOffset
            val calibratedRoll = rawRoll - rollOffset
            val calibratedWall = wallAngleMod - wallOffset
            
            val offLevel: Float
            val isLevel: Boolean

            if (_mode.value == LevelMode.SURFACE) {
                offLevel = sqrt(calibratedPitch * calibratedPitch + calibratedRoll * calibratedRoll)
                isLevel = offLevel < 0.5f
            } else {
                offLevel = abs(calibratedWall)
                isLevel = offLevel < 0.5f
            }

            _orientation.value = OrientationState(
                pitch = calibratedPitch,
                roll = calibratedRoll,
                wallAngle = calibratedWall,
                offLevel = offLevel,
                isLevel = isLevel
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onCleared() {
        super.onCleared()
        stopListening()
    }
}
