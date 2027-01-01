import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.mistyrinka.miria.core.designsystem"
    compileSdk = 35

    defaultConfig {
        minSdk = 29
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

val downloadMiSansFonts by tasks.registering {
    group = "fonts"
    description = "Downloads official unmodified Xiaomi MiSans TTF weights into gitignored res/font."

    val zipUrl = "https://hyperos.mi.com/font-download/MiSans.zip"
    val expectedSha256 = "e67346d9103f1407c7bf46909aa793d18d71066840dd23fb7c08f418625971d2"
    val cacheDir = rootProject.layout.buildDirectory.dir("misans-cache").get().asFile
    val zipFile = File(cacheDir, "MiSans.zip")
    val fontDir = layout.projectDirectory.dir("src/main/res/font").asFile

    val weightMap = mapOf(
        "MiSans/ttf/MiSans-Light.ttf" to "misans_light.ttf",
        "MiSans/ttf/MiSans-Regular.ttf" to "misans_regular.ttf",
        "MiSans/ttf/MiSans-Medium.ttf" to "misans_medium.ttf",
        "MiSans/ttf/MiSans-Semibold.ttf" to "misans_semibold.ttf",
        "MiSans/ttf/MiSans-Bold.ttf" to "misans_bold.ttf",
        "MiSans/ttf/MiSans-Heavy.ttf" to "misans_heavy.ttf"
    )

    outputs.files(weightMap.values.map { File(fontDir, it) })

    doLast {
        fontDir.mkdirs()
        cacheDir.mkdirs()

        val allPresent = weightMap.values.all { File(fontDir, it).let { f -> f.exists() && f.length() > 100_000L } }
        if (allPresent) {
            logger.lifecycle("MiSans static TTFs already present in ${fontDir.path}")
            return@doLast
        }

        fun sha256(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(65536)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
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
                val dest = File(fontDir, targetName)
                zf.getInputStream(entry).use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }
}

tasks.named("preBuild") {
    dependsOn(downloadMiSansFonts)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:data"))
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.ui)
    api(libs.androidx.ui.graphics)
    api(libs.androidx.ui.tooling.preview)
    api(libs.androidx.material3)
    api(libs.androidx.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    debugImplementation(libs.androidx.ui.tooling)
}
