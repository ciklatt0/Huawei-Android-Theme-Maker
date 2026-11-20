package com.hwt.temayapici.model

/** Phone/theme family selected by the user at application start. */
enum class ThemeBrand(
    val displayName: String,
    val fileExtension: String,
    val shortFormatName: String,
) {
    HUAWEI("Huawei", "hwt", "HWT"),
    XIAOMI("Xiaomi", "mtz", "MTZ"),
}
