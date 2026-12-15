import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// 默认使用测试应用「棕榈树」。密钥仅从 local.properties 读取，其余参数可按需覆盖。
// 该文件不入库，取值方式见根目录 local.properties.example。
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun atfoConfig(key: String, defaultValue: String): String =
    localProperties.getProperty("atfo.$key")?.trim()?.takeIf { it.isNotEmpty() } ?: defaultValue

fun stringField(name: String, key: String, defaultValue: String) {
    val value = atfoConfig(key, defaultValue)
        .replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r")
    android.defaultConfig.buildConfigField("String", name, "\"$value\"")
}

fun boolField(name: String, key: String, defaultValue: Boolean) {
    val value = atfoConfig(key, defaultValue.toString()).equals("true", ignoreCase = true)
    android.defaultConfig.buildConfigField("boolean", name, value.toString())
}

android {
    namespace = "com.atfo.ad.demo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = atfoConfig("applicationId", "com.atf.adsdk.demo")
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        stringField("ATFO_APP_ID", "appId", "102443")
        stringField("ATFO_SECRET", "secret", "")
        stringField("ATFO_MEDIA_ID", "mediaId", "1788508686888")
        stringField("ATFO_APP_NAME", "appName", "ATFO Demo")
        stringField("ATFO_ENV", "env", "STAGING")
        stringField("ATFO_SPLASH_SLOT_ID", "splashSlotId", "3RAWXWEV")
        stringField("ATFO_FEED_SLOT_ID", "feedSlotId", "3LHK53JB")
        stringField("ATFO_FEED_SELF_RENDER_SLOT_ID", "feedSelfRenderSlotId", "24FYVR89")
        stringField("ATFO_INTERSTITIAL_SLOT_ID", "interstitialSlotId", "2E6YWRFE")
        stringField("ATFO_REWARD_SLOT_ID", "rewardSlotId", "2QPSZM8K")
        stringField("ATFO_NOTIFY_SLOT_ID", "notifySlotId", "2MU6F5HU")
        boolField("ATFO_DEBUG", "debug", false)
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.atfo.core)
    implementation(libs.okhttp)
    implementation(libs.glide)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    // 与 SDK 使用同一 MMKV 变体，避免 libmmkv.so 冲突。
    implementation(libs.mmkv.static)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    implementation(libs.atfo.adapt.gdt)
    implementation(libs.atfo.adapt.gromore)
}
