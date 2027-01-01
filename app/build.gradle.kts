plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
import java.io.FileInputStream
import java.util.Properties

// Release signing comes from CI secrets (env) or a local keystore.properties
// (git-ignored) for manual builds. There is deliberately no debug/unsigned
// fallback: packaging a release build without signing credentials fails.
val keystoreProps = Properties()
val keystorePropsFile = rootProject.file("keystore.properties")
if (keystorePropsFile.exists()) keystoreProps.load(FileInputStream(keystorePropsFile))

val envKeystorePath = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val envStorePassword = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val envKeyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
val envKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
val hasEnvSigning = envKeystorePath != null && envStorePassword != null &&
    envKeyAlias != null && envKeyPassword != null && file(envKeystorePath).exists()
val hasPropsSigning = keystorePropsFile.exists() &&
    listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
        .all { !(keystoreProps[it] as? String).isNullOrBlank() }
val hasReleaseSigning = hasEnvSigning || hasPropsSigning

val releasePackagingTasks = setOf(
    "assembleRelease", "bundleRelease", "packageRelease", "assemble", "bundle", "build"
)
val requestedTasks = gradle.startParameter.taskNames.map { it.substringAfterLast(':') }
if (!hasReleaseSigning && requestedTasks.any { it in releasePackagingTasks }) {
    throw GradleException(
        "Release signing credentials are missing. In CI, set the KEYSTORE_BASE64, " +
            "KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD secrets (the workflow decodes " +
            "KEYSTORE_BASE64 to KEYSTORE_PATH); locally, provide keystore.properties. " +
            "Refusing to build an unsigned/debug-signed release APK."
    )
}

android {
    namespace = "com.smartscanner.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.smartscanner.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 15
        versionName = "3.2.0"
    }
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                if (hasEnvSigning) {
                    storeFile = file(envKeystorePath!!)
                    storePassword = envStorePassword
                    keyAlias = envKeyAlias
                    keyPassword = envKeyPassword
                } else {
                    storeFile = file(keystoreProps["storeFile"] as String)
                    storePassword = keystoreProps["storePassword"] as String
                    keyAlias = keystoreProps["keyAlias"] as String
                    keyPassword = keystoreProps["keyPassword"] as String
                }
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    // Official WireGuard embeddable tunnel library (Apache-2.0), GoBackend.
    implementation("com.wireguard.android:tunnel:1.0.20260102")
    // AmneziaWG embeddable tunnel library (Apache-2.0).
    implementation("com.zaneschepke:amneziawg-android:2.0.7")
    implementation("androidx.core:core-ktx:1.15.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    testImplementation("junit:junit:4.13.2")
}
