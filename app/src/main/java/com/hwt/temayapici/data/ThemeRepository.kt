package com.hwt.temayapici.data

import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import java.io.InputStream

/** Common read-only contract used by the Huawei HWT editor. */
interface ThemeRepository {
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

    /**
     * All drawable bitmaps inside one component archive (pop-up
     * drawables excluded). Used to resolve control-centre media/volume images.
     */
    fun scanDrawableBitmaps(component: TemplateComponent): List<String> = emptyList()
}
