import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Chave de assinatura própria: lida de ~/.botcraft-assinatura (fora do repositório). Sem ela o release cai na chave debug, só para testes.
val chaveRelease: Properties? = File(System.getProperty("user.home"), ".botcraft-assinatura/assinatura.properties").takeIf { it.exists() }
    ?.let { f -> Properties().also { p -> f.inputStream().use { p.load(it) } } }

android {
    namespace = "studio.botcraft"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    ndkVersion = "27.1.12297006"
    defaultConfig {
        applicationId = "studio.botcraft"
        minSdk = 30
        targetSdk = 36
        versionCode = (findProperty("codigoTeste") as String?)?.toInt() ?: 27
        versionName = (findProperty("versaoTeste") as String?) ?: "0.17.0" // -PversaoTeste=0.9.9 só para testar o aviso de atualização
        // ./gradlew -Pabi=arm64-v8a gera um APK só para celular (bem menor, com bibliotecas compactadas).
        ndk { abiFilters += ((findProperty("abi") as String?)?.split(",") ?: listOf("x86_64", "arm64-v8a")) }
        externalNativeBuild { cmake { arguments += "-DANDROID_STL=c++_shared" } }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    sourceSets["main"].jniLibs.srcDir("../engine/libnode/bin")
    // O motor vai para o APK sem o que o Node não usa (mapas, tipos, testes, docs, sharp). Ver prepararMotor abaixo.
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("motor-assets").get().asFile)
    if (chaveRelease != null) signingConfigs.create("release") {
        storeFile = file(chaveRelease.getProperty("storeFile")); storePassword = chaveRelease.getProperty("storePassword")
        keyAlias = chaveRelease.getProperty("keyAlias"); keyPassword = chaveRelease.getProperty("keyPassword")
    }
    buildTypes {
        release {
            isDebuggable = findProperty("depuravel") != null // só para testar o release (R8) no emulador: -Pdepuravel=1
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Chave própria se existir em ~/.botcraft-assinatura (fora do repositório); sem ela, cai na chave debug (só para testes locais).
            signingConfig = if (chaveRelease != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging { jniLibs { useLegacyPackaging = findProperty("abi") != null } }
    buildFeatures { compose = true; buildConfig = true }
}

val prepararMotor by tasks.registering(Sync::class) {
    from("../engine/assets") {
        exclude("**/*.map", "**/*.ts", "**/*.mts", "**/*.cts", "**/*.md", "**/*.markdown", "**/*.flow", "**/.github/**", "**/.npmignore", "**/.eslintrc*", "**/.travis.yml")
        exclude("**/test/**", "**/tests/**", "**/__tests__/**", "**/docs/**", "**/example/**", "**/examples/**", "**/benchmarks/**", "**/bench/**")
        exclude("**/node_modules/@types/**", "**/node_modules/undici-types/**", "**/node_modules/sharp/**", "**/node_modules/protobufjs/dist/**", "**/node_modules/youtubei.js/bundle/**", "**/*.proto")
    }
    into(layout.buildDirectory.dir("motor-assets"))
}
tasks.configureEach { if (name != "prepararMotor" && (name.contains("Assets") || name.contains("lint", true))) dependsOn(prepararMotor) }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.work:work-runtime-ktx:2.12.0") // verificação diária de versão nova
    implementation("com.google.zxing:core:3.5.3") // só o gerador de QR da tela Conectar
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
