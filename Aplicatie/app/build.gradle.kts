plugins {
    alias(libs.plugins.android.application)
    // citește app/google-services.json și conectează aplicația la proiectul Firebase
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.myapplication"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.myapplication"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Room salvează schema bazei de date în app/schemas (utilă pentru migrări viitoare)
        javaCompileOptions {
            annotationProcessorOptions {
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    // MVVM: ViewModel și LiveData
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    // Room: baza de date locală (întrebări și istoric); în Java procesorul rulează cu annotationProcessor
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    // Gson: citirea fișierului assets/questions.json
    implementation(libs.gson)
    // Setările (PreferenceFragmentCompat), swipe-to-refresh în clasament, notificarea zilnică (WorkManager)
    implementation(libs.preference)
    implementation(libs.swiperefreshlayout)
    implementation(libs.work.runtime)

    // Firebase: BoM-ul fixează versiuni compatibile între ele pentru Auth și Firestore
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    // Conectarea cu Google, prin Credential Manager
    implementation(libs.credentials)
    implementation(libs.credentials.play.services)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}