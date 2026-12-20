import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use(::load)
}

fun propOrDefault(key: String, defaultValue: String): String {
    val fromLocal = localProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
    val fromGradle = (project.findProperty(key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
    return fromLocal ?: fromGradle ?: defaultValue
}

val releaseServerUrl = propOrDefault("RELEASE_SERVER_URL", "https://CHANGE-ME.example.com/")
val enableReleaseScreenProtection = propOrDefault("ENABLE_RELEASE_SCREEN_PROTECTION", "true").toBooleanStrictOrNull() ?: true

android {
    namespace = "com.example.healio"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.example.healio"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "3.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Satu sumber kebenaran: basis pengetahuan bawaan dibaca langsung dari folder kb/ di root repositori ini.
    sourceSets {
        getByName("main") {
            assets.directories.add("../kb")
        }
    }

    buildTypes {
        debug {
            // Server pengembangan lokal (10.0.2.2 = localhost komputer dari emulator Android).
            buildConfigField("String", "DEFAULT_SERVER_URL", "\"http://10.0.2.2:3000/\"")
            // Bebas screenshot/mirroring di build debug untuk dokumentasi dan demo expo.
            buildConfigField("boolean", "ENABLE_SCREEN_PROTECTION", "false")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // URL produksi/tunnel HTTPS dikonfigurasi lewat local.properties atau gradle.properties (RELEASE_SERVER_URL).
            buildConfigField("String", "DEFAULT_SERVER_URL", "\"$releaseServerUrl\"")
            // Aktif di release; dapat dimatikan lewat ENABLE_RELEASE_SCREEN_PROTECTION=false bila butuh demo/rekam layar.
            buildConfigField("boolean", "ENABLE_SCREEN_PROTECTION", "$enableReleaseScreenProtection")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
