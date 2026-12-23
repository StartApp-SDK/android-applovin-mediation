plugins {
    id("com.android.library")
}

val versionName: String by project

android {
    namespace = "com.startapp.mediation.applovin"
    compileSdk = 37

    defaultConfig {
        minSdk = 21

        aarMetadata {
            minCompileSdk = 36
        }
    }

    defaultConfig {
        buildConfigField("String", "VERSION_NAME", "\"$versionName\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // a new process and empty app data for each instrumented test: the adapter keeps its initialization in
        // static fields, AppLovin and the Start.io SDK keep the privacy settings in SharedPreferences
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        targetSdk = 37
    }

    lint {
        targetSdk = 37
    }
}

dependencies {
    api("com.applovin:applovin-sdk:[13.2,14)")
    api("com.startapp:inapp-sdk:[6.0.0,7)")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:rules:1.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestUtil("androidx.test:orchestrator:1.6.1")
}

apply(from = "$rootDir/sonatype-central-publish.gradle")

// checked before any task runs: the Sonatype tasks before and after the publish task call the Sonatype API
gradle.taskGraph.whenReady {
    if (versionName.isBlank() && allTasks.any { it.project == project && it.name.startsWith("publish") }) {
        throw GradleException("versionName is empty: pass -PversionName=<version> to publish")
    }
}
