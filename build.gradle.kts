plugins {
    id("com.android.application") version "9.2.1" apply false
    id("com.android.library") version "9.2.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
}

/** The value of FORCE_PRODUCTION_ADS for the BuildConfig of the demo apps. */
val forceProductionAds: String by extra(property("FORCE_PRODUCTION_ADS").toString().also {
    if (it !in listOf("true", "false")) {
        throw GradleException("FORCE_PRODUCTION_ADS must be true or false: $it")
    }
})
