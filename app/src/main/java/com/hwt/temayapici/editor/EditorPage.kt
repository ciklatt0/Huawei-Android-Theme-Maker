package com.hwt.temayapici.editor

enum class EditorPage(val title: String, val shortLabel: String) {
    METADATA("Tema", "Tema"),
    FONTS("Yazı tipleri", "Font"),
    APP_COLORS("Uygulamalar", "Uygulamalar"),
    POPUPS("Pop-up'lar", "Pop-up"),
    CONTROL_CENTER("Kontrol paneli", "Kontrol"),
    ICONS("İkonlar", "İkon"),
    EXPORT("Uygula", "Uygula"),
}

enum class FontSelection {
    REGULAR,
    BOLD,
}
