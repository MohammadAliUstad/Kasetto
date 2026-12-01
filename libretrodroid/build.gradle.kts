plugins { alias(libs.plugins.android.library) }

// Kasetto's own copy of LibretroDroid 0.14.0 (https://github.com/Swordfish90/LibretroDroid,
// GPL-3.0, see LICENSE), the libretro frontend that runs the emulator cores. Kept in the project
// so the engine can be changed: run-ahead is the first addition. Oboe and the few libretro-common
// files it builds are included under src/main/cpp.
android {
    namespace = "com.swordfish.libretrodroid"
    compileSdk = libs.versions.compileSdk.get().toInt()
    ndkVersion = "28.2.13676358"

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        consumerProguardFiles("consumer-rules.pro")
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_static") } }
    }

    externalNativeBuild {
        cmake {
            version = "3.22.1"
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies { implementation(libs.androidx.lifecycle.runtime.ktx) }
