import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

/**
 * Klucz przesyłania (upload key) do Sklepu Play — poza repozytorium:
 * plik keystore.properties w katalogu głównym (storeFile, storePassword, keyAlias, keyPassword)
 * albo zmienne środowiskowe GK2_KEYSTORE_FILE / _PASSWORD / GK2_KEY_ALIAS / GK2_KEY_PASSWORD (CI).
 * Bez nich wydanie buduje się niepodpisane (do sprawdzenia lokalnego).
 */
val releaseSigning: Map<String, String>? = run {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        val props = Properties().apply { file.inputStream().use(::load) }
        listOf("storeFile", "storePassword", "keyAlias", "keyPassword").associateWith { props.getProperty(it) ?: "" }
    } else {
        System.getenv("GK2_KEYSTORE_FILE")?.let { path ->
            mapOf(
                "storeFile" to path,
                "storePassword" to System.getenv("GK2_KEYSTORE_PASSWORD").orEmpty(),
                "keyAlias" to System.getenv("GK2_KEY_ALIAS").orEmpty(),
                "keyPassword" to System.getenv("GK2_KEY_PASSWORD").orEmpty(),
            )
        }
    }
}

android {
    namespace = "com.wordpress.swiateklukasz.gk2"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        // Identyfikator w Sklepie Play — po pierwszej publikacji nie można go zmienić.
        // (Pakiet kodu, namespace, zostaje com.wordpress.swiateklukasz.gk2 — nie jest widoczny w sklepie.)
        applicationId = "io.github.rzezimioszek.gk2"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        // Kolejne wydania: zwiększaj versionCode (Sklep Play przyjmuje tylko większy niż poprzedni).
        versionCode = 200
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        releaseSigning?.let { cfg ->
            create("release") {
                storeFile = rootProject.file(cfg.getValue("storeFile"))
                storePassword = cfg.getValue("storePassword")
                keyAlias = cfg.getValue("keyAlias")
                keyPassword = cfg.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Interfejs jest po polsku — bez tłumaczeń bibliotek na ~80 języków (mniejszy pakiet).
    androidResources {
        localeFilters += listOf("pl", "en")
    }
}

dependencies {
    implementation(project(":core:geodesy"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.maplibre.android)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
