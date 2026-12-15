plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.smsintelligence.feature.classification"
    compileSdk = Versions.compileSdk
    defaultConfig { minSdk = Versions.minSdk }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(Deps.composeBom))
    implementation(Deps.coreKtx)
    implementation(Deps.composeUi)
    implementation(Deps.composeMaterial3)
    implementation(Deps.composeMaterialIcons)
    implementation(Deps.composeFoundation)
    implementation(Deps.lifecycleViewmodel)
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:")
    implementation(Deps.lifecycleRuntimeCompose)
    implementation(Deps.hiltAndroid)
    ksp(Deps.hiltCompiler)
    implementation(Deps.hiltNavigationCompose)
    implementation(Deps.navigationCompose)
    testImplementation(Deps.junit)
}

