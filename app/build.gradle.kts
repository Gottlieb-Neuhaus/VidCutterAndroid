plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "org.vidcutter.android"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.vidcutter.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.1.2-dev"
    }
    // Local unsigned-development builds may use the standard debug key.
    // CI distribution builds must provide the permanent signing key.
    val developmentKeyPath = System.getenv("VIDCUTTER_KEYSTORE")
    if (!developmentKeyPath.isNullOrBlank()) {
        val developmentKey = signingConfigs.create("permanentDevelopment") {
            storeFile = file(developmentKeyPath)
            storeType = "PKCS12"
            storePassword = requireNotNull(System.getenv("VIDCUTTER_KEY_PASSWORD"))
            keyAlias = "vidcutter-dev"
            keyPassword = requireNotNull(System.getenv("VIDCUTTER_KEY_PASSWORD"))
        }
        buildTypes.getByName("debug").signingConfig = developmentKey
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.media3:media3-exoplayer:1.9.0")
    implementation("androidx.media3:media3-ui:1.9.0")
    testImplementation("junit:junit:4.13.2")
}
