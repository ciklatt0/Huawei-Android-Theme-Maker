package com.hwt.temayapici

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hwt.temayapici.data.TemplateRepository
import com.hwt.temayapici.data.ThemeRepository
import com.hwt.temayapici.export.HuaweiThemesStorage
import com.hwt.temayapici.export.HwtExporter
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.LauncherIconSlot
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.PopupCorner
import com.hwt.temayapici.model.PopupDecoration
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.IconFrameStyle
import com.hwt.temayapici.util.appBackgroundKey
import com.hwt.temayapici.util.colorOverrideKey
import com.hwt.temayapici.util.hexToHsva
import com.hwt.temayapici.util.hsvaToColor
import com.hwt.temayapici.util.hsvaToHex
import com.hwt.temayapici.editor.AppBackgroundSelection
import com.hwt.temayapici.editor.EditorPage
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.editor.FontSelection
import com.hwt.temayapici.editor.LoadedTemplate
import com.hwt.temayapici.editor.PopupElementCornerSelection
import com.hwt.temayapici.editor.appTitle
import com.hwt.temayapici.editor.applyWallpapersDirectly
import com.hwt.temayapici.editor.asExportRequest
import com.hwt.temayapici.editor.iconOverrideKey
import com.hwt.temayapici.editor.invalidColorEntries
import com.hwt.temayapici.editor.isOpenTypeFont
import com.hwt.temayapici.editor.isRequestValid
import com.hwt.temayapici.editor.launcherIconBitmap
import com.hwt.temayapici.editor.queryLauncherSlots
import com.hwt.temayapici.editor.resolveApplicationLabels
import com.hwt.temayapici.editor.selectedIconBitmap
import com.hwt.temayapici.ui.common.AlphaSlider
import com.hwt.temayapici.ui.common.ColorPickerDialog
import com.hwt.temayapici.ui.common.FileChoice
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.ui.common.HexPaletteButton
import com.hwt.temayapici.ui.common.HueSlider
import com.hwt.temayapici.ui.common.LoadingPane
import com.hwt.temayapici.ui.common.SaturationValuePlane
import com.hwt.temayapici.ui.common.WizardNavigationBar
import com.hwt.temayapici.ui.ExportPage
import com.hwt.temayapici.ui.FontsPage
import com.hwt.temayapici.ui.AppColorEditor
import com.hwt.temayapici.ui.AppColorList
import com.hwt.temayapici.ui.ControlCenterPage
import com.hwt.temayapici.ui.IconMappingCard
import com.hwt.temayapici.ui.IconsPage
import com.hwt.temayapici.ui.MetadataPage
import com.hwt.temayapici.ui.PopupColorField
import com.hwt.temayapici.ui.PopupDrawableEditor
import com.hwt.temayapici.ui.PopupPage
import com.hwt.temayapici.util.HOME_WALLPAPER_TOKEN
import com.hwt.temayapici.util.Hsva
import com.hwt.temayapici.util.LOCK_WALLPAPER_TOKEN
import com.hwt.temayapici.util.PHONE_COMPONENT
import com.hwt.temayapici.util.SOURCE_SESSION_DIRECTORY
import com.hwt.temayapici.util.SYSTEM_UI_COMPONENT
import com.hwt.temayapici.util.isValidHexColor
import com.hwt.temayapici.util.parseHexColor
import com.hwt.temayapici.util.popupImageKey
import com.hwt.temayapici.util.themeFileName
import com.hwt.temayapici.util.themeFolderLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                HwtThemeApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HwtThemeApp() {
    val context = LocalContext.current
    var repository by remember { mutableStateOf<ThemeRepository?>(null) }
    val state = remember { EditorState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var page by remember { mutableStateOf(EditorPage.METADATA) }
    var selectedApp by remember { mutableStateOf<AppThemeInfo?>(null) }
    var selectedAppPopupDrawable by remember { mutableStateOf<PopupImageTarget?>(null) }
    var pendingAppBackground by remember { mutableStateOf<AppBackgroundSelection?>(null) }
    var pendingControlCenterImage by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var pendingPopupImagePath by remember { mutableStateOf<String?>(null) }
    var pendingPopupCorner by remember { mutableStateOf<PopupCorner?>(null) }
    var pendingPopupElementCorner by remember { mutableStateOf<PopupElementCornerSelection?>(null) }
    var pendingIconSlot by remember { mutableStateOf<LauncherIconSlot?>(null) }
    var pendingFont by remember { mutableStateOf<FontSelection?>(null) }
    var fontError by remember { mutableStateOf<String?>(null) }
    var pendingThemeExportName by remember { mutableStateOf<String?>(null) }
    var autoSourcePermissionPending by remember { mutableStateOf(false) }

    fun navigateTo(nextPage: EditorPage) {
        if (nextPage != EditorPage.METADATA && !state.sourceLoaded) {
            return
        }
        selectedApp = null
        selectedAppPopupDrawable = null
        page = nextPage
        scope.launch { drawerState.close() }
    }

    val wizardPages = EditorPage.entries
    val wizardStepIndex = wizardPages.indexOf(page)

    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            selectedAppPopupDrawable != null -> selectedAppPopupDrawable = null
            selectedApp != null -> selectedApp = null
            wizardStepIndex > 0 -> navigateTo(wizardPages[wizardStepIndex - 1])
            else -> (context as? Activity)?.finishAndRemoveTask()
        }
    }

    fun acceptReadUri(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    suspend fun loadSelectedTheme(sourceFile: File) {
        state.loading = true
        state.failure = null
        val result = runCatching {
            withContext(Dispatchers.IO) {
                val sessionDirectory = context.cacheDir.resolve(SOURCE_SESSION_DIRECTORY)
                sessionDirectory.deleteRecursively()
                require(sessionDirectory.mkdirs() || sessionDirectory.isDirectory) {
                    "Tema çalışma klasörü oluşturulamadı."
                }
                val workingSource = sessionDirectory.resolve("selected.hwt")
                HuaweiThemesStorage.prepareWorkingCopy(sourceFile, workingSource)
                val selectedRepository: ThemeRepository = TemplateRepository.fromHwt(
                    source = workingSource,
                    componentDirectory = sessionDirectory.resolve("components"),
                )
                val components = selectedRepository.loadComponents()
                val allThemes = selectedRepository.scanThemes(components)
                val themes = allThemes.filterNot { it.component.isFramework }
                val frameworkThemes = allThemes.filter { it.component.isFramework }
                val popups = selectedRepository.scanPopupImageTargets(components)
                val popupComponentNames = popups.map(PopupImageTarget::componentEntryName).toSet()
                val popupOnlyApps = components
                    .filterNot(TemplateComponent::isFramework)
                    .filter { component ->
                        component.hwtEntryName in popupComponentNames &&
                            themes.none { it.component.hwtEntryName == component.hwtEntryName }
                    }
                    .map { component -> AppThemeInfo(component = component, colors = emptyList()) }
                val labels = resolveApplicationLabels(context, components)
                val systemUi = components.firstOrNull {
                    it.hwtEntryName.equals(SYSTEM_UI_COMPONENT, ignoreCase = true)
                }
                val loaded = LoadedTemplate(
                    components = components,
                    appThemes = (themes + popupOnlyApps).mapNotNull { app ->
                        labels[app.component.hwtEntryName]?.let { label -> app.copy(displayName = label) }
                    },
                    frameworkThemes = frameworkThemes,
                    popupTargets = popups,
                    launcherSlots = queryLauncherSlots(context),
                    systemUiDrawables = systemUi?.let(selectedRepository::scanDrawableBitmaps)
                        ?: emptyList(),
                )
                Triple(selectedRepository, loaded, sourceFile.name)
            }
        }
        result.onSuccess { (selectedRepository, loaded, sourceName) ->
            repository = selectedRepository
            state.clearPackageEdits()
            state.sourcePackageName = sourceName
            state.sourceLoaded = true
            state.components = loaded.components
            state.appThemes = loaded.appThemes
            state.frameworkThemes = loaded.frameworkThemes
            state.popupTargets = loaded.popupTargets
            state.launcherSlots = loaded.launcherSlots
            state.systemUiDrawables = loaded.systemUiDrawables
            selectedApp = null
            selectedAppPopupDrawable = null
        }.onFailure { error ->
            repository = null
            state.sourceLoaded = false
            state.sourcePackageName = null
            state.components = emptyList()
            state.appThemes = emptyList()
            state.frameworkThemes = emptyList()
            state.popupTargets = emptyList()
            state.systemUiDrawables = emptyList()
            state.failure = error.message ?: "Tema paketi okunamadı."
        }
        state.loading = false
    }

    fun autoSelectCurrentTheme() {
        scope.launch {
            state.loading = true
            val source = withContext(Dispatchers.IO) {
                HuaweiThemesStorage.findCurrentHwt()
            }
            if (source == null) {
                state.loading = false
                state.sourceLoaded = false
                state.failure = "Telefonda erişilebilir bir HWT paketi bulunamadı."
            } else {
                loadSelectedTheme(source)
            }
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            if (pendingPopupImagePath == HOME_WALLPAPER_TOKEN) state.homeWallpaper = it
            if (pendingPopupImagePath == LOCK_WALLPAPER_TOKEN) state.lockWallpaper = it
            pendingPopupImagePath = null
        }
    }
    val popupElementCornerPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            pendingPopupElementCorner?.let { selection ->
                val decoration = state.popupDecorations[selection.decorationKey] ?: PopupDecoration()
                state.popupDecorations[selection.decorationKey] = decoration.copy(
                    cornerImages = decoration.cornerImages + (selection.corner to it),
                )
            }
            pendingPopupElementCorner = null
        }
    }
    val appBackgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            pendingAppBackground?.let { selection ->
                selection.resourcePaths.forEach { resourcePath ->
                    state.appBackgroundOverrides[appBackgroundKey(selection.component, resourcePath)] = it
                }
            }
            pendingAppBackground = null
        }
    }
    val controlCenterImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val pending = pendingControlCenterImage
        pendingControlCenterImage = null
        uri?.let { selected ->
            acceptReadUri(selected)
            pending?.let { (component, resourcePaths) ->
                resourcePaths.forEach { resourcePath ->
                    state.appBackgroundOverrides[appBackgroundKey(component, resourcePath)] = selected
                }
            }
        }
    }
    val popupCornerPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            pendingPopupCorner?.let { corner -> state.popupCornerImages[corner] = it }
            pendingPopupCorner = null
        }
    }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            pendingIconSlot?.let { slot ->
                state.iconOverrides[iconOverrideKey(slot)] = it
                // Huawei arşivleri aynı uygulamanın hem paket
                // (com.x.y.png) hem aktivite
                // (com.x.y.Activity.png) girdilerini taşır; launcher
                // hangisine bakarsa baksın değişsin diye ikisini de yaz.
                if (slot.entryName != slot.packageName) {
                    state.iconOverrides[slot.entryName] = it
                }
            }
            pendingIconSlot = null
        }
    }
    val iconFramePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            state.iconFrameImage = it
            state.iconFrameStyle = IconFrameStyle.CUSTOM
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            acceptReadUri(it)
            if (isOpenTypeFont(context, it)) {
                when (pendingFont) {
                    FontSelection.REGULAR -> state.regularFont = it
                    FontSelection.BOLD -> state.boldFont = it
                    null -> Unit
                }
                fontError = null
            } else {
                fontError = "Lütfen geçerli bir TTF veya OTF font dosyası seçin."
            }
            pendingFont = null
        }
    }
    fun exportToTheme(fileName: String) {
        val activeRepository = repository
        if (activeRepository == null || !state.sourceLoaded) {
            state.exportResult = "Önce mevcut HWT tema paketinin yüklenmesini bekleyin."
            return
        }
        scope.launch {
            state.exporting = true
            state.exportResult = null
            state.exportProgress = 0 to 0
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val pendingFile = HuaweiThemesStorage.createPendingFile()
                    try {
                        HwtExporter(activeRepository, context.contentResolver).export(
                            components = state.components,
                            request = state.asExportRequest(),
                            destination = Uri.fromFile(pendingFile),
                            onProgress = { current, total -> state.exportProgress = current to total },
                        )
                        HuaweiThemesStorage.publish(pendingFile, fileName)
                    } finally {
                        if (pendingFile.exists()) pendingFile.delete()
                    }
                }
            }
            state.exporting = false
            state.exportResult = result.fold(
                onSuccess = { outputFile ->
                    HuaweiThemesStorage.notifyCreated(context, outputFile)
                    val locations = listOf("Dahili depolama/${themeFolderLabel()}/${outputFile.name}")
                    "Kaydedildi: ${locations.joinToString(" + ")}. Listede görünmezse Temalar uygulamasını kapatıp yeniden açın, ya da dosyalardan birine dokunup Temalar ile açın."
                },
                onFailure = { "Dışa aktarma hatası: ${it.message ?: it.javaClass.simpleName}" },
            )
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val exportName = pendingThemeExportName
        pendingThemeExportName = null
        val autoSourcePending = autoSourcePermissionPending
        autoSourcePermissionPending = false
        if (granted && exportName != null) {
            exportToTheme(exportName)
        } else if (granted && autoSourcePending) {
            autoSelectCurrentTheme()
        } else if (!granted && exportName != null) {
            state.failure = "Temayı dışa aktarmak için depolama yazma izni verilmedi."
        } else if (!granted) {
            state.failure = "Tema paketini otomatik okumak için depolama izni gerekli."
        }
    }
    val allFilesAccessLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val exportName = pendingThemeExportName
        pendingThemeExportName = null
        val autoSourcePending = autoSourcePermissionPending
        autoSourcePermissionPending = false
        val canWrite = HuaweiThemesStorage.canWrite(context)
        val canRead = HuaweiThemesStorage.canRead(context)
        if (canWrite && exportName != null) {
            exportToTheme(exportName)
        } else if (canRead && autoSourcePending) {
            autoSelectCurrentTheme()
        } else if (exportName != null) {
            state.failure = "Temayı dışa aktarmak için tüm dosyalara erişim izni verilmedi."
        } else {
            state.failure = "Tema paketini otomatik okumak için depolama izni verilmedi."
        }
    }
    fun requestDirectExport(fileName: String) {
        if (HuaweiThemesStorage.canWrite(context)) {
            exportToTheme(fileName)
            return
        }
        pendingThemeExportName = fileName
        if (HuaweiThemesStorage.requiresAllFilesAccess()) {
            allFilesAccessLauncher.launch(HuaweiThemesStorage.allFilesAccessIntent(context))
        } else {
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    LaunchedEffect(Unit) {
        // The working copy is session-scoped. A new app launch discovers the current
        // public theme automatically instead of asking the user to choose a file.
        context.cacheDir.resolve(SOURCE_SESSION_DIRECTORY).deleteRecursively()
        if (HuaweiThemesStorage.canRead(context)) {
            autoSelectCurrentTheme()
        } else {
            autoSourcePermissionPending = true
            if (HuaweiThemesStorage.requiresAllFilesAccess()) {
                allFilesAccessLauncher.launch(HuaweiThemesStorage.allFilesAccessIntent(context))
            } else {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    "Tema Yapıcı · Huawei",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                )
                HorizontalDivider()
                wizardPages.forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(item.title) },
                        selected = page == item,
                        onClick = { navigateTo(item) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            selectedApp?.let(::appTitle)
                                ?: selectedAppPopupDrawable?.let { "Kutucuk: ${it.resourcePath}" }
                                ?: page.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Text("☰", fontSize = 27.sp)
                        }
                    },
                )
            },
            bottomBar = {
                WizardNavigationBar(
                    currentStep = wizardStepIndex,
                    totalSteps = wizardPages.size,
                    nextEnabled = state.sourceLoaded,
                    onPrevious = if (wizardStepIndex > 0) {
                        { navigateTo(wizardPages[wizardStepIndex - 1]) }
                    } else {
                        null
                    },
                    onNext = if (wizardStepIndex < wizardPages.lastIndex) {
                        { navigateTo(wizardPages[wizardStepIndex + 1]) }
                    } else {
                        null
                    },
                )
            },
        ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (state.loading) {
                LoadingPane("Telefondan seçilen tema paketi okunuyor…")
            } else {
                state.failure?.let { error ->
                    Text("Şablon yüklenemedi: $error", color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                }
                if (!state.sourceLoaded && page != EditorPage.METADATA) {
                    Text("Bu bölümü kullanmak için önce telefondaki mevcut tema paketinin yüklenmesini bekleyin.")
                } else {
                when (page) {
                    EditorPage.METADATA -> MetadataPage(
                        state = state,
                        chooseHome = { pendingPopupImagePath = HOME_WALLPAPER_TOKEN; wallpaperPicker.launch(arrayOf("image/*")) },
                        chooseLock = { pendingPopupImagePath = LOCK_WALLPAPER_TOKEN; wallpaperPicker.launch(arrayOf("image/*")) },
                    )

                    EditorPage.FONTS -> FontsPage(
                        state = state,
                        message = fontError,
                        chooseRegular = {
                            pendingFont = FontSelection.REGULAR
                            fontPicker.launch(arrayOf("*/*"))
                        },
                        chooseBold = {
                            pendingFont = FontSelection.BOLD
                            fontPicker.launch(arrayOf("*/*"))
                        },
                    )

                    EditorPage.APP_COLORS -> when {
                        selectedAppPopupDrawable != null -> PopupDrawableEditor(
                            state = state,
                            target = selectedAppPopupDrawable!!,
                            onBack = { selectedAppPopupDrawable = null },
                            chooseCorner = { target, corner ->
                                pendingPopupElementCorner = PopupElementCornerSelection(
                                    decorationKey = popupImageKey(target.componentEntryName, target.resourcePath),
                                    corner = corner,
                                )
                                popupElementCornerPicker.launch(arrayOf("image/*"))
                            },
                        )

                        selectedApp == null -> AppColorList(state.appThemes, onSelect = { selectedApp = it })

                        else -> AppColorEditor(
                            state = state,
                            app = selectedApp!!,
                            popupTargets = state.popupTargets.filter { target ->
                                target.componentEntryName == selectedApp!!.component.hwtEntryName &&
                                    target.componentEntryName != PHONE_COMPONENT
                            },
                            onBack = { selectedApp = null },
                            editPopup = { target -> selectedAppPopupDrawable = target },
                            chooseBackground = { app, resourcePath ->
                                pendingAppBackground = AppBackgroundSelection(app.component.hwtEntryName, resourcePath)
                                appBackgroundPicker.launch(arrayOf("image/*"))
                            },
                            chooseAllBackgrounds = { app ->
                                if (app.backgroundResources.isNotEmpty()) {
                                    pendingAppBackground = AppBackgroundSelection(
                                        component = app.component.hwtEntryName,
                                        resourcePath = app.backgroundResources.first(),
                                        resourcePaths = app.backgroundResources,
                                    )
                                    appBackgroundPicker.launch(arrayOf("image/*"))
                                }
                            },
                        )
                    }

                    EditorPage.POPUPS -> if (selectedAppPopupDrawable != null) {
                        PopupDrawableEditor(
                            state = state,
                            target = selectedAppPopupDrawable!!,
                            onBack = { selectedAppPopupDrawable = null },
                            chooseCorner = { target, corner ->
                                pendingPopupElementCorner = PopupElementCornerSelection(
                                    decorationKey = popupImageKey(target.componentEntryName, target.resourcePath),
                                    corner = corner,
                                )
                                popupElementCornerPicker.launch(arrayOf("image/*"))
                            },
                        )
                    } else {
                        PopupPage(
                            state = state,
                            editDrawable = { target -> selectedAppPopupDrawable = target },
                            chooseCorner = { corner ->
                                pendingPopupCorner = corner
                                popupCornerPicker.launch(arrayOf("image/*"))
                            },
                        )
                    }

                    EditorPage.CONTROL_CENTER -> ControlCenterPage(
                        state = state,
                        chooseImage = { component, resourcePaths ->
                            pendingControlCenterImage = component to resourcePaths
                            controlCenterImagePicker.launch(arrayOf("image/*"))
                        },
                    )

                    EditorPage.ICONS -> IconsPage(
                        state = state,
                        chooseIcon = { slot ->
                            pendingIconSlot = slot
                            iconPicker.launch(arrayOf("image/*"))
                        },
                        chooseFrame = {
                            iconFramePicker.launch(arrayOf("image/png"))
                        },
                        onFrameStyleChange = { style ->
                            state.iconFrameStyle = style
                            if (style != IconFrameStyle.CUSTOM) state.iconFrameImage = null
                        },
                        onFrameColorChange = { state.iconFrameColor = it },
                        iconFrameOutline = state.iconFrameOutline,
                        onFrameOutlineChange = { state.iconFrameOutline = it },
                    )

                    EditorPage.EXPORT -> ExportPage(
                        state = state,
                        startExport = {
                            val invalid = invalidColorEntries(state)
                            if (state.sourceLoaded && invalid.isEmpty()) {
                                requestDirectExport(themeFileName(state.title))
                            } else if (!state.sourceLoaded) {
                                state.exportResult = "Önce kaynak tema paketinin yüklenmesini bekleyin."
                            } else {
                                state.exportResult = "Renk alanlarında #RRGGBB veya #AARRGGBB kullanın:\n" + invalid.joinToString("\n")
                            }
                        },
                        openThemesApp = {
                            val launch = context.packageManager.getLaunchIntentForPackage(
                                "com.huawei.android.thememanager",
                            )
                            if (launch != null) context.startActivity(launch)
                            else state.exportResult = (state.exportResult ?: "") +
                                "\nTema uygulaması açılamadı."
                        },
                        applyWallpapers = {
                            scope.launch {
                                state.exportResult = withContext(Dispatchers.IO) {
                                    applyWallpapersDirectly(context, state.homeWallpaper, state.lockWallpaper)
                                        ?: "Duvar kağıtları uygulandı."
                                }
                            }
                        },
                    )
                }
                }
            }
        }
    }
}
}

















private fun isOpenTypeFont(context: Context, uri: Uri): Boolean = runCatching {
    val header = ByteArray(4)
    val length = requireNotNull(context.contentResolver.openInputStream(uri)).use { input -> input.read(header) }
    if (length != header.size) return@runCatching false
    val tag = header.toString(Charsets.US_ASCII)
    (header[0] == 0.toByte() && header[1] == 1.toByte() && header[2] == 0.toByte() && header[3] == 0.toByte()) ||
        tag == "OTTO" || tag == "true" || tag == "typ1"
}.getOrDefault(false)
