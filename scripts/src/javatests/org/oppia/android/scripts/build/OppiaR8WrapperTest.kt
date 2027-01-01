package org.oppia.android.scripts.build

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.oppia.android.testing.assertThrows
import java.io.File
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream

/** Tests for [OppiaR8Wrapper]. */
// FunctionName: test names are conventionally named with underscores.
@Suppress("FunctionName")
class OppiaR8WrapperTest {
  @field:[Rule JvmField] val tempFolder = TemporaryFolder()

  @Test
  fun testRun_emptyArgs_passesReleaseAndClassfileFlags() {
    val capturedArgs = runWrapperWithCapturedArgs()

    assertThat(capturedArgs).containsExactly("--release", "--classfile").inOrder()
  }

  @Test
  fun testRun_forceProcessingFlag_isOmittedFromR8Args() {
    val capturedArgs = runWrapperWithCapturedArgs("-forceprocessing")

    assertThat(capturedArgs).containsExactly("--release", "--classfile").inOrder()
  }

  @Test
  fun testRun_injarsFlag_passesInputJarPositionally() {
    val capturedArgs = runWrapperWithCapturedArgs("-injars", "input.jar")

    assertThat(capturedArgs).containsExactly("--release", "--classfile", "input.jar").inOrder()
  }

  @Test
  fun testRun_outjarsFlag_translatesToOutput() {
    val capturedArgs = runWrapperWithCapturedArgs("-outjars", "output.jar")

    assertThat(capturedArgs)
      .containsExactly("--release", "--classfile", "--output", "output.jar")
      .inOrder()
  }

  @Test
  fun testRun_libraryjarsFlag_translatesToLib() {
    val capturedArgs = runWrapperWithCapturedArgs("-libraryjars", "android.jar")

    assertThat(capturedArgs)
      .containsExactly("--release", "--classfile", "--lib", "android.jar")
      .inOrder()
  }

  @Test
  fun testRun_atConfigFile_translatesToPgConf() {
    val capturedArgs = runWrapperWithCapturedArgs("@proguard-rules.pro")

    assertThat(capturedArgs)
      .containsExactly("--release", "--classfile", "--pg-conf", "proguard-rules.pro")
      .inOrder()
  }

  @Test
  fun testRun_printMappingAndConfigFlags_translateToR8OutputFlags() {
    val capturedArgs = runWrapperWithCapturedArgs(
      "-printmapping",
      "mapping.txt",
      "-printconfiguration",
      "config.txt"
    )

    assertThat(capturedArgs)
      .containsExactly(
        "--release",
        "--classfile",
        "--pg-map-output",
        "mapping.txt",
        "--pg-conf-output",
        "config.txt"
      )
      .inOrder()
  }

  @Test
  fun testRun_unrecognizedArg_isPassedThroughUnchanged() {
    val capturedArgs = runWrapperWithCapturedArgs("--pg-compat", "extra.jar")

    assertThat(capturedArgs)
      .containsExactly("--release", "--classfile", "--pg-compat", "extra.jar")
      .inOrder()
  }

  @Test
  fun testRun_printSeedsAndPrintUsage_createEmptyPlaceholderFilesAndOmitFromR8Args() {
    val seedsFile = File(tempFolder.root, "nested/seeds/seeds.txt")
    val usageFile = File(tempFolder.root, "nested/usage/usage.txt")

    val capturedArgs = runWrapperWithCapturedArgs(
      "-printseeds",
      seedsFile.absolutePath,
      "-printusage",
      usageFile.absolutePath
    )

    assertThat(capturedArgs).containsExactly("--release", "--classfile").inOrder()
    assertThat(seedsFile.exists()).isTrue()
    assertThat(seedsFile.readText()).isEmpty()
    assertThat(usageFile.exists()).isTrue()
    assertThat(usageFile.readText()).isEmpty()
  }

  @Test
  fun testRun_missingArgValues_throwsIllegalArgumentException() {
    val flagsRequiringValue = listOf(
      "-injars",
      "-outjars",
      "-libraryjars",
      "-printmapping",
      "-printconfiguration",
      "-printseeds",
      "-printusage"
    )

    flagsRequiringValue.forEach { flag ->
      val exception = assertThrows<IllegalArgumentException> {
        runWrapperWithCapturedArgs(flag)
      }
      assertThat(exception).hasMessageThat().contains(flag)
    }
  }

  @Test
  fun testRun_emptyAtConfigArg_throwsIllegalArgumentException() {
    val exception = assertThrows<IllegalArgumentException> {
      runWrapperWithCapturedArgs("@")
    }

    assertThat(exception).hasMessageThat().contains("@")
  }

  @Test
  fun testMain_endToEndWithRealR8_shrinksJarAndWritesExpectedOutputs() {
    val inputJar = createSampleInputJar(tempFolder.newFile("input.jar"))
    val outputJar = File(tempFolder.root, "output.jar")
    val mappingFile = File(tempFolder.root, "mapping.txt")
    val configOutputFile = File(tempFolder.root, "resolved_config.txt")
    val seedsFile = File(tempFolder.root, "seeds.txt")
    val usageFile = File(tempFolder.root, "usage.txt")
    val rulesFile = tempFolder.newFile("rules.pro").apply {
      writeText(
        """
        -keep class **SampleInputClass { *; }
        -dontwarn java.**
        -dontwarn kotlin.**
        -dontwarn org.jetbrains.annotations.**
        """.trimIndent()
      )
    }

    main(
      "-forceprocessing",
      "-injars",
      inputJar.absolutePath,
      "-outjars",
      outputJar.absolutePath,
      "-libraryjars",
      checkNotNull(System.getProperty("java.home")) { "Expected java.home system property." },
      "@${rulesFile.absolutePath}",
      "-printmapping",
      mappingFile.absolutePath,
      "-printconfiguration",
      configOutputFile.absolutePath,
      "-printseeds",
      seedsFile.absolutePath,
      "-printusage",
      usageFile.absolutePath
    )

    assertThat(outputJar.exists()).isTrue()
    assertThat(mappingFile.exists()).isTrue()
    assertThat(configOutputFile.exists()).isTrue()
    assertThat(seedsFile.exists()).isTrue()
    assertThat(usageFile.exists()).isTrue()
    val expectedEntryName =
      "${SampleInputClass::class.java.name.replace('.', '/')}.class"
    JarFile(outputJar).use { jar ->
      val entryNames = jar.entries().asSequence().map { it.name }.toList()
      assertThat(entryNames).contains(expectedEntryName)
    }
  }

  @Test
  fun testRun_jarWithOnlyMetaInfProguardRules_doesNotExtractRules() {
    val inputJar = createJarWithEntries(
      tempFolder.newFile("only_proguard.jar"),
      mapOf(
        "META-INF/proguard/" to null,
        "META-INF/proguard/moshi.pro" to "-keep class com.example.A"
      )
    )
    val outputJar = File(tempFolder.root, "output.jar")

    val capturedArgs = runWrapperWithCapturedArgs(
      "-injars",
      inputJar.absolutePath,
      "-outjars",
      outputJar.absolutePath
    )

    assertThat(capturedArgs).containsExactly(
      "--release",
      "--classfile",
      inputJar.absolutePath,
      "--output",
      outputJar.absolutePath
    ).inOrder()
    assertThat(File("${outputJar.absolutePath}.extracted_proguard_rules").exists()).isFalse()
  }

  @Test
  fun testRun_jarWithOnlyUnmatchedR8VersionRules_doesNotExtractRules() {
    val inputJar = createJarWithEntries(
      tempFolder.newFile("unmatched_r8.jar"),
      mapOf(
        "META-INF/com.android.tools/r8-upto-1.0.0/legacy.pro" to "-dontwarn legacy.**",
        "META-INF/com.android.tools/r8-from-99.0.0/future.pro" to "-dontwarn future.**",
        "META-INF/proguard/moshi.pro" to "-keep class com.example.A"
      )
    )
    val outputJar = File(tempFolder.root, "output.jar")

    val capturedArgs = runWrapperWithCapturedArgs(
      "-injars",
      inputJar.absolutePath,
      "-outjars",
      outputJar.absolutePath
    )

    assertThat(capturedArgs).containsExactly(
      "--release",
      "--classfile",
      inputJar.absolutePath,
      "--output",
      outputJar.absolutePath
    ).inOrder()
    assertThat(File("${outputJar.absolutePath}.extracted_proguard_rules").exists()).isFalse()
  }

  @Test
  fun testRun_jarWithMatchedR8AndProguardRules_extractsOnlyUnsupersededRulesInOrder() {
    val inputJar = createJarWithEntries(
      tempFolder.newFile("merged_deploy.jar"),
      mapOf(
        "META-INF/com.android.tools/r8/" to null,
        "META-INF/com.android.tools/r8/coroutines.pro" to "# r8 coroutines",
        "META-INF/com.android.tools/r8-from-1.6.0/kotlin-reflect.pro" to "# r8 reflect",
        "META-INF/com.android.tools/r8-upto-1.6.0/kotlin-reflect.pro" to "# old r8 reflect",
        "META-INF/com.android.tools/r8-from-1.0.0-upto-99.0.0/bounded.pro" to "# bounded r8",
        "META-INF/com.android.tools/r8-from-99.0.0/future.pro" to "# future r8",
        "META-INF/com.android.tools/proguard/coroutines.pro" to "# pg coroutines",
        "META-INF/proguard/coroutines.pro" to "# superseded coroutines",
        "META-INF/proguard/kotlin-reflect.pro" to "# superseded reflect",
        "META-INF/proguard/bounded.pro" to "# superseded bounded",
        "META-INF/proguard/retrofit2.pro" to "-keep interface retrofit.Service",
        "META-INF/proguard/future.pro" to "-keep class future.Fallback",
        "META-INF/proguard/moshi.pro" to "-keep class moshi.Adapter"
      )
    )
    val outputJar = File(tempFolder.root, "output.jar")
    val extractionRoot = File("${outputJar.absolutePath}.extracted_proguard_rules")
    val expectedFutureFile = File(extractionRoot, "0/future.pro")
    val expectedMoshiFile = File(extractionRoot, "0/moshi.pro")
    val expectedRetrofitFile = File(extractionRoot, "0/retrofit2.pro")
    var capturedArgs: List<String>? = null
    var capturedContents: Map<File, String> = emptyMap()

    OppiaR8Wrapper { translatedArgs ->
      capturedArgs = translatedArgs.toList()
      capturedContents = mapOf(
        expectedFutureFile to expectedFutureFile.readText(),
        expectedMoshiFile to expectedMoshiFile.readText(),
        expectedRetrofitFile to expectedRetrofitFile.readText()
      )
    }.run(
      arrayOf(
        "-injars",
        inputJar.absolutePath,
        "-outjars",
        outputJar.absolutePath
      )
    )

    assertThat(capturedArgs).containsExactly(
      "--release",
      "--classfile",
      inputJar.absolutePath,
      "--output",
      outputJar.absolutePath,
      "--pg-conf",
      expectedFutureFile.path,
      "--pg-conf",
      expectedMoshiFile.path,
      "--pg-conf",
      expectedRetrofitFile.path
    ).inOrder()
    assertThat(capturedContents).containsExactly(
      expectedFutureFile,
      "-keep class future.Fallback",
      expectedMoshiFile,
      "-keep class moshi.Adapter",
      expectedRetrofitFile,
      "-keep interface retrofit.Service"
    )
    assertThat(extractionRoot.exists()).isFalse()
  }

  @Test
  fun testRun_multipleInjarsWithoutOutjars_extractsBothAndCleansUpOnRunnerFailure() {
    val firstJar = createJarWithEntries(
      tempFolder.newFile("first.jar"),
      mapOf(
        "META-INF/com.android.tools/r8/r8_a.pro" to "# r8 a",
        "META-INF/proguard/a.pro" to "-keep class a.Keep"
      )
    )
    val secondJar = createJarWithEntries(
      tempFolder.newFile("second.jar"),
      mapOf(
        "META-INF/com.android.tools/r8/r8_b.pro" to "# r8 b",
        "META-INF/proguard/nested/b.pro" to "-keep class b.Keep"
      )
    )
    val extractionRoot = File("${firstJar.absolutePath}.extracted_proguard_rules")
    val expectedFirstFile = File(extractionRoot, "0/a.pro")
    val expectedSecondFile = File(extractionRoot, "1/nested/b.pro")
    var capturedArgs: List<String>? = null

    val exception = assertThrows<IllegalStateException> {
      OppiaR8Wrapper { translatedArgs ->
        capturedArgs = translatedArgs.toList()
        error("Simulated R8 failure")
      }.run(
        arrayOf(
          "-injars",
          firstJar.absolutePath,
          "-injars",
          secondJar.absolutePath
        )
      )
    }

    assertThat(exception).hasMessageThat().contains("Simulated R8 failure")
    assertThat(capturedArgs).containsExactly(
      "--release",
      "--classfile",
      firstJar.absolutePath,
      secondJar.absolutePath,
      "--pg-conf",
      expectedFirstFile.path,
      "--pg-conf",
      expectedSecondFile.path
    ).inOrder()
    assertThat(extractionRoot.exists()).isFalse()
  }

  @Test
  fun testRun_jarWithPathTraversalProguardEntry_throwsIllegalArgumentExceptionAndCleansUp() {
    val inputJar = createJarWithEntries(
      tempFolder.newFile("traversal.jar"),
      mapOf(
        "META-INF/com.android.tools/r8/coroutines.pro" to "# r8",
        "META-INF/proguard/../../escape.pro" to "# bad"
      )
    )
    val outputJar = File(tempFolder.root, "output.jar")
    val extractionRoot = File("${outputJar.absolutePath}.extracted_proguard_rules")

    val exception = assertThrows<IllegalArgumentException> {
      runWrapperWithCapturedArgs(
        "-injars",
        inputJar.absolutePath,
        "-outjars",
        outputJar.absolutePath
      )
    }

    assertThat(exception).hasMessageThat().contains("Invalid Proguard rule entry path")
    assertThat(extractionRoot.exists()).isFalse()
  }

  @Test
  fun testMain_endToEndWithRealR8_appliesSuppressedMetaInfProguardRules() {
    val inputJar = createSampleInputJar(
      tempFolder.newFile("merged_input.jar"),
      classes = listOf(SampleInputClass::class.java, SecondaryKeptClass::class.java),
      extraEntries = mapOf(
        "META-INF/com.android.tools/r8/dummy.pro" to "-dontwarn kotlin.**",
        "META-INF/proguard/secondary.pro" to "-keep class **SecondaryKeptClass { *; }"
      )
    )
    val outputJar = File(tempFolder.root, "output.jar")
    val mappingFile = File(tempFolder.root, "mapping.txt")
    val configOutputFile = File(tempFolder.root, "resolved_config.txt")
    val rulesFile = tempFolder.newFile("rules.pro").apply {
      writeText(
        """
        -keep class **SampleInputClass { *; }
        -dontwarn java.**
        -dontwarn org.jetbrains.annotations.**
        """.trimIndent()
      )
    }

    main(
      "-forceprocessing",
      "-injars",
      inputJar.absolutePath,
      "-outjars",
      outputJar.absolutePath,
      "-libraryjars",
      checkNotNull(System.getProperty("java.home")) { "Expected java.home system property." },
      "@${rulesFile.absolutePath}",
      "-printmapping",
      mappingFile.absolutePath,
      "-printconfiguration",
      configOutputFile.absolutePath
    )

    val expectedPrimaryEntry =
      "${SampleInputClass::class.java.name.replace('.', '/')}.class"
    val expectedSecondaryEntry =
      "${SecondaryKeptClass::class.java.name.replace('.', '/')}.class"
    JarFile(outputJar).use { jar ->
      val entryNames = jar.entries().asSequence().map { it.name }.toList()
      assertThat(entryNames).containsAtLeast(expectedPrimaryEntry, expectedSecondaryEntry)
    }
    val resolvedConfig = configOutputFile.readText()
    assertThat(resolvedConfig).contains("-dontwarn kotlin.**")
    assertThat(resolvedConfig).contains("-keep class **SecondaryKeptClass { *; }")
    assertThat(File("${outputJar.absolutePath}.extracted_proguard_rules").exists()).isFalse()
  }

  private fun runWrapperWithCapturedArgs(vararg args: String): List<String> {
    var capturedArgs: List<String>? = null
    OppiaR8Wrapper { translatedArgs ->
      capturedArgs = translatedArgs.toList()
    }.run(args)
    return checkNotNull(capturedArgs) { "Expected r8Runner to be invoked." }
  }

  private fun createSampleInputJar(
    destination: File,
    classes: List<Class<*>> = listOf(SampleInputClass::class.java),
    extraEntries: Map<String, String> = emptyMap()
  ): File {
    JarOutputStream(destination.outputStream()).use { jarOut ->
      classes.forEach { clazz ->
        val entryName = "${clazz.name.replace('.', '/')}.class"
        val classBytes = checkNotNull(
          clazz.classLoader?.getResourceAsStream(entryName)
        ) { "Expected class bytes for $entryName on test classpath." }.use { it.readBytes() }
        jarOut.putNextEntry(JarEntry(entryName))
        jarOut.write(classBytes)
        jarOut.closeEntry()
      }
      extraEntries.forEach { (name, content) ->
        jarOut.putNextEntry(JarEntry(name))
        jarOut.write(content.toByteArray())
        jarOut.closeEntry()
      }
    }
    return destination
  }

  private fun createJarWithEntries(destination: File, entries: Map<String, String?>): File {
    JarOutputStream(destination.outputStream()).use { jarOut ->
      entries.forEach { (name, content) ->
        jarOut.putNextEntry(JarEntry(name))
        if (content != null) {
          jarOut.write(content.toByteArray())
        }
        jarOut.closeEntry()
      }
    }
    return destination
  }

  /** Minimal sample class packaged into a JAR for end-to-end R8 verification. */
  class SampleInputClass {
    /** Returns a constant greeting so R8 retains a concrete method body. */
    fun greet(): String = "hello"
  }

  /** Second sample class retained only via an embedded `META-INF/proguard/` rule. */
  class SecondaryKeptClass {
    /** Returns a constant label so R8 retains a concrete method body. */
    fun label(): String = "secondary"
  }
}
