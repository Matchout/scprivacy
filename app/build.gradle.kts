plugins {
    id("com.android.application")
}

android {
    namespace = "com.miui.scprivacy"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.miui.scprivacy"
        minSdk = 26
        targetSdk = 34
        versionCode = (System.getenv("VER_CODE") ?: "1").toInt()
        versionName = System.getenv("VER_FULL") ?: "0.1.0"
        val manifests = System.getenv("SC_MANIFESTS") ?: ""
        require(manifests.isEmpty() || manifests.matches(Regex("[a-fA-F0-9]{64}(,[a-fA-F0-9]{64})*")))
        buildConfigField("String", "SC_MANIFESTS", "\"" + manifests + "\"")
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
}
