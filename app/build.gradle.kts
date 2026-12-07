import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.gradle.api.tasks.testing.Test

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val stockfishAssets = layout.buildDirectory.dir("generated/stockfishLiteSingleAssets")
val downloadStockfishLiteSingle by tasks.registering {
    inputs.property("stockfishRelease", "nmrugg/stockfish.js@v19.0.1")
    outputs.dir(stockfishAssets)
    doLast {
        val targetDir = stockfishAssets.get().dir("engine").asFile.apply { mkdirs() }
        fun sha256(file: java.io.File): String =
            MessageDigest.getInstance("SHA-256").digest(file.readBytes())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }

        fun download(name: String, url: String, expectedBytes: Long? = null, expectedSha256: String? = null) {
            val target = targetDir.resolve(name)
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = true
            connection.connectTimeout = 30_000
            connection.readTimeout = 90_000
            connection.setRequestProperty("User-Agent", "Catur-Android-Build/1.0")
            try {
                check(connection.responseCode == 200) { "Download failed for $name: HTTP " + connection.responseCode }
                connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
            } finally {
                connection.disconnect()
            }
            if (expectedBytes != null) {
                check(target.length() == expectedBytes) { "$name size mismatch: expected $expectedBytes bytes, got " + target.length() }
            }
            if (expectedSha256 != null) {
                val actual = sha256(target)
                check(actual.equals(expectedSha256, ignoreCase = true)) { "$name SHA-256 mismatch: expected $expectedSha256, got $actual" }
            }
        }

        val release = "https://github.com/nmrugg/stockfish.js/releases/download/v19.0.1"
        download("stockfish-19-lite-single.js", "$release/stockfish-19-lite-single.js", 28_230L, "ccb130d7ff29408531c47d859a49f91d59d4f482d05a53eb1a3231a4f624c91a")
        download("stockfish-19-lite-single.wasm", "$release/stockfish-19-lite-single.wasm", 1_845_971L, "ee4f115bdb2d32cadf96cada104a05b5ec257d7ad6f57582190b49bc71f096de")
        download("Copying.txt", "https://raw.githubusercontent.com/nmrugg/stockfish.js/v19.0.1/Copying.txt")

        val wasm = targetDir.resolve("stockfish-19-lite-single.wasm").readBytes()
        check(wasm.size >= 8 && wasm[0] == 0.toByte() && wasm[1] == 0x61.toByte() && wasm[2] == 0x73.toByte() && wasm[3] == 0x6d.toByte()) {
            "Downloaded engine does not have the WebAssembly binary signature"
        }
        check(targetDir.resolve("Copying.txt").readText().contains("GNU GENERAL PUBLIC LICENSE")) {
            "Stockfish GPL-3.0 license text is missing or invalid"
        }
    }
}

android {
    namespace = "com.nata.catur"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.nata.catur"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    sourceSets.getByName("main").assets.srcDir(stockfishAssets)
    packaging { jniLibs { useLegacyPackaging = true } }
}

tasks.named("preBuild").configure {
    dependsOn(downloadStockfishLiteSingle)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.github.bhlangonijr:chesslib:1.3.7")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.compose.ui:ui-tooling")
}


tasks.withType<Test>().configureEach {
    testLogging {
        showStandardStreams = true
    }
}
