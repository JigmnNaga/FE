plugins {
    // Android
    alias(libs.plugins.android.application) apply false

    // Kotlin
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false

    // Dependency Injection
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false

    // Google Services (Firebase)
    alias(libs.plugins.google.services) apply false
}