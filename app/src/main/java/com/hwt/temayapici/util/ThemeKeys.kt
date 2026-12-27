package com.hwt.temayapici.util

val HEX_COLOR = Regex("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")

fun isValidHexColor(value: String): Boolean = HEX_COLOR.matches(value)

fun colorOverrideKey(component: String, xmlPath: String, color: String): String =
    "$component\u0000$xmlPath\u0003$color"

fun appBackgroundKey(component: String, resourcePath: String): String =
    "$component\u0001$resourcePath"

fun popupImageKey(component: String, resourcePath: String): String =
    "$component\u0002$resourcePath"

fun safeFileName(value: String): String = value.trim()
    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
    .ifBlank { "Yeni-HWT-Tema" }

fun themeFileName(value: String): String {
    val stem = value.trim()
        .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        .replace(Regex("(?i)(\\.hwt)+$"), "")
        .trimEnd('.')
        .ifBlank { "Yeni-HWT-Tema" }
    return "$stem.hwt"
}

fun themeFolderLabel(): String = "Huawei/Themes"
