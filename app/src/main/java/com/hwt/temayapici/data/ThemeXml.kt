package com.hwt.temayapici.data

import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.ThemeColor

/** Text-level editing preserves comments and non-color resources in vendor theme XML files. */
object ThemeXml {
    private val colorTag = Regex(
        """(<color\b[^>]*\bname\s*=\s*\"([^\"]+)\"[^>]*>)([^<]*)(</color>)""",
        RegexOption.IGNORE_CASE,
    )

    fun colors(xml: String, xmlPath: String = "theme.xml"): List<ThemeColor> = colorTag.findAll(xml).map { match ->
        ThemeColor(name = match.groupValues[2], value = match.groupValues[3].trim(), xmlPath = xmlPath)
    }.toList()

    fun apply(
        xml: String,
        individualOverrides: Map<String, String>,
        popupOverrides: Map<PopupColorGroup, String>,
    ): String = colorTag.replace(xml) { match ->
        val resourceName = match.groupValues[2]
        // Kullanıcının tek tek değiştirdiği renk, grup varsayılanını her zaman yener.
        val replacement = individualOverrides[resourceName]
            ?: PopupClassifier.classify(resourceName)?.let(popupOverrides::get)

        if (replacement == null) {
            match.value
        } else {
            "${match.groupValues[1]}$replacement${match.groupValues[4]}"
        }
    }
}

object PopupClassifier {
    private val scopeTokens = Regex(
        "popup|(?:^|[_/])pop(?:[_/.-]|$)|dialog|notification|notify|toast|menu|volume|window|alert|permission|chooser|" +
            "floating|bubble|tips?|hint|messagebox|systemui|statusbar|keyguard|power",
        RegexOption.IGNORE_CASE,
    )
    // Vendor popup rectangles are often named only with *_background (for
    // example contact_detail_list_background.9.png), while number/icon assets
    // in the same drawable folder must stay out of the popup editor.
    private val bitmapScopeTokens = Regex(
        "background|popup|(?:^|[_/])pop(?:[_/.-]|$)|dialog|notification|notify|toast|menu|volume|window|alert|permission|chooser|" +
            "floating|bubble|tips?|hint|messagebox|systemui|statusbar|keyguard|power",
        RegexOption.IGNORE_CASE,
    )
    private val pressedTokens = Regex("pressed|dim|mask|transparent", RegexOption.IGNORE_CASE)
    private val textTokens = Regex("text|title|message|content", RegexOption.IGNORE_CASE)
    private val accentTokens = Regex("button|tint|primary|secondary|line|slider|image|progress", RegexOption.IGNORE_CASE)
    private val surfaceTokens = Regex(
        "background|bg|window|panel|popup|dialog|toast|notification|alert|permission|" +
            "chooser|floating|bubble|menu|volume|keyguard",
        RegexOption.IGNORE_CASE,
    )

    fun classify(resourceName: String): PopupColorGroup? {
        if (!scopeTokens.containsMatchIn(resourceName)) return null
        return when {
            pressedTokens.containsMatchIn(resourceName) -> PopupColorGroup.PRESSED_DIM
            textTokens.containsMatchIn(resourceName) -> PopupColorGroup.TEXT
            accentTokens.containsMatchIn(resourceName) -> PopupColorGroup.ACCENT
            surfaceTokens.containsMatchIn(resourceName) -> PopupColorGroup.SURFACE
            else -> PopupColorGroup.SURFACE
        }
    }

    fun isPopupBitmap(path: String): Boolean {
        return isImage(path) && bitmapScopeTokens.containsMatchIn(path)
    }

    fun isThemeDrawableBitmap(path: String): Boolean = isImage(path) &&
        path.split('/').any { folder -> folder.startsWith("drawable", ignoreCase = true) }

    private fun isImage(path: String): Boolean = path.endsWith(".png", true) || path.endsWith(".jpg", true) ||
        path.endsWith(".jpeg", true) || path.endsWith(".webp", true)
}

/** Finds drawable backgrounds that can safely be replaced by a user-selected photo. */
object AppBackgroundClassifier {
    private val backgroundTokens = Regex(
        "background|wallpaper|shape_radius|(?:^|[_/])bg(?:[_./]|$)",
        RegexOption.IGNORE_CASE,
    )
    private val excludedTokens = Regex("btn|button|icon|selector|divider|line|progress", RegexOption.IGNORE_CASE)

    fun isBackgroundBitmap(path: String): Boolean {
        val isImage = path.endsWith(".png", true) || path.endsWith(".jpg", true) ||
            path.endsWith(".jpeg", true) || path.endsWith(".webp", true)
        return isImage && backgroundTokens.containsMatchIn(path) && !excludedTokens.containsMatchIn(path)
    }

    fun isUsablePhotoTarget(width: Int, height: Int): Boolean = width >= 64 && height >= 64
}
