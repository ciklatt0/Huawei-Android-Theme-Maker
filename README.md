# HWT Tema Yapıcı

Huawei EMUI için HWT tema düzenleyicisidir. Uygulama APK içine gömülü bir tema paketini düzenlemez; açılışta telefondaki mevcut HWT paketinin geçici kopyasını kullanır.

> 🚧 **Bu proje yapım aşamasındadır (WIP).** Henüz bitmemiştir; bazı özellikler gerçek Huawei cihazda doğrulanmamıştır.

## Kaynak paket desteği

1. Açılışta telefonda erişilebilir `.hwt` paketleri otomatik aranır.
2. Kaynak paket uygulamanın geçici `cache` alanına kopyalanır; telefondaki özgün dosya değiştirilmez.
3. HWT içinde `theme.xml` kaynakları, paket arşivleri, ikon arşivi, duvar kâğıtları ve fontlar okunur.

## Kaynak paket akışı

Bulunan dosya uygulamanın geçici `cache` alanına çalışma kopyası olarak alınır. Paketler ve tema XML dosyaları bu kopyadan taranır; renk, pop-up, uygulama arka planı, ikon, kontrol paneli ve font düzenlemeleri yalnızca kopyaya uygulanır. Uygulama yeniden açıldığında çalışma kopyası temizlenir ve kaynak paket yeniden bulunur.

Android aktif temanın özel klasör yollarını uygulamalara tek bir genel API ile sunmadığı için uygulama erişilebilir ortak `Huawei/Themes` konumunu tarar. Ağ erişimi kullanılmaz.

Uygula düğmesi, çıktı konumu sormadan `.hwt` dosyasını `Dahili depolama/Huawei/Themes` içine yazar. Yazma sonrası dosya herkese okunabilir yapılır, `MediaScanner` taramasına ek olarak `MEDIA_SCANNER_SCAN_FOLDER` ve `MEDIA_SCANNER_SCAN_FILE` yayınları gönderilir; böylece Temalar uygulaması listeyi yeniden başlatmadan yeniler. Buna rağmen görünmezse Temalar uygulamasını kapatıp yeniden açın. Android 11 ve üzerindeki ilk kullanımda yalnızca sistemin “tüm dosyalara erişim” izni bir kez verilir; klasör seçicisi açılmaz. HWT içindeki mevcut `preview`, duvar kâğıdı ve seçilmemiş bileşenler korunur; ikon seçildiğinde özgün `icons` arşivi korunarak yalnız seçilen paket ikonları değiştirilir. İkon sayfasında şekil (kare, yuvarlatılmış, daire, squircle veya özel PNG), ince kontur/çerçeve, arka plan kartı ve tüm ikonlar için opaklık ayarlanabilir.

## Derleme

Android Studio ile projeyi açıp `huawei` varyantını derleyin:

| Varyant | Paket adı | Çıktı |
|---|---|---|
| `huaweiDebug` | `com.hwt.temayapici.rebuilt` | `app/build/outputs/apk/huawei/debug/app-huawei-debug.apk` |

Gradle wrapper (`gradlew`) repoya eklidir. JDK 21 + Android SDK 36 gerekir:

```
./gradlew.bat :app:assembleHuaweiDebug
./gradlew.bat :app:testHuaweiDebugUnitTest
```

> Not: Proje yolu Türkçe karakter içeriyorsa (`Yeni klasör` gibi) AGP 9 unit-test worker classpath bug'ı yüzünden flavour test görevleri `ClassNotFoundException` verir. Derleme başarılı olur, testler koşmaz. Çözüm: projeyi ASCII bir yola kopyalayıp testleri orada koşun (`C:\tmp\HwtAscii` gibi). Kalıcı çözüm için projeyi ASCII bir klasöre taşımayı planlayın.

## Mimari

```
app/src/main/java/com/hwt/temayapici/
  MainActivity.kt          # wizard akışı + izin/picker orkestrasyonu
  editor/
    EditorState.kt         # EditorState + asExportRequest + isRequestValid/invalidColorEntries
    EditorPage.kt          # wizard sayfaları + FontSelection
    ControlCenter.kt       # kontrol paneli renk/hit-target + helpers
    EditorHelpers.kt       # launcher slot, label, ikon bitmap, font magic
  ui/
    MetadataPage.kt, FontsPage.kt, ExportPage.kt
    AppColors.kt, Popup.kt, ControlCenterUi.kt
    IconsUi.kt
    common/Common.kt       # WizardNavigationBar, FileChoice, LoadingPane
    common/ColorPicker.kt  # HexColorField, palet, HSVA slider'ları
  util/
    ThemeKeys.kt           # override key üretimi + themeFileName + HEX_COLOR
    ThemeConstants.kt      # SYSTEM_UI_COMPONENT, token'lar, session dir
    ColorUtils.kt          # Hsva + hex/HSVA dönüşümleri
  data/                    # ThemeRepository + HWT okuyucu + ThemeXml
  export/                  # HwtExporter + HuaweiThemesStorage + ImageTransformer
  model/                   # ThemeModels
app/src/test/              # JVM unit testleri (ThemeXml, Classifier, Keys, Validation)
```

`MainActivity` içindeki saf mantık `editor/` + `util/` paketlerine taşındı; UI sayfalarının `ui/` paketine bölünmesi sürüyor.

## Font notları

* `HwtExporter` fontları `fonts/Roboto-*.ttf + DroidSans*.ttf` olarak yazar (EMUI 10/11 konvansiyonu).
* `HuaweiThemesStorage.prepareWorkingCopy()` eksik framework'leri başka HWT'den tamamlar.
