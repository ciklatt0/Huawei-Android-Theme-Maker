# HWT Tema Yapıcı

Huawei HWT ve Xiaomi/MIUI MTZ tema düzenleyicisidir. Uygulama APK içine gömülü bir tema paketini düzenlemez; açılışta seçilen marka için telefondaki mevcut paketin geçici kopyasını kullanır.

## Marka ve paket desteği

1. Açılışta Huawei veya Xiaomi seçilir.
2. Huawei için erişilebilir `.hwt`, Xiaomi için erişilebilir `.mtz` paketleri otomatik aranır.
3. Kaynak paket uygulamanın geçici `cache` alanına kopyalanır; telefondaki özgün dosya değiştirilmez.
4. HWT içinde `theme.xml`, MTZ içinde `theme_values.xml` / `theme_fallback.xml` kaynakları okunur. MTZ'nin `com.*` paketleri ve `framework-res` benzeri framework girdileri korunur; mevcut cihazda bulunmayan uygulamalar renk listesinde gösterilmez.

## Kaynak paket akışı

Bulunan dosya uygulamanın geçici `cache` alanına çalışma kopyası olarak alınır. Paketler ve tema XML dosyaları bu kopyadan taranır; renk, popup, arka plan, ikon, kontrol paneli (Huawei'de referans görselli, Xiaomi'de kutucuk ızgaralı) ve (HWT için) font düzenlemeleri yalnızca kopyaya uygulanır. Uygulama yeniden açıldığında çalışma kopyası temizlenir ve kaynak paket yeniden seçilir.

Android/Huawei ve MIUI aktif temanın özel klasör yollarını uygulamalara tek bir genel API ile sunmadığı için uygulama erişilebilir ortak Huawei/Theme ve MIUI/Theme konumlarını tarar. Ağ erişimi kullanılmaz.

Uygula düğmesi, çıktı konumu sormadan `.hwt` dosyasını `Dahili depolama/Huawei/Themes` içine yazar. Xiaomi'de telefonda `MIUI/theme` ve `MIUI/Themes` klasörlerinden hangileri varsa **hepsine** aynı `.mtz` kopyalanır; çünkü ROM sürümüne göre Temalar uygulaması bunlardan yalnız birini tarar. Yazma sonrası dosya herkese okunabilir yapılır, `MediaScanner` taramasına ek olarak `MEDIA_SCANNER_SCAN_FOLDER` ve `MEDIA_SCANNER_SCAN_FILE` yayınları gönderilir; böylece Temalar uygulaması listeyi yeniden başlatmadan yeniler. Buna rağmen görünmezse Temalar uygulamasını kapatıp yeniden açın, ya da dosya yöneticisinden `.mtz` dosyasına dokunup Temalar ile açın. Android 11 ve üzerindeki ilk kullanımda yalnızca sistemin “tüm dosyalara erişim” izni bir kez verilir; klasör seçicisi açılmaz. MTZ/HWT içindeki mevcut `preview`, duvar kâğıdı ve seçilmemiş bileşenler korunur; ikon seçildiğinde özgün `icons` arşivi korunarak yalnız seçilen paket ikonları değiştirilir. İkon sayfasında çerçeve de seçilebilir (kare, yuvarlatılmış, daire, squircle veya şeffaf PNG) ile çerçeve rengi: Huawei'de maske/kontur dosyası olarak, Xiaomi'de şekil PNG'nin içine işlenerek uygulanır.

## Xiaomi eklentileri

Xiaomi seçildiğinde MTZ içindeki `plugin_config.xml`, `clock_2x4` ve `lockscreen` arşivleri taranır. Batarya şarj animasyonu, takvim, hava durumu, kilit ekranı saati ve ana ekran saati ayrı hedefler olarak gösterilir. Kaynakta olmayan hedefler de boş bir düzenleyici olarak görülebilir; uygulama Xiaomi'nin telifli eklenti görsellerini paketlemez.

İndirilenler'den alınan `plugin_placeholder.jpg` yalnızca seçim ekranı önizlemesidir ve kullanıcı bir dosya seçmedikçe MTZ'ye yazılmaz. Kullanıcı isterse tam bir ZIP eklentisi seçebilir veya bulunan iç PNG/JPG/WebP kaynaklarını tek tek değiştirebilir. XML içindeki renkler, Theme Studio'daki kaynak düzenleyicisine benzer şekilde paletle güncellenir. Mevcut MIUI manifestleri ve tetikleyicileri korunur; veri katmanındaki mekanik, saatleri dakika aralığında, hava durumunu 30 dakikada, takvimi gün aralığında ve şarj animasyonlarını pil durumunda seçer. Bu seçim fotoğrafın kendisini döndürmez ve henüz arayüzde ayar olarak gösterilmez.

## Derleme

Android Studio ile projeyi açıp istediğiniz marka varyantını derleyin. İki ayrı uygulama çıkar:

| Varyant | Paket adı | Çıktı |
|---|---|---|
| `huaweiDebug` | `com.hwt.temayapici.rebuilt` | `app/build/outputs/apk/huawei/debug/app-huawei-debug.apk` |
| `xiaomiDebug` | `com.hwt.temayapici.xiaomi` | `app/build/outputs/apk/xiaomi/debug/app-xiaomi-debug.apk` |

Her varyant kendi markasına sabittir; uygulama içinde marka seçme dialogu yoktur.

Gradle wrapper (`gradlew`) repoya eklidir. JDK 21 + Android SDK 36 gerekir:

```
./gradlew.bat :app:assembleHuaweiDebug :app:assembleXiaomiDebug
./gradlew.bat :app:testHuaweiDebugUnitTest :app:testXiaomiDebugUnitTest
```

> Not: Proje yolu Türkçe karakter içeriyorsa (`Yeni klasör` gibi) AGP 9 unit-test worker classpath bug'ı yüzünden flavour test görevleri `ClassNotFoundException` verir. Derleme başarılı olur, testler koşmaz. Çözüm: projeyi ASCII bir yola kopyalayıp testleri orada koşun (`C:\tmp\HwtAscii` gibi). Kalıcı çözüm için projeyi ASCII bir klasöre taşımayı planlayın.

## Mimari

```
app/src/main/java/com/hwt/temayapici/
  MainActivity.kt          # ~860 satır: wizard akışı + izin/picker orkestrasyonu
  editor/
    EditorState.kt         # EditorState + asExportRequest + isRequestValid/invalidColorEntries
    EditorPage.kt          # wizard sayfaları + FontSelection
    ControlCenter.kt       # kontrol paneli renk/hit-target + helpers
    EditorHelpers.kt       # launcher slot, label, ikon bitmap, font magic
  ui/
    MetadataPage.kt, FontsPage.kt, ExportPage.kt
    AppColors.kt, Popup.kt, ControlCenterUi.kt
    XiaomiUi.kt, IconsUi.kt
    common/Common.kt       # WizardNavigationBar, FileChoice, LoadingPane
    common/ColorPicker.kt  # HexColorField, palet, HSVA slider'ları
  util/
    ThemeKeys.kt           # override key üretimi + themeFileName + HEX_COLOR
    ThemeConstants.kt      # SYSTEM_UI_COMPONENT, token'lar, session dir
    ColorUtils.kt          # Hsva + hex/HSVA dönüşümleri
  data/                    # ThemeRepository + HWT/MTZ okuyucular + ThemeXml
  export/                  # Hwt/MtzExporter + ImageTransformer + Storage
  model/                   # ThemeModels, ThemeFormat, XiaomiPluginModels
app/src/test/              # JVM unit testleri (ThemeXml, Classifier, Mechanics, Keys, Validation)
```

`MainActivity` içindeki saf mantık `editor/` + `util/` paketlerine taşındı; UI sayfalarının `ui/` paketine bölünmesi sürüyor.

## Font notları (keşif)

* Örnek MTZ'lerde (`xiaomi-source.mtz`, `device-current.mtz`) `fonts/` yok; `com.miui.home` boş ZIP (22 byte). Xiaomi font desteği için font içeren bir MTZ örneği gerekli — şu an Fonts sayfası Xiaomi'de stub.
* Örnek HWT (`Aquamarine.hwt`) minimal: `launcher + icons + preview + wallpaper + unlock/theme.xml`, `framework-res*` ve `fonts/` yok. `HuaweiThemesStorage.prepareWorkingCopy()` eksik framework'leri başka HWT'den tamamlar; `HwtExporter` fontları `fonts/Roboto-*.ttf + DroidSans*.ttf` olarak yazar (EMUI 10/11 konvansiyonu).
