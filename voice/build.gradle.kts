plugins { alias(libs.plugins.android.application) }
android {
    namespace = "com.singo.diplay.voice"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "com.singo.diplay.voice"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0-alpha.1"
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    implementation("com.alphacephei:vosk-android:0.3.47")
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.17")
}
androidComponents.onVariants { it.sources.kotlin!!.addStaticSourceDirectory("standalone") }

