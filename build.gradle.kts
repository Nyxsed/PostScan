import java.util.Properties

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.vkid.manifest.placeholders) apply true
}

// Защищённый ключ VK ID: local.properties, иначе gradle-свойство (-P, gradle.properties) или переменная окружения
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val vkidSecret: String? = localProperties.getProperty("VKID_CLIENT_SECRET")
    ?: providers.gradleProperty("VKID_CLIENT_SECRET").orNull
    ?: providers.environmentVariable("VKID_CLIENT_SECRET").orNull

if (vkidSecret.isNullOrBlank()) {
    logger.warn("VKID_CLIENT_SECRET не задан: вход через VK ID в этой сборке не заработает")
}

vkidManifestPlaceholders {
    vkidRedirectHost = "vk.com"
    vkidRedirectScheme = "vk53523600"
    vkidClientId = "53523600"
    vkidClientSecret = vkidSecret?.trim().orEmpty()
}