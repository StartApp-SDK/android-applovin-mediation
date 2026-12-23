plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.startiodemo.applovin.java"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.startiodemo.applovin"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("boolean", "FORCE_PRODUCTION_ADS", rootProject.extra["forceProductionAds"].toString())
        testInstrumentationRunnerArguments["forceProductionAds"] = rootProject.extra["forceProductionAds"].toString()
    }

    // FullScreenAdTest is shared by both demo apps
    sourceSets["androidTest"].java.srcDir("../demo-test/java")

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":lib-adapter"))

    implementation("androidx.appcompat:appcompat:[1,2)")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}

