// AGP 9 menyertakan dukungan Kotlin bawaan (built-in Kotlin), sehingga plugin kotlin-android tidak lagi dipakai.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
