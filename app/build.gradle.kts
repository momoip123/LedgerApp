plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.ledger.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ledger.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 121
        versionName = "1.45.47"
    }

    lint {
        // 离线构建环境没有 lint-gradle 依赖，发布产物由单元测试和人工检查把关。
        checkReleaseBuilds = false
    }

    // CI 可选签名：通过环境变量注入仓库外的 .jks（见 .github/workflows/build.yml）
    // 未配置时保持原来的 debug 签名，本地与云端行为一致。
    signingConfigs {
        val ciStorePath = System.getenv("CI_KEYSTORE_PATH")
        if (!ciStorePath.isNullOrBlank() && File(ciStorePath).exists()) {
            create("ci") {
                storeFile = File(ciStorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // 优先使用 CI 注入的正式签名；没有配置就退回 debug 签名，保证旧版本可以直接覆盖安装。
            signingConfig = signingConfigs.findByName("ci") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += "-Xskip-metadata-version-check"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.systemProperty("roborazzi.test.record", "true")
                test.systemProperty("robolectric.graphicsMode", "NATIVE")
                test.maxHeapSize = "2g"
            }
        }
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // Haze 2.1.0 需要 AGP 9.1 / compileSdk 37，当前工程为 AGP 8.5 / SDK 34。
    // 采用同作者、同 progressive API 的 Haze 1.3.1（Compose 1.7 世代），行为一致。
    implementation("dev.chrisbanes.haze:haze:1.3.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // AdMob 横幅广告 + 欧盟/英国同意管理（UMP）
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.gms:play-services-ads-identifier:18.1.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")

    // Google 登录：Credential Manager 是官方推荐方案（旧的 GoogleSignInClient 已废弃）
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // 加载 Google 头像
    implementation("io.coil-kt:coil-compose:2.6.0")
    // Drive appDataFolder 授权（AuthorizationClient，Google 官方当前推荐）
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.9.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.9.0")
}
