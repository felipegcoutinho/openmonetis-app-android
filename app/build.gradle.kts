import java.io.File
import java.util.Properties
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

abstract class SyncChangelogAssetTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val changelogFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun sync() {
        val source = changelogFile.get().asFile
        val targetDir = outputDir.get().asFile
        targetDir.mkdirs()
        source.copyTo(File(targetDir, "CHANGELOG.md"), overwrite = true)
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val versionPropertiesFile = rootProject.file("version.properties")
val versionProperties = Properties().apply {
    if (!versionPropertiesFile.exists()) {
        throw GradleException("Arquivo version.properties não encontrado na raiz do repositório.")
    }
    versionPropertiesFile.inputStream().use { load(it) }
}
val appVersionName = versionProperties.getProperty("VERSION_NAME")?.trim().orEmpty()
val semverRegex = Regex("""^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$""")
val semverMatch = semverRegex.matchEntire(appVersionName)
    ?: throw GradleException(
        "VERSION_NAME inválido em version.properties: '$appVersionName' (esperado X.Y.Z).",
    )
val appVersionMajor = semverMatch.groupValues[1].toInt()
val appVersionMinor = semverMatch.groupValues[2].toInt()
val appVersionPatch = semverMatch.groupValues[3].toInt()
require(appVersionMajor <= 2000 && appVersionMinor <= 999 && appVersionPatch <= 999) {
    "VERSION_NAME '$appVersionName' fora dos limites suportados para versionCode determinístico."
}
val appVersionCode = appVersionMajor * 1_000_000 +
    appVersionMinor * 1_000 +
    appVersionPatch

androidComponents {
    onVariants { variant ->
        val taskName = "sync${variant.name.replaceFirstChar { it.uppercase() }}ChangelogAsset"
        val taskProvider = tasks.register<SyncChangelogAssetTask>(taskName) {
            changelogFile.set(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(
            taskProvider,
            SyncChangelogAssetTask::outputDir,
        )
    }
}

android {
    namespace = "com.openmonetis.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.openmonetis.android"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val localProperties = Properties().apply {
        val localFile = rootProject.file("local.properties")
        if (localFile.exists()) {
            localFile.inputStream().use { load(it) }
        }
    }
    fun signingValue(key: String): String? =
        System.getenv(key)?.takeIf { it.isNotBlank() }
            ?: localProperties.getProperty(key)?.takeIf { it.isNotBlank() }

    val requireReleaseSigning = System.getenv("OPENMONETIS_REQUIRE_RELEASE_SIGNING")
        ?.equals("true", ignoreCase = true) == true ||
        providers.gradleProperty("requireReleaseSigning").orNull?.equals("true", ignoreCase = true) == true

    val releaseStorePath = signingValue("OPENMONETIS_KEYSTORE_PATH")
    val releaseStorePassword = signingValue("OPENMONETIS_KEYSTORE_PASSWORD")
    val releaseKeyAlias = signingValue("OPENMONETIS_KEY_ALIAS")
    val releaseKeyPassword = signingValue("OPENMONETIS_KEY_PASSWORD")
    val hasReleaseSigning = releaseStorePath != null &&
        File(releaseStorePath).exists() &&
        releaseStorePassword != null &&
        releaseKeyAlias != null &&
        releaseKeyPassword != null

    if (requireReleaseSigning && !hasReleaseSigning) {
        throw GradleException(
            "Assinatura de release obrigatória (OPENMONETIS_REQUIRE_RELEASE_SIGNING=true), mas credenciais ou arquivo de keystore estão ausentes.",
        )
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = File(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:home"))
    implementation(project(":feature:companion"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.network.ktor3)
    implementation(libs.ktor.client.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
