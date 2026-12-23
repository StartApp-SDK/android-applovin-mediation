plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.startiodemo.applovin.compose"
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    implementation(project(":lib-adapter"))

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3:1.4.0")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
