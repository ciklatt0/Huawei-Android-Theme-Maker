package com.hwt.temayapici.data

import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.model.XiaomiPluginTarget
import java.io.InputStream

/** Common read-only contract used by the Huawei HWT and Xiaomi MTZ editors. */
interface ThemeRepository {
    val brand: ThemeBrand
    val isDeviceSource: Boolean

    fun loadComponents(): List<TemplateComponent>

    fun scanThemes(components: List<TemplateComponent>): List<AppThemeInfo>

    fun scanAppThemes(components: List<TemplateComponent>): List<AppThemeInfo> =
        scanThemes(components).filterNot { it.component.isFramework }

    fun scanPopupImageTargets(components: List<TemplateComponent>): List<PopupImageTarget>

    fun hasMatchingPopupResource(
        component: TemplateComponent,
        checkColors: Boolean,
        checkBitmaps: Boolean,
    ): Boolean

    fun openComponent(component: TemplateComponent): InputStream

    fun openBaseTheme(): InputStream

    /** Xiaomi-only nested plug-in catalog; Huawei repositories return none. */
    fun scanXiaomiPlugins(): List<XiaomiPluginTarget> = emptyList()

    /**
     * All drawable bitmaps inside one component archive (pop-up
     * drawables excluded). Used for per-tile icon editing.
     */
    fun scanDrawableBitmaps(component: TemplateComponent): List<String> = emptyList()
}
