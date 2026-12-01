plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
val firebaseEnabled = file("google-services.json").isFile
if (firebaseEnabled) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}
val releaseVersion = providers.gradleProperty("releaseVersion").orElse("1.0.0").get()
val parts = releaseVersion.split(".").map { it.toInt() }
require(parts.size == 3 && parts.all { it in 0..999 } && parts[0] <= 20)
val versionNumber = parts[0] * 1000000 + parts[1] * 1000 + parts[2]
require(versionNumber > 0)
val keyFile = System.getenv("KEYSTORE_PATH")
val signReady = listOf(keyFile, System.getenv("KEYSTORE_PASSWORD"), System.getenv("KEY_ALIAS"), System.getenv("KEY_PASSWORD")).all { !it.isNullOrBlank() }
val optimize = !providers.gradleProperty("noMinify").isPresent
android {
    namespace = "kz.automarket.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "kz.automarket.app"
        minSdk = 23
        targetSdk = 36
        versionCode = versionNumber
        versionName = releaseVersion
        buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseEnabled.toString())
        buildConfigField("boolean", "PRICE_SORT", (releaseVersion != "0.1.0").toString())
        buildConfigField("boolean", "EXPORT_ENABLED", (versionNumber >= 1001000).toString())
        buildConfigField("boolean", "SIMULATED_BUG", (releaseVersion == "1.2.0").toString())
    }
    signingConfigs {
        if (signReady) create("production") {
            storeFile = file(keyFile!!)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("String", "API_URL", "\"https://dev.example.invalid/\"")
        }
        create("staging") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            matchingFallbacks += listOf("debug")
            buildConfigField("String", "API_URL", "\"https://staging.example.invalid/\"")
        }
        release {
            isMinifyEnabled = optimize
            isShrinkResources = optimize
            if (signReady) signingConfig = signingConfigs.getByName("production")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_URL", "\"https://production.example.invalid/\"")
        }
    }
    buildFeatures { buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.16.0"))
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-analytics")
    testImplementation("junit:junit:4.13.2")
}
