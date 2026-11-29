plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.linguafloat.feature.pdf"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    minSdk = 24
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
  }
}

dependencies {
  implementation(project(":core-common"))
  implementation(project(":core-ui"))
  implementation(project(":core-database"))
  implementation(project(":core-network"))
  implementation(project(":feature-speech"))
  implementation(project(":feature-translation"))
  implementation(project(":feature-pronunciation"))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.pdfbox.android)
  implementation(libs.mlkit.text.recognition)
  testImplementation(libs.junit)
}
