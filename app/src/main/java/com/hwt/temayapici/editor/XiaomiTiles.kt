package com.hwt.temayapici.editor

/**
 * MIUI hızlı ayar kutucukları. Eşleşme, SystemUI bileşenindeki drawable
 * adlarına alt-string aramasıyla yapılır; kaynakta olmayan kutucuk da
 * renk düzenleyici olarak listelenir (ikon satırı boş görünür).
 */
data class XiaomiTileSpec(
    val title: String,
    val keywords: List<String>,
)

val XIAOMI_TILES = listOf(
    XiaomiTileSpec("Wi-Fi", listOf("wifi", "wlan")),
    XiaomiTileSpec("Bluetooth", listOf("bluetooth", "_bt_")),
    XiaomiTileSpec("Mobil veri", listOf("mobile_data", "data_", "cellular", "signal")),
    XiaomiTileSpec("Uçak modu", listOf("airplane", "flight")),
    XiaomiTileSpec("Fener", listOf("flashlight", "torch", "lantern")),
    XiaomiTileSpec("Sessiz", listOf("silent", "mute", "vibrate")),
    XiaomiTileSpec("Otomatik döndür", listOf("rotat", "autorotate")),
    XiaomiTileSpec("Konum", listOf("location", "gps")),
    XiaomiTileSpec("Kişisel erişim noktası", listOf("hotspot", "tether", "_ap_")),
    XiaomiTileSpec("Ekran görüntüsü", listOf("screenshot", "capture")),
    XiaomiTileSpec("Ekran kaydı", listOf("screen_rec", "screenrec", "record")),
    XiaomiTileSpec("NFC", listOf("nfc")),
    XiaomiTileSpec("Koyu mod", listOf("darkmode", "dark_mode", "night_mode", "nightmode")),
    XiaomiTileSpec("Göz konforu", listOf("eye", "eyecare", "eye_care", "reading")),
)

/** Bir kutucuğun ikon adayları: anahtar kelimelerden birini içeren drawable'lar. */
fun matchTileDrawables(drawables: List<String>, spec: XiaomiTileSpec): List<String> {
    val keys = spec.keywords.map(String::lowercase)
    return drawables
        .filter { path -> keys.any { key -> path.lowercase().contains(key) } }
        .sorted()
}
