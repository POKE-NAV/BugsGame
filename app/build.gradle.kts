plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.bugsgame"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.bugsgame"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }

    sourceSets {
        // JSON-схемы Room нужны MigrationTestHelper как assets в androidTest.
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }
}

// JSON-схема Room экспортируется в app/schemas и коммитится в Git.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Room 2.8.5 использует kotlinx-serialization 1.8.1, а lifecycle приносит 1.7.3.
// Выравниваем версию, иначе MigrationTestHelper падает с AbstractMethodError.
configurations.configureEach {
    resolutionStrategy {
        force(
            "org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1",
            "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.8.1",
            "org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1",
            "org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.8.1",
        )
    }
}

dependencies {
    // Навигация Compose: NavHost, NavController, composable(...)
    implementation(libs.androidx.navigation.compose)
    // collectAsStateWithLifecycle() — безопасный сбор StateFlow с учётом жизненного цикла
    implementation(libs.androidx.lifecycle.runtime.compose)
    // viewModel() — получение ViewModel внутри composable
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // viewModelScope — корутины, привязанные к жизненному циклу ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    // Room: локальная база данных
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Koin: внедрение зависимостей
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    // Retrofit + OkHttp: загрузка курса золота ЦБ
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    // Иконки для нижних вкладок (Icons.Filled.*)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}