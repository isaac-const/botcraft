plugins { id("com.android.application") }

android {
    namespace = "studio.botcraft.spike"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    ndkVersion = "27.1.12297006"
    defaultConfig {
        applicationId = "studio.botcraft.spike"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"
        ndk { abiFilters += listOf("x86_64", "arm64-v8a") }
        externalNativeBuild { cmake { arguments += "-DANDROID_STL=c++_shared" } }
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    sourceSets["main"].jniLibs.srcDir("../libnode/bin")
    packaging { jniLibs { useLegacyPackaging = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
