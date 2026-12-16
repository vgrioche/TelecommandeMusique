plugins {
    id("com.android.application")
}

android {
    namespace = "fr.proip.montremusique"
    compileSdk = 34

    defaultConfig {
        applicationId = "fr.proip.montremusique"
        minSdk = 28
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("com.huawei.hms:wearengine:5.0.3.303")
}
