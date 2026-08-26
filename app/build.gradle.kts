import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
}

// Secrets live in local.properties, which is gitignored, so keys stay out of the repo.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.example.kalakshetra"
    compileSdk = 36

    defaultConfig {
        // The published identity of the app. Cannot contain "com.example", which the
        // Play Store rejects. Changing this requires a matching Android app in the
        // Firebase project, because google-services.json is keyed to it.
        //
        // namespace above stays com.example.kalakshetra: that only names the generated
        // R class and Kotlin package, and renaming it would touch every source file
        // for no functional gain.
        applicationId = "com.kalakshetra.eventshub"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Set driveApiKey in local.properties. Empty means the gallery shows a
        // "not configured" message rather than failing at runtime.
        buildConfigField(
            "String",
            "DRIVE_API_KEY",
            "\"${localProperties.getProperty("driveApiKey", "")}\""
        )

        // Razorpay's key id is public by design and is safe in the app. The key SECRET
        // must never appear here: it lives only in Apps Script Script Properties.
        buildConfigField(
            "String",
            "RAZORPAY_KEY_ID",
            "\"${localProperties.getProperty("razorpayKeyId", "")}\""
        )

        // The /exec URL of the Apps Script web app that creates and verifies orders.
        buildConfigField(
            "String",
            "PAYMENTS_ENDPOINT",
            "\"${localProperties.getProperty("paymentsEndpoint", "")}\""
        )
    }

    // Signing details live in local.properties, which is gitignored, so the keystore
    // password never enters the repository. A missing keystore is not an error: debug
    // builds still work, and the release build simply comes out unsigned rather than
    // failing for anyone who has cloned this without the key.
    val keystoreFile = localProperties.getProperty("releaseKeystoreFile")

    signingConfigs {
        if (keystoreFile != null && rootProject.file(keystoreFile).exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreFile)
                storePassword = localProperties.getProperty("releaseKeystorePassword")
                keyAlias = localProperties.getProperty("releaseKeyAlias")
                keyPassword = localProperties.getProperty("releaseKeyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")

            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.material3)
    implementation(libs.ui)
    testImplementation(libs.junit)
    // org.json ships with Android, and its unit-test stub throws on every
    // call ("not mocked"). This puts a real implementation on the test
    // classpath so JSON parsing can be tested off-device.
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    //added dependencies
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation(platform("com.google.firebase:firebase-bom:34.15.0"))
    // No firebase-analytics. Nothing in the app logs an event, but merely including it
    // collects a device id, model and coarse location from every install, which the
    // privacy policy says we do not do and which Play would have to be told about.
    // Auth and Firestore do not need it. Adding it back means changing the policy too.
    // maps-compose went the same way: the address is a plain text card, not a map.
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.razorpay:checkout:1.6.40")
    implementation("androidx.core:core-splashscreen:1.0.1")
    // 12.1.0 (2023) had YouTube answering every embed with error 152, including videos
    // that are demonstrably embeddable. The player talks to YouTube's IFrame API over a
    // WebView, so it breaks whenever YouTube tightens what it accepts from an embed.
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:13.0.0")
    // Local reminders. WorkManager rather than exact alarms: these are "some
    // time that morning" reminders, and exact alarms need a permission Play
    // scrutinises. It also survives a reboot, which AlarmManager does not.
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}