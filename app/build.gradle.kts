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
    namespace = "com.example.screna"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.example.screna"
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

// Otomatis aktifkan adb reverse tcp:3000 tcp:3000 setiap kali build/install debug dijalankan
// agar HP fisik via kabel USB selalu tersambung ke server lokal tanpa perintah manual.
tasks.register("syncDebugAdbReverse") {
    group = "screna"
    description = "Sets up adb reverse tcp:3000 tcp:3000 on connected USB devices for debug runs."
    doLast {
        try {
            val isWindows = System.getProperty("os.name").lowercase().contains("win")
            val adbExe = if (isWindows) "adb.exe" else "adb"
            val candidates = buildList {
                localProps.getProperty("sdk.dir")?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    add(file("$it/platform-tools/$adbExe"))
                }
                System.getenv("ANDROID_HOME")?.takeIf { it.isNotBlank() }?.let {
                    add(file("$it/platform-tools/$adbExe"))
                }
                System.getenv("ANDROID_SDK_ROOT")?.takeIf { it.isNotBlank() }?.let {
                    add(file("$it/platform-tools/$adbExe"))
                }
                System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let {
                    add(file("$it/Android/Sdk/platform-tools/$adbExe"))
                }
            }
            val adbFile = candidates.firstOrNull { it.exists() } ?: return@doLast
            val devProc = ProcessBuilder(adbFile.absolutePath, "devices")
                .redirectErrorStream(true)
                .start()
            val devOut = devProc.inputStream.bufferedReader().readText()
            devProc.waitFor()
            val serials = devOut.lineSequence()
                .map { it.trim() }
                .filter { it.endsWith("\tdevice") || it.contains(Regex("\\s+device$")) }
                .map { it.split(Regex("\\s+")).first() }
                .filter { it.isNotBlank() && !it.startsWith("emulator-") }
                .toList()
            serials.forEach { serial ->
                val proc = ProcessBuilder(adbFile.absolutePath, "-s", serial, "reverse", "tcp:3000", "tcp:3000")
                    .redirectErrorStream(true)
                    .start()
                proc.inputStream.bufferedReader().readText()
                val exit = proc.waitFor()
                if (exit == 0) {
                    logger.lifecycle("[Screna] adb reverse tcp:3000 tcp:3000 aktif di perangkat USB $serial")
                }
            }
        } catch (_: Throwable) {
            // Jangan pernah menggagalkan build bila tidak ada HP USB / lingkungan CI
        }
    }
}

tasks.matching { it.name == "assembleDebug" || it.name == "installDebug" }.configureEach {
    finalizedBy("syncDebugAdbReverse")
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
