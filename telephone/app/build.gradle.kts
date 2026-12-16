import java.util.Properties

plugins {
    id("com.android.application")
}

// Clé de signature : telephone/signature/keystore.properties (non versionné)
val signatureProps = Properties().apply {
    val f = rootProject.file("signature/keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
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
    signingConfigs {
        if (signatureProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(signatureProps.getProperty("storeFile"))
                storePassword = signatureProps.getProperty("storePassword")
                keyAlias = signatureProps.getProperty("keyAlias")
                keyPassword = signatureProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        getByName("release") {
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("com.huawei.hms:wearengine:5.0.3.303")
}
