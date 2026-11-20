plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.hwt.temayapici"
    compileSdk = 36

    defaultConfig {
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "brand"
    productFlavors {
        create("huawei") {
            dimension = "brand"
            // Orijinal APK telefonda duruyorsa aynı paket adı imza farkı yüzünden
            // "uygulama yüklenmedi" hatası verir. Bu kimlik yan yana kurulmasını sağlar.
            applicationId = "com.hwt.temayapici.rebuilt"
            manifestPlaceholders["appLabel"] = "HWT Tema Yapıcı (Yeni)"
            buildConfigField("String", "BUILD_BRAND", "\"HUAWEI\"")
        }
        create("xiaomi") {
            dimension = "brand"
            applicationId = "com.hwt.temayapici.xiaomi"
            manifestPlaceholders["appLabel"] = "MTZ Tema Yapıcı"
            buildConfigField("String", "BUILD_BRAND", "\"XIAOMI\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// AGP 9 built-in Kotlin currently omits these directories from the unit-test worker
// classpath when the Windows project path contains non-ASCII characters.
dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
}
