package com.hwt.temayapici.util

import com.hwt.temayapici.model.ThemeBrand

val HEX_COLOR = Regex("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")

fun isValidHexColor(value: String): Boolean = HEX_COLOR.matches(value)

fun colorOverrideKey(component: String, xmlPath: String, color: String): String =
    "$component\u0000$xmlPath\u0003$color"

fun appBackgroundKey(component: String, resourcePath: String): String =
    "$component\u0001$resourcePath"

fun popupImageKey(component: String, resourcePath: String): String =
    "$component\u0002$resourcePath"

fun xiaomiPluginFileKey(outerEntryName: String, resourcePath: String): String =
    "$outerEntryName\u0000$resourcePath"

fun xiaomiPluginColorKey(outerEntryName: String, resourcePath: String, colorName: String): String =
    "$outerEntryName\u0000$resourcePath\u0003$colorName"

fun safeFileName(value: String): String = value.trim()
    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
    .ifBlank { "Yeni-HWT-Tema" }

fun themeFileName(value: String, brand: ThemeBrand): String {
    val extension = Regex.escape(brand.fileExtension)
    val stem = value.trim()
        .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        .replace(Regex("(?i)(\\.$extension)+$"), "")
        .trimEnd('.')
        .ifBlank { "Yeni-${brand.shortFormatName}-Tema" }
    return "$stem.${brand.fileExtension}"
}

fun themeFolderLabel(brand: ThemeBrand): String = when (brand) {
    ThemeBrand.HUAWEI -> "Huawei/Themes"
    ThemeBrand.XIAOMI -> "MIUI/theme"
}
