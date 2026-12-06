plugins {
    id("com.android.application")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}

android {
    namespace = "com.android.practice.foodbus"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.android.practice.foodbus"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "1"

        // 商家后端 food-bus-sever，端口 8081；模拟器调试改 10.0.2.2
        buildConfigField("String", "API_BASE_URL", "\"http://223.4.205.73:8081/\"")
    }

    buildTypes {
        debug { isMinifyEnabled = false }
        release {
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }
}

// 自定义 APK 输出文件名：商家版统一为 app-bus.apk（debug/release 分目录存放）
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set("app-bus.apk")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.google.material)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.moshi)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.moshi)
    implementation(libs.moshi.kotlin)

    implementation(libs.coil)
}
