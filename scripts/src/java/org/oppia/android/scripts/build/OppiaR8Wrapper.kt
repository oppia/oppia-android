package org.oppia.android.scripts.build

import com.android.tools.r8.R8
import com.android.tools.r8.Version
import java.io.File
import java.util.jar.JarEntry
import java.util.jar.JarFile

/**
 * The main entrypoint for invoking R8 in full mode from Bazel's `--proguard_top` hook.
 *
 * Bazel `6.5.0`'s native `android_binary` rule passes legacy Proguard CLI arguments and expects a
 * shrunk Java bytecode JAR before Bazel's separate desugar and D8 dexing step. This wrapper
 * translates those Proguard flags into R8 `--release --classfile` arguments and delegates to
 * [R8.main].
 *
 * Usage:
 *   bazel run //scripts:r8_compat_proguard -- <proguard_cli_args...>
 */
fun main(vararg args: String) {
  OppiaR8Wrapper().run(args)
}

/**
 * Translates legacy Proguard CLI arguments into R8 `--release --classfile` arguments and runs R8.
 *
 * Because Bazel's native `android_binary` merges all library JARs into a single deploy JAR before
 * invoking `--proguard_top`, any `META-INF/com.android.tools/r8*` rule in that merged JAR causes
 * R8 to ignore all `META-INF/proguard/` consumer rules in the same JAR. This wrapper extracts any
 * such suppressed `META-INF/proguard/` rules (excluding ones superseded by a matching R8 rule of
 * the same relative path) into a deterministic temporary directory, passes them to R8 via
 * `--pg-conf`, and cleans up the extracted directory afterward.
 *
 * @property r8Runner callback that executes R8 with the translated command-line arguments
 */
class OppiaR8Wrapper(private val r8Runner: (Array<String>) -> Unit = R8::main) {
  /** Translates the provided Proguard [args] and invokes [r8Runner]. */
  fun run(args: Array<out String>) {
    val translation = translateArgs(args)
    var extractionRoot: File? = null
    try {
      val extractedRuleFiles = extractSuppressedProguardRules(
        translation.inputJarPaths,
        translation.outputJarPath
      ) { rootDir -> extractionRoot = rootDir }
      val finalArgs = translation.r8Args + extractedRuleFiles.flatMap {
        listOf("--pg-conf", it.path)
      }
      r8Runner(finalArgs.toTypedArray())
    } finally {
      extractionRoot?.deleteRecursively()
    }
  }

  private fun translateArgs(args: Array<out String>): TranslatedArgs {
    val r8Args = mutableListOf("--release", "--classfile")
    val inputJarPaths = mutableListOf<String>()
    var outputJarPath: String? = null

    val iter = args.iterator()
    while (iter.hasNext()) {
      val arg = iter.next()
      if (arg.startsWith("@")) {
        val specPath = arg.removePrefix("@")
        require(specPath.isNotEmpty()) { "Expected a Proguard configuration path after '@'." }
        r8Args.add("--pg-conf")
        r8Args.add(specPath)
        continue
      }
      when (arg) {
        "-forceprocessing" -> continue
        "-injars" -> {
          val inputJarPath = requireNextArg(iter, arg)
          inputJarPaths.add(inputJarPath)
          r8Args.add(inputJarPath)
        }
        "-outjars" -> {
          outputJarPath = requireNextArg(iter, arg)
          r8Args.add("--output")
          r8Args.add(outputJarPath)
        }
        "-libraryjars" -> {
          r8Args.add("--lib")
          r8Args.add(requireNextArg(iter, arg))
        }
        "-printmapping" -> {
          r8Args.add("--pg-map-output")
          r8Args.add(requireNextArg(iter, arg))
        }
        "-printconfiguration" -> {
          r8Args.add("--pg-conf-output")
          r8Args.add(requireNextArg(iter, arg))
        }
        "-printseeds", "-printusage" -> {
          // Native android_binary declares these outputs, so create empty placeholders for R8.
          val outputFile = File(requireNextArg(iter, arg))
          outputFile.parentFile?.mkdirs()
          outputFile.createNewFile()
        }
        else -> r8Args.add(arg)
      }
    }
    return TranslatedArgs(r8Args, inputJarPaths, outputJarPath)
  }

  private fun extractSuppressedProguardRules(
    inputJarPaths: List<String>,
    outputJarPath: String?,
    onExtractionRootCreated: (File) -> Unit
  ): List<File> {
    val currentR8Version = SemanticVersion(
      Version.getMajorVersion(),
      Version.getMinorVersion(),
      Version.getPatchVersion()
    )
    var extractionRoot: File? = null
    val extractedFiles = mutableListOf<File>()

    inputJarPaths.forEachIndexed { jarIndex, jarPath ->
      val jarFile = File(jarPath)
      if (!jarFile.isFile) return@forEachIndexed

      JarFile(jarFile).use { jar ->
        val suppressedEntries = findSuppressedProguardEntries(jar, currentR8Version)
        if (suppressedEntries.isEmpty()) return@use

        val rootDir = extractionRoot ?: File(
          "${outputJarPath ?: jarPath}.extracted_proguard_rules"
        ).also { dir ->
          dir.deleteRecursively()
          extractionRoot = dir
          onExtractionRootCreated(dir)
        }
        val jarExtractionDir = File(rootDir, jarIndex.toString()).apply { mkdirs() }
        val canonicalJarDirPrefix = "${jarExtractionDir.canonicalPath}${File.separator}"

        suppressedEntries.forEach { (relativePath, entry) ->
          val destination = File(jarExtractionDir, relativePath)
          require(destination.canonicalPath.startsWith(canonicalJarDirPrefix)) {
            "Invalid Proguard rule entry path in $jarPath: ${entry.name}"
          }
          destination.parentFile.mkdirs()
          jar.getInputStream(entry).use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
          }
          extractedFiles.add(destination)
        }
      }
    }
    return extractedFiles
  }

  private fun findSuppressedProguardEntries(
    jar: JarFile,
    currentR8Version: SemanticVersion
  ): List<Pair<String, JarEntry>> {
    val matchedR8RelativePaths = mutableSetOf<String>()
    val proguardEntries = mutableListOf<Pair<String, JarEntry>>()

    val entries = jar.entries()
    while (entries.hasMoreElements()) {
      val entry = entries.nextElement()
      if (entry.isDirectory) continue
      val entryName = entry.name
      if (entryName.startsWith(PROGUARD_RULES_PREFIX)) {
        proguardEntries.add(entryName.removePrefix(PROGUARD_RULES_PREFIX) to entry)
        continue
      }
      val r8Match = R8_RULES_ENTRY_REGEX.matchEntire(entryName) ?: continue
      val fromVersion = r8Match.groupValues[1]
      val uptoVersion = r8Match.groupValues[2]
      val relativePath = r8Match.groupValues[3]
      if (matchesR8Version(currentR8Version, fromVersion, uptoVersion)) {
        matchedR8RelativePaths.add(relativePath)
      }
    }

    // R8 only ignores META-INF/proguard/* in a JAR when that JAR also has matching R8 rules.
    if (matchedR8RelativePaths.isEmpty()) return emptyList()
    return proguardEntries
      .filter { (relativePath, _) -> relativePath !in matchedR8RelativePaths }
      .sortedBy { (relativePath, _) -> relativePath }
  }

  private fun matchesR8Version(
    currentVersion: SemanticVersion,
    fromVersion: String,
    uptoVersion: String
  ): Boolean {
    if (fromVersion.isNotEmpty() && currentVersion < parseSemanticVersion(fromVersion)) {
      return false
    }
    if (uptoVersion.isNotEmpty() && currentVersion >= parseSemanticVersion(uptoVersion)) {
      return false
    }
    return true
  }

  private fun parseSemanticVersion(raw: String): SemanticVersion {
    val parts = raw.split('.')
    return SemanticVersion(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
  }

  private fun requireNextArg(iter: Iterator<String>, flag: String): String {
    require(iter.hasNext()) { "Expected an argument value after $flag." }
    return iter.next()
  }

  private data class TranslatedArgs(
    val r8Args: List<String>,
    val inputJarPaths: List<String>,
    val outputJarPath: String?
  )

  private data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int
  ) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int = compareValuesBy(
      this,
      other,
      SemanticVersion::major,
      SemanticVersion::minor,
      SemanticVersion::patch
    )
  }

  private companion object {
    private const val PROGUARD_RULES_PREFIX = "META-INF/proguard/"
    private val R8_RULES_ENTRY_REGEX = Regex(
      "^META-INF/com\\.android\\.tools/r8(?:-from-(\\d+\\.\\d+\\.\\d+))?" +
        "(?:-upto-(\\d+\\.\\d+\\.\\d+))?/(.+)$"
    )
  }
}
