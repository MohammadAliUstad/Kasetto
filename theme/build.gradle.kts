plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

// Kasetto's look as its own module, as Quill's :theme: colour schemes, fonts, type, design
// tokens, motion, haptics and the theme-change reveal. The app module supplies the saved choice.
android {
    namespace = "com.yugentech.theme"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig { minSdk = libs.versions.minSdk.get().toInt() }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures { compose = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.compose.material3)
    implementation(libs.timber)
}
