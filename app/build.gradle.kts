import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "io.github.mistyrinka.miria"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.mistyrinka.miria"
        minSdk = 31
        targetSdk = 35
        versionCode = 4
        versionName = "0.1.3"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

/**
 * Downloads the official Xiaomi MiSans package into a cached, checksum-verified build directory
 * and extracts the unmodified static TTF weights into gitignored app/src/main/res/font/.
 * Per the MiSans License Agreement, font binaries are never modified and never committed to git.
 */
val downloadMiSansFonts by tasks.registering {
    val zipUrl = "https://hyperos.mi.com/font-download/MiSans.zip"
    val expectedSha256 = "b6aa1fc827035922612df8edf36e5609bca1c5441e25cd57572204569b7b81d9"
    val cacheZip = rootProject.layout.buildDirectory.file("font-cache/MiSans.zip")
    val outDir = layout.projectDirectory.dir("src/main/res/font")

    val weightMap = mapOf(
        "MiSans/ttf/MiSans-Light.ttf" to "misans_light.ttf",
        "MiSans/ttf/MiSans-Regular.ttf" to "misans_regular.ttf",
        "MiSans/ttf/MiSans-Medium.ttf" to "misans_medium.ttf",
        "MiSans/ttf/MiSans-Semibold.ttf" to "misans_semibold.ttf",
        "MiSans/ttf/MiSans-Bold.ttf" to "misans_bold.ttf",
        "MiSans/ttf/MiSans-Heavy.ttf" to "misans_heavy.ttf"
    )

    outputs.files(weightMap.values.map { outDir.file(it) })

    doLast {
        val fontDir = outDir.asFile
        fontDir.mkdirs()
        if (weightMap.values.all { fontDir.resolve(it).exists() && fontDir.resolve(it).length() > 1_000_000L }) {
            logger.lifecycle("MiSans static TTFs already present in ${fontDir.path}")
            return@doLast
        }

        val zipFile = cacheZip.get().asFile
        zipFile.parentFile.mkdirs()

        fun sha256(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(65536)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    md.update(buf, 0, read)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        if (!zipFile.exists() || sha256(zipFile) != expectedSha256) {
            logger.lifecycle("Downloading official Xiaomi MiSans package from $zipUrl ...")
            val tmp = File(zipFile.parentFile, "MiSans.zip.part")
            URI(zipUrl).toURL().openStream().use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            val actual = sha256(tmp)
            if (actual != expectedSha256) {
                tmp.delete()
                throw GradleException("MiSans.zip SHA-256 mismatch: expected $expectedSha256, got $actual")
            }
            tmp.renameTo(zipFile)
        }

        ZipFile(zipFile).use { zf ->
            weightMap.forEach { (entryName, targetName) ->
                val entry = zf.getEntry(entryName)
                    ?: throw GradleException("Missing expected entry $entryName in MiSans.zip")
                val dest = fontDir.resolve(targetName)
                zf.getInputStream(entry).use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
        logger.lifecycle("Extracted unmodified MiSans static TTF weights to ${fontDir.path}")
    }
}

tasks.named("preBuild") {
    dependsOn(downloadMiSansFonts)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
