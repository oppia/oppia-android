package org.oppia.android.scripts.xml

import org.oppia.android.app.model.LanguageSupportDefinition
import org.oppia.android.app.model.OppiaLanguage
import org.oppia.android.app.model.SupportedLanguages
import org.oppia.android.scripts.common.RepositoryFile
import org.w3c.dom.Node
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parser and processor for all UI-facing string resources, for use in validation and analysis
 * scripts.
 *
 * @property repoRoot the root of the Oppia Android repository being processed
 */
class StringResourceParser(private val repoRoot: File) {
  private val translations by lazy { parseTranslations() }
  private val documentBuilderFactory by lazy { DocumentBuilderFactory.newInstance() }

  /** Returns the [StringFile] corresponding to the base (i.e. untranslated English) strings. */
  fun retrieveBaseStringFile(): StringFile = translations.getValue(OppiaLanguage.ENGLISH)

  /** Returns the [Set] of all string keys contained within the base strings file. */
  fun retrieveBaseStringNames(): Set<String> = retrieveBaseStringFile().strings.keys

  /**
   * Returns a map of all [StringFile]s (keyed by their [StringFile.language]) which represent
   * actual translations (i.e. all non-base files--see [retrieveBaseStringFile] for the base
   * strings).
   */
  fun retrieveAllNonEnglishTranslations(): Map<OppiaLanguage, StringFile> =
    translations.filter { (language, _) -> language != OppiaLanguage.ENGLISH }

  private fun parseTranslations(): Map<OppiaLanguage, StringFile> {
    val languagesByDirectoryName =
      loadSupportedLanguages().languageDefinitionsList.filter {
        it.appStringId.hasAndroidResourcesLanguageId()
      }.associate { it.computeValuesDirectoryName() to it.language }

    // A list of all XML files in the repo to be analyzed.
    val stringFiles = RepositoryFile.collectSearchFiles(
      repoPath = repoRoot.absolutePath,
      expectedExtension = ".xml"
    ).filter {
      it.toRelativeString(repoRoot).startsWith("app/") && it.nameWithoutExtension == "strings"
    }.associateBy {
      checkNotNull(languagesByDirectoryName[it.parentFile?.name]) {
        "Strings file '${it.toRelativeString(repoRoot)}' does not correspond to a known language:" +
          " ${it.parentFile?.name}"
      }
    }.toSortedMap() // Sorted for consistent output.
    val expectedLanguages = languagesByDirectoryName.values.toSet()
    check(expectedLanguages == stringFiles.keys) {
      "Missing translation strings for language(s):" +
        " ${(expectedLanguages - stringFiles.keys).joinToString() }"
    }
    return stringFiles.map { (language, file) ->
      language to StringFile(language, file, file.parseStrings())
    }.toMap()
  }

  private fun File.parseStrings(): Map<String, String> {
    val manifestDocument = documentBuilderFactory.parseXmlFile(this)
    val stringsElem = manifestDocument.getChildSequence().single { it.nodeName == "resources" }
    val stringElems = stringsElem.getChildSequence().filter { it.nodeName == "string" }
    return stringElems.associate {
      checkNotNull(it.attributes.getNamedItem("name")?.nodeValue) to checkNotNull(it.textContent)
    }
  }

  /**
   * A record of a specific set of translations corresponding to one language.
   *
   * @property language the language of this string file
   * @property file the direct [File] to the strings.xml containing the translations
   * @property strings a map with keys of string names and values of the actual strings retrieved
   *     from the strings.xml file
   */
  data class StringFile(
    val language: OppiaLanguage,
    val file: File,
    val strings: Map<String, String>
  )

  private companion object {
    private const val SUPPORTED_LANGUAGES_PATH =
      "/org/oppia/android/config/alllanguages/supported_languages.pb"

    private fun loadSupportedLanguages(): SupportedLanguages {
      val resource = checkNotNull(
        StringResourceParser::class.java.getResourceAsStream(SUPPORTED_LANGUAGES_PATH)
      ) { "Failed to find resource: $SUPPORTED_LANGUAGES_PATH." }
      return resource.use(SupportedLanguages::parseFrom)
    }

    private fun LanguageSupportDefinition.computeValuesDirectoryName(): String {
      val languageCode = appStringId.androidResourcesLanguageId.languageCode
      val regionCode = appStringId.androidResourcesLanguageId.regionCode
      return when {
        language == OppiaLanguage.ENGLISH -> "values" // English strings are the app's defaults.
        regionCode.isEmpty() -> "values-$languageCode"
        else -> "values-$languageCode-r$regionCode"
      }
    }

    private fun DocumentBuilderFactory.parseXmlFile(file: File) = newDocumentBuilder().parse(file)

    private fun Node.getChildSequence() = childNodes.asSequence()

    private fun NodeList.asSequence() = (0 until length).asSequence().map(this::item)
  }
}
