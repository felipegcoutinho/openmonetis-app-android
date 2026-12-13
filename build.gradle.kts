import java.util.Properties

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}

val semanticVersionRegex = Regex("""^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$""")
val releaseHeadingRegex = Regex(
    """^## \[((?:0|[1-9]\d*)\.(?:0|[1-9]\d*)\.(?:0|[1-9]\d*))\] - \d{4}-\d{2}-\d{2}$""",
    RegexOption.MULTILINE,
)

fun computeAndroidVersionCode(versionName: String): Int {
    val match = semanticVersionRegex.matchEntire(versionName)
        ?: throw GradleException(
            "version.properties deve usar uma versão SemVer válida (X.Y.Z); encontrado '$versionName'.",
        )
    val major = match.groupValues[1].toInt()
    val minor = match.groupValues[2].toInt()
    val patch = match.groupValues[3].toInt()

    if (major > 2000) {
        throw GradleException("Major da versão ($major) excede o limite suportado para versionCode.")
    }
    if (minor > 999) {
        throw GradleException("Minor da versão ($minor) deve ser <= 999 para o cálculo determinístico de versionCode.")
    }
    if (patch > 999) {
        throw GradleException("Patch da versão ($patch) deve ser <= 999 para o cálculo determinístico de versionCode.")
    }

    return major * 1_000_000 + minor * 1_000 + patch
}

tasks.register("verifyReleaseMetadata") {
    group = "verification"
    description = "Valida consistência entre version.properties, versionCode, CHANGELOG.md, README.md e tag opcional."

    val versionFile = rootProject.file("version.properties")
    val changelogFile = rootProject.file("CHANGELOG.md")
    val readmeFile = rootProject.file("README.md")
    val expectedTag = providers.gradleProperty("releaseTag").orNull?.takeIf { it.isNotBlank() }

    doLast {
        if (!versionFile.exists()) {
            throw GradleException("Arquivo version.properties não encontrado na raiz do repositório.")
        }
        val props = Properties().apply {
            versionFile.inputStream().use { load(it) }
        }
        val versionName = props.getProperty("VERSION_NAME")?.trim().orEmpty()
        if (versionName.isEmpty()) {
            throw GradleException("VERSION_NAME ausente ou vazio em version.properties.")
        }
        val versionCode = computeAndroidVersionCode(versionName)

        if (!changelogFile.exists()) {
            throw GradleException("Arquivo CHANGELOG.md não encontrado na raiz do repositório.")
        }
        val changelog = changelogFile.readText(Charsets.UTF_8)
        if (!Regex("""^## \[Unreleased\]$""", RegexOption.MULTILINE).containsMatchIn(changelog)) {
            throw GradleException("CHANGELOG.md deve conter a seção '## [Unreleased]'.")
        }

        val escapedVersion = Regex.escape(versionName)
        val versionHeadingRegex = Regex("""^## \[$escapedVersion\] - \d{4}-\d{2}-\d{2}$""", RegexOption.MULTILINE)
        if (!versionHeadingRegex.containsMatchIn(changelog)) {
            throw GradleException("CHANGELOG.md não possui uma entrada datada para $versionName.")
        }

        val firstReleasedVersion = releaseHeadingRegex.find(changelog)?.groupValues?.get(1)
        if (firstReleasedVersion != versionName) {
            throw GradleException(
                "A versão mais recente do CHANGELOG.md deve ser $versionName (encontrado: ${firstReleasedVersion ?: "nenhuma"}).",
            )
        }

        val releaseBodyRegex = Regex(
            """^## \[$escapedVersion\] - \d{4}-\d{2}-\d{2}\r?\n+([\s\S]*?)(?=^## \[|^\[(?:Unreleased|\d)|\z)""",
            RegexOption.MULTILINE,
        )
        val releaseBody = releaseBodyRegex.find(changelog)?.groupValues?.get(1).orEmpty()
        val releaseSummary = releaseBody.split(Regex("""^### """, RegexOption.MULTILINE)).firstOrNull()?.trim().orEmpty()
        if (releaseSummary.isEmpty()) {
            throw GradleException("A versão $versionName no CHANGELOG.md precisa de um resumo antes das seções.")
        }
        val hasBulletEntry = Regex("""^- .+$""", RegexOption.MULTILINE).containsMatchIn(releaseBody)
        if (!hasBulletEntry) {
            throw GradleException("A versão $versionName no CHANGELOG.md precisa conter ao menos uma entrada de mudança.")
        }

        if (!readmeFile.exists()) {
            throw GradleException("Arquivo README.md não encontrado na raiz do repositório.")
        }
        val readme = readmeFile.readText(Charsets.UTF_8)
        if (!readme.contains("version-$versionName-")) {
            throw GradleException("O badge de versão do README.md não usa $versionName (esperado 'version-$versionName-').")
        }

        if (expectedTag != null) {
            val tagRegex = Regex("""^v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$""")
            if (!tagRegex.matches(expectedTag)) {
                throw GradleException("A tag $expectedTag não segue o formato vX.Y.Z.")
            }
            if (expectedTag != "v$versionName") {
                throw GradleException("A tag $expectedTag não corresponde à versão $versionName em version.properties.")
            }
        }

        logger.lifecycle("Metadados da versão $versionName (versionCode=$versionCode) estão consistentes.")
    }
}

tasks.register("verifyReleaseSecurity") {
    group = "verification"
    description = "Verifica invariantes de segurança, ausência de segredos, HTTPS obrigatório e zero Play Services."

    val projectRoot = rootProject.projectDir

    doLast {
        val violations = mutableListOf<String>()

        fun checkFileContains(relativePath: String, expected: String, reason: String) {
            val file = File(projectRoot, relativePath)
            if (!file.exists()) {
                violations += "$relativePath não encontrado ($reason)."
                return
            }
            if (!file.readText(Charsets.UTF_8).contains(expected)) {
                violations += "$relativePath: $reason."
            }
        }

        fun checkFileNotContains(relativePath: String, forbidden: String, reason: String) {
            val file = File(projectRoot, relativePath)
            if (file.exists() && file.readText(Charsets.UTF_8).contains(forbidden)) {
                violations += "$relativePath: $reason."
            }
        }

        // 1. AndroidManifest security invariants
        checkFileContains(
            "app/src/main/AndroidManifest.xml",
            """android:allowBackup="false"""",
            "deve manter android:allowBackup=\"false\" para não expor tokens/dados locais em backups",
        )
        checkFileContains(
            "app/src/main/AndroidManifest.xml",
            """android:fullBackupContent="false"""",
            "deve manter android:fullBackupContent=\"false\"",
        )
        checkFileContains(
            "app/src/main/AndroidManifest.xml",
            """android:networkSecurityConfig="@xml/network_security_config"""",
            "deve referenciar @xml/network_security_config",
        )
        checkFileContains(
            "app/src/main/AndroidManifest.xml",
            """android:dataExtractionRules="@xml/data_extraction_rules"""",
            "deve referenciar @xml/data_extraction_rules",
        )
        checkFileNotContains(
            "app/src/main/AndroidManifest.xml",
            """android:usesCleartextTraffic="true"""",
            "não pode habilitar usesCleartextTraffic em produção",
        )
        checkFileNotContains(
            "app/src/main/AndroidManifest.xml",
            """android:debuggable="true"""",
            "não pode fixar android:debuggable=\"true\" no manifest principal",
        )

        // 2. Network security & backup exclusion in release
        checkFileContains(
            "app/src/main/res/xml/network_security_config.xml",
            """cleartextTrafficPermitted="false"""",
            "produção deve recusar tráfego HTTP em texto claro",
        )
        checkFileNotContains(
            "app/src/main/res/xml/network_security_config.xml",
            """src="user"""",
            "produção não deve confiar em certificados de usuário",
        )
        checkFileContains(
            "app/src/main/res/xml/data_extraction_rules.xml",
            """<cloud-backup>""",
            "deve declarar exclusão explícita de cloud-backup",
        )
        checkFileContains(
            "app/src/main/res/xml/data_extraction_rules.xml",
            """<device-transfer>""",
            "deve declarar exclusão explícita de device-transfer",
        )

        // 3. Release hardening (R8 + log stripping)
        checkFileContains(
            "app/build.gradle.kts",
            "isMinifyEnabled = true",
            "build release deve manter R8/minificação ativa",
        )
        checkFileContains(
            "app/build.gradle.kts",
            "isShrinkResources = true",
            "build release deve manter shrinkResources ativo",
        )
        checkFileContains(
            "app/proguard-rules.pro",
            "-assumenosideeffects class android.util.Log",
            "ProGuard/R8 deve remover logs verbosos/debug em release",
        )

        // 4. Zero proprietary Google Play Services / Firebase (F-Droid / IzzyOnDroid)
        val versionsToml = File(projectRoot, "gradle/libs.versions.toml")
        if (versionsToml.exists()) {
            val tomlText = versionsToml.readText(Charsets.UTF_8)
            val forbiddenDeps = listOf(
                "com.google.firebase",
                "com.google.android.gms",
                "com.google.mlkit",
            )
            for (dep in forbiddenDeps) {
                if (tomlText.contains(dep)) {
                    violations += "gradle/libs.versions.toml contém dependência proprietária proibida: $dep."
                }
            }
        }

        // 5. KMP purity for :core:model and :core:network
        listOf("core/model/src/main", "core/network/src/main").forEach { dirPath ->
            val dir = File(projectRoot, dirPath)
            if (dir.exists()) {
                dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { ktFile ->
                    if (Regex("""^\s*import\s+android\.""", RegexOption.MULTILINE).containsMatchIn(ktFile.readText(Charsets.UTF_8))) {
                        violations += "${ktFile.relativeTo(projectRoot)} importa android.* em módulo Kotlin puro."
                    }
                }
            }
        }

        // 6. .gitignore protection for keystores, secrets, and private playbooks
        val requiredGitignoreEntries = listOf(
            "*.jks",
            "*.keystore",
            "*.p12",
            "*.pem",
            "local.properties",
            "keystore.properties",
            "signing.properties",
            ".env",
            "/commits.md",
            "/deploy.md",
        )
        val gitignoreFile = File(projectRoot, ".gitignore")
        if (!gitignoreFile.exists()) {
            violations += ".gitignore não encontrado."
        } else {
            val gitignoreLines = gitignoreFile.readLines(Charsets.UTF_8).map { it.trim() }.toSet()
            for (entry in requiredGitignoreEntries) {
                if (entry !in gitignoreLines) {
                    violations += ".gitignore deve conter '$entry'."
                }
            }
        }

        // 7. Scan production sources for accidental secret material
        val secretPatterns = listOf(
            "chave privada PEM" to Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----"""),
            "token GitHub" to Regex("""\b(?:ghp|gho|ghu|ghs|github_pat)_[A-Za-z0-9_]{20,}\b"""),
            "token Companion real" to Regex("""\bopm_[A-Za-z0-9_-]{16,}\b"""),
            "chave Google API" to Regex("""\bAIza[0-9A-Za-z_-]{35}\b"""),
        )
        val mainSourceDirs = listOf(
            File(projectRoot, "app/src/main"),
            File(projectRoot, "core"),
            File(projectRoot, "feature"),
        )
        mainSourceDirs.filter { it.exists() }.forEach { rootDir ->
            rootDir.walkTopDown()
                .onEnter { dir ->
                    dir.name != "build" && dir.name != "test" && dir.name != "androidTest"
                }
                .filter { it.isFile && it.extension in setOf("kt", "java", "xml", "json", "properties") }
                .forEach { file ->
                    val content = file.readText(Charsets.UTF_8)
                    for ((label, regex) in secretPatterns) {
                        if (regex.containsMatchIn(content)) {
                            violations += "${file.relativeTo(projectRoot)} contém possível segredo ($label)."
                        }
                    }
                }
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Falha nas verificações de segurança:\n" + violations.joinToString("\n") { " - $it" },
            )
        }

        logger.lifecycle("Verificações de segurança do OpenMonetis Android aprovadas.")
    }
}
