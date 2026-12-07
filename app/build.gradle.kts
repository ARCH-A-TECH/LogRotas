import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// O plugin do Google Services só é aplicado quando o google-services.json existe.
// Sem ele, o app compila e roda apenas no Modo demonstração (offline).
val hasGoogleServices = file("google-services.json").exists()
if (hasGoogleServices) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.logrota.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.logrota.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 5
        versionName = "0.5.0-debug"
        vectorDrawables { useSupportLibrary = true }
        buildConfigField("String", "PUSH_RELAY_URL", "\"${localProps.getProperty("PUSH_RELAY_URL", "")}\"")
        buildConfigField("boolean", "FIREBASE_CONFIGURADO", hasGoogleServices.toString())
    }

    // Duas versões do mesmo código:
    //  - gratuito: sem o módulo de almoxarifado (nenhuma informação de estoque)
    //  - pro: com o módulo de almoxarifado (entrada e saída de produtos e lotação dos armazéns)
    flavorDimensions += "plano"
    productFlavors {
        create("gratuito") {
            dimension = "plano"
            buildConfigField("boolean", "MODULO_ALMOXARIFADO", "false")
            resValue("string", "app_name", "Log Rota")
        }
        create("pro") {
            dimension = "plano"
            applicationIdSuffix = ".pro"
            versionNameSuffix = "-pro"
            buildConfigField("boolean", "MODULO_ALMOXARIFADO", "true")
            resValue("string", "app_name", "Log Rota Pro")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            // Assinatura e R8 serão configurados na próxima fase.
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
                it.systemProperty("telas", (project.findProperty("telas") ?: "false").toString())
                it.maxHeapSize = "3g"
            }
        }
    }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.exifinterface)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.osmdroid)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Capturas das telas na JVM (sem emulador): ./gradlew :app:testDebugUnitTest -Ptelas=true
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
}
