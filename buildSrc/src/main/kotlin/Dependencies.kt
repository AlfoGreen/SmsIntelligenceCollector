object Versions {
    const val compileSdk = 35
    const val minSdk = 26
    const val targetSdk = 35
    const val versionCode = 1
    const val versionName = "1.0.0"

    const val kotlin = "2.1.0"
    const val agp = "8.7.3"
    const val hilt = "2.55"
    const val room = "2.6.1"
    const val composeBom = "2024.12.01"
    const val navigation = "2.8.5"
    const val lifecycle = "2.8.7"
    const val coroutines = "1.9.0"
    const val work = "2.10.0"
    const val retrofit = "2.11.0"
    const val okhttp = "4.12.0"
    const val datastore = "1.1.1"
    const val moshi = "1.15.1"
}

object Deps {
    // Kotlin
    const val kotlinStdlib = "org.jetbrains.kotlin:kotlin-stdlib:${Versions.kotlin}"

    // AndroidX
    const val coreKtx = "androidx.core:core-ktx:1.15.0"
    const val lifecycleRuntime = "androidx.lifecycle:lifecycle-runtime-ktx:${Versions.lifecycle}"
    const val lifecycleViewmodel = "androidx.lifecycle:lifecycle-viewmodel-compose:${Versions.lifecycle}"
    const val lifecycleViewmodelKtx = "androidx.lifecycle:lifecycle-viewmodel-ktx:${Versions.lifecycle}"
    const val lifecycleRuntimeCompose = "androidx.lifecycle:lifecycle-runtime-compose:${Versions.lifecycle}"
    const val activityCompose = "androidx.activity:activity-compose:1.9.3"

    // Compose BOM
    const val composeBom = "androidx.compose:compose-bom:${Versions.composeBom}"
    const val composeUi = "androidx.compose.ui:ui"
    const val composeUiGraphics = "androidx.compose.ui:ui-graphics"
    const val composeUiTooling = "androidx.compose.ui:ui-tooling"
    const val composeUiToolingPreview = "androidx.compose.ui:ui-tooling-preview"
    const val composeMaterial3 = "androidx.compose.material3:material3"
    const val composeMaterialIcons = "androidx.compose.material:material-icons-extended"
    const val composeFoundation = "androidx.compose.foundation:foundation"

    // Navigation
    const val navigationCompose = "androidx.navigation:navigation-compose:${Versions.navigation}"
    const val navigationRuntime = "androidx.navigation:navigation-runtime-ktx:${Versions.navigation}"

    // Room
    const val roomRuntime = "androidx.room:room-runtime:${Versions.room}"
    const val roomKtx = "androidx.room:room-ktx:${Versions.room}"
    const val roomCompiler = "androidx.room:room-compiler:${Versions.room}"

    // Hilt
    const val hiltAndroid = "com.google.dagger:hilt-android:${Versions.hilt}"
    const val hiltCompiler = "com.google.dagger:hilt-compiler:${Versions.hilt}"
    const val hiltNavigationCompose = "androidx.hilt:hilt-navigation-compose:1.2.0"

    // Coroutines
    const val coroutinesCore = "org.jetbrains.kotlinx:kotlinx-coroutines-core:${Versions.coroutines}"
    const val coroutinesAndroid = "org.jetbrains.kotlinx:kotlinx-coroutines-android:${Versions.coroutines}"

    // WorkManager
    const val workRuntime = "androidx.work:work-runtime-ktx:${Versions.work}"
    const val workHilt = "androidx.hilt:hilt-work:1.2.0"
    const val workHiltCompiler = "androidx.hilt:hilt-compiler:1.2.0"

    // DataStore
    const val datastorePreferences = "androidx.datastore:datastore-preferences:${Versions.datastore}"

    // Network
    const val retrofit = "com.squareup.retrofit2:retrofit:${Versions.retrofit}"
    const val retrofitMoshi = "com.squareup.retrofit2:converter-moshi:${Versions.retrofit}"
    const val okhttp = "com.squareup.okhttp3:okhttp:${Versions.okhttp}"
    const val okhttpLogging = "com.squareup.okhttp3:logging-interceptor:${Versions.okhttp}"
    const val moshi = "com.squareup.moshi:moshi:${Versions.moshi}"
    const val moshiKotlin = "com.squareup.moshi:moshi-kotlin-codegen:${Versions.moshi}"

    // Export
    const val apachePoi = "org.apache.poi:poi-ooxml:5.3.0"
    const val openCsv = "com.opencsv:opencsv:5.9"

    // Testing
    const val junit = "junit:junit:4.13.2"
    const val junitExt = "androidx.test.ext:junit:1.2.1"
    const val espresso = "androidx.test.espresso:espresso-core:3.6.1"
    const val composeUiTest = "androidx.compose.ui:ui-test-junit4"
    const val composeUiTestManifest = "androidx.compose.ui:ui-test-manifest"
    const val composeUiTestVersion = "1.7.6"
    const val mockk = "io.mockk:mockk:1.13.13"
    const val coroutinesTest = "org.jetbrains.kotlinx:kotlinx-coroutines-test:${Versions.coroutines}"
    const val roomTesting = "androidx.room:room-testing:${Versions.room}"
}

object Plugins {
    const val androidApp = "com.android.application"
    const val androidLib = "com.android.library"
    const val kotlinAndroid = "org.jetbrains.kotlin.android"
    const val kotlinCompose = "org.jetbrains.kotlin.plugin.compose"
    const val hilt = "com.google.dagger.hilt.android"
    const val ksp = "com.google.devtools.ksp"
}


