plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.study.dashboard"
    compileSdk = 35
    defaultConfig { applicationId = "com.study.dashboard"; minSdk = 31; targetSdk = 35; versionCode = 31; versionName = "5.1" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
