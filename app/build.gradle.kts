import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Dirección de los servicios. Se define en local.properties o con -P, sin tocar el código:
//   servidor=http://192.168.1.14              los tres en un mismo computador
//   urlUsuarios=https://...  urlProductos=...  urlVentas=...   cada uno en su dirección
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
fun propiedad(nombre: String): String? =
    (project.findProperty(nombre) as String?) ?: propiedadesLocales.getProperty(nombre)
val servidor = (propiedad("servidor") ?: "http://192.168.1.6").trimEnd('/')
fun direccion(nombre: String, puerto: Int) =
    "\"${(propiedad(nombre) ?: "$servidor:$puerto").trimEnd('/')}/\""

android {
    namespace = "com.example.inventario"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.inventario"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        buildConfigField("boolean", "DEMO", "false")
        // Dirección con que el servidor vuelve a la app después de pagar: cafecommit://pago
        manifestPlaceholders["esquemaPago"] = "cafecommit"
        buildConfigField("String", "URL_USUARIOS", direccion("urlUsuarios", 8081))
        buildConfigField("String", "URL_PRODUCTOS", direccion("urlProductos", 8082))
        buildConfigField("String", "URL_VENTAS", direccion("urlVentas", 8083))
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    testOptions {
        // Robolectric necesita los recursos de la app para mostrar las pantallas en las pruebas
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Sin esto, JaCoCo no cuenta el código que se ejecuta con Robolectric
            it.extensions.configure<JacocoTaskExtension> {
                isIncludeNoLocationClasses = true
                excludes = listOf("jdk.internal.*")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }

    signingConfigs {
        // Clave solo para pruebas: al ser siempre la misma, el APK nuevo se instala sobre el anterior
        getByName("debug") {
            storeFile = file("../keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            // Configuración de firma para release
            // Lee las propiedades desde local.properties o gradle.properties
            val keystorePropertiesFile = rootProject.file("local.properties")
            val keystoreProperties = Properties()
            if (keystorePropertiesFile.exists()) {
                keystorePropertiesFile.inputStream().use {
                    keystoreProperties.load(it)
                }
            }
            
            storeFile = file("../keystore/koffelin-release.jks")
            storePassword = keystoreProperties.getProperty("KEYSTORE_PASSWORD") ?: project.findProperty("KEYSTORE_PASSWORD") as String? ?: ""
            keyAlias = keystoreProperties.getProperty("KEY_ALIAS") ?: project.findProperty("KEY_ALIAS") as String? ?: "koffelin"
            keyPassword = keystoreProperties.getProperty("KEY_PASSWORD") ?: project.findProperty("KEY_PASSWORD") as String? ?: ""
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            isDebuggable = true
            enableUnitTestCoverage = true
        }
        // Versión para probar la app sin servidor: los datos son de ejemplo.
        // Se instala aparte, junto a la versión normal.
        create("demo") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            matchingFallbacks += "debug"
            buildConfigField("boolean", "DEMO", "true")
            // Otra dirección, para que al volver no se confunda con la app normal
            manifestPlaceholders["esquemaPago"] = "cafecommit-demo"
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

        implementation(libs.navigation.compose)

// Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Retrofit
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp.logging.interceptor)

    // Abrir Webpay en una pestaña del navegador
    implementation(libs.androidx.browser)

    // Fotos de los productos
    implementation(libs.coil.compose)

    // Avisos cuando un pedido está listo
    implementation(libs.work.runtime)
    testImplementation(libs.work.testing)

    // Tests / tooling
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockwebserver)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
