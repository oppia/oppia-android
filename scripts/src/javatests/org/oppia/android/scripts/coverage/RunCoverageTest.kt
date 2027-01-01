package org.oppia.android.scripts.coverage

import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.oppia.android.scripts.common.CommandExecutorImpl
import org.oppia.android.scripts.common.ScriptBackgroundCoroutineDispatcher
import org.oppia.android.scripts.coverage.reporter.BOLD
import org.oppia.android.scripts.coverage.reporter.MIN_THRESHOLD
import org.oppia.android.scripts.coverage.reporter.RED
import org.oppia.android.scripts.coverage.reporter.RESET
import org.oppia.android.scripts.coverage.reporter.ReportFormat
import org.oppia.android.scripts.proto.Coverage
import org.oppia.android.scripts.proto.CoverageReport
import org.oppia.android.scripts.proto.CoveredLine
import org.oppia.android.scripts.proto.TestFileExemptions
import org.oppia.android.scripts.proto.TestFileExemptions.TestFileExemption
import org.oppia.android.scripts.testing.TestBazelWorkspace
import org.oppia.android.testing.assertThrows
import java.io.File
import java.util.concurrent.TimeUnit

/** Tests for [RunCoverage]. */
class RunCoverageTest {
  @field:[Rule JvmField] val tempFolder = TemporaryFolder()

  private val scriptBgDispatcher by lazy { ScriptBackgroundCoroutineDispatcher() }
  private val longCommandExecutor by lazy { initializeCommandExecutorWithLongProcessWaitTime() }

  private lateinit var testBazelWorkspace: TestBazelWorkspace
  private lateinit var coverageDir: String
  private lateinit var markdownOutputPath: String
  private lateinit var htmlOutputPath: String

  private lateinit var testExemptions: String

  @Before
  fun setUp() {
    coverageDir = "/coverage_reports"
    markdownOutputPath = "${tempFolder.root}/coverage_reports/report.md"
    htmlOutputPath = "${tempFolder.root}/coverage_reports/report.html"
    testBazelWorkspace = TestBazelWorkspace(tempFolder)
  }

  @After
  fun tearDown() {
    scriptBgDispatcher.close()
  }

  @Test
  fun testRunCoverage_invalidFile_throwsException() {
    testBazelWorkspace.initEmptyWorkspace()
    val exception = assertThrows<IllegalStateException>() {
      main(tempFolder.root.absolutePath, "file.kt")
    }

    assertThat(exception).hasMessageThat().contains("File doesn't exist")
  }

  @Test
  fun testRunCoverage_missingTestFileNotExempted_generatesFailureReport() {
    val sampleFile = "file.kt"
    testBazelWorkspace.initEmptyWorkspace()
    tempFolder.newFile(sampleFile)
    val exception = assertThrows<IllegalStateException>() {
      main(
        tempFolder.root.absolutePath,
        sampleFile,
        "--format=Markdown"
      )
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val failureMessage =
      "No appropriate test file found for $sampleFile."

    val expectedMarkdown = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failure Cases\n\n")
      append("| File | Failure Reason | Status |\n")
      append("|------|----------------|--------|\n")
      append("| ${getFilenameAsDetailsSummary(sampleFile)} | $failureMessage | :x: |")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedMarkdown)
  }

  @Test
  fun testRunCoverage_invalidFormat_throwsException() {
    testBazelWorkspace.initEmptyWorkspace()
    val exception = assertThrows<IllegalArgumentException>() {
      main(tempFolder.root.absolutePath, "file.kt", "--format=PDF")
    }

    assertThat(exception).hasMessageThat().contains("Unsupported report format")
  }

  @Test
  fun testRunCoverage_ignoreCaseMarkdownArgument_generatesCoverageReport() {
    val filePath = "coverage/main/java/com/example/AddNums.kt"

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    main(
      "${tempFolder.root}",
      filePath,
      "--format=Markdown",
      "--processTimeout=10"
    )

    val outputFilePath = "${tempFolder.root}" +
      "$coverageDir/CoverageReport.md"

    assertThat(File(outputFilePath).exists()).isTrue()
  }

  @Test
  fun testRunCoverage_ignoreCaseHtmlArgument_generatesCoverageReport() {
    val filePath = "coverage/main/java/com/example/AddNums.kt"

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    main(
      "${tempFolder.root}",
      filePath,
      "--format=Html",
      "--processTimeout=10"
    )

    val outputFilePath = "${tempFolder.root}" +
      "$coverageDir/${filePath.removeSuffix(".kt")}/coverage.html"

    assertThat(File(outputFilePath).exists()).isTrue()
  }

  @Test
  fun testRunCoverage_reorderedArguments_generatesCoverageReport() {
    val filePath = "coverage/main/java/com/example/AddNums.kt"

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    main(
      "${tempFolder.root}",
      filePath,
      "--processTimeout=10",
      "--format=MARKDOWN"
    )

    val outputFilePath = "${tempFolder.root}" +
      "$coverageDir/CoverageReport.md"

    assertThat(File(outputFilePath).exists()).isTrue()
  }

  @Test
  fun testRunCoverage_testFileExempted_exemptedFromCoverageAnalysis() {
    val exemptedFile = "TestExempted.kt"
    val exemptedFilePathList = listOf(exemptedFile)
    val exemptionReason = "This file is exempted from having a test file; skipping coverage check."
    val exemptionsReferenceNote = ">Refer [test_file_exemptions.textproto]" +
      "(https://github.com/oppia/oppia-android/blob/develop/" +
      "scripts/assets/test_file_exemptions.textproto) for the comprehensive " +
      "list of file exemptions and their required coverage percentages."

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.testFileNotRequired = true
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    RunCoverage(
      "${tempFolder.root}",
      exemptedFilePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher,
      testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n\n")
      append("### Exempted coverage\n")
      append("<details><summary>Files exempted from coverage</summary><br>")
      append("\n\n")
      append("| File | Exemption Reason |\n")
      append("|------|------------------|\n")
      append("| ${getFilenameAsDetailsSummary(exemptedFile)} | $exemptionReason |")
      append("\n\n")
      append(exemptionsReferenceNote)
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_sourceFileIncompatibleWithCodeCoverage_exemptedFromCoverageAnalysis() {
    val exemptedFile = "SourceIncompatibleWithCoverage.kt"
    val exemptedFilePathList = listOf(exemptedFile)
    val exemptionReason = "This file is incompatible with code coverage tooling; " +
      "skipping coverage check."
    val exemptionsReferenceNote = ">Refer [test_file_exemptions.textproto]" +
      "(https://github.com/oppia/oppia-android/blob/develop/" +
      "scripts/assets/test_file_exemptions.textproto) for the comprehensive " +
      "list of file exemptions and their required coverage percentages."

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.sourceFileIsIncompatibleWithCodeCoverage = true
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    RunCoverage(
      "${tempFolder.root}",
      exemptedFilePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher,
      testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n\n")
      append("### Exempted coverage\n")
      append("<details><summary>Files exempted from coverage</summary><br>")
      append("\n\n")
      append("| File | Exemption Reason |\n")
      append("|------|------------------|\n")
      append("| ${getFilenameAsDetailsSummary(exemptedFile)} | $exemptionReason |")
      append("\n\n")
      append(exemptionsReferenceNote)
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withNonKotlinFileInput_analyzeOnlyKotlinFiles() {
    val kotlinFilePath = "coverage/main/java/com/example/AddNums.kt"
    val nonKotlinFilePath1 = "screen.xml"
    val nonKotlinFilePath2 = "coverage.txt"
    val nonKotlinFilePath3 = "report.md"

    tempFolder.newFile("screen.xml")
    tempFolder.newFile("coverage.txt")
    tempFolder.newFile("report.md")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    main(
      "${tempFolder.root}",
      kotlinFilePath,
      nonKotlinFilePath1,
      nonKotlinFilePath2,
      nonKotlinFilePath3
    )

    val expectedResult = getExpectedHtmlText(kotlinFilePath)

    val unescapedHtmlReport = readHtmlReport(kotlinFilePath)
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withTestFileInput_mapsToSourceFileAndGeneratesCoverageReport() {
    val testFilePath = "coverage/test/java/com/example/AddNumsTest.kt"
    val sourceFilePath = testFilePath.replace("/test/", "/main/").replace("Test.kt", ".kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    main(
      "${tempFolder.root}",
      testFilePath,
    )

    val expectedResult = getExpectedHtmlText(sourceFilePath)

    val unescapedHtmlReport = readHtmlReport(sourceFilePath)
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withTestFileInputWithoutSource_throwsException() {
    val testFilePath = "coverage/test/java/com/example/AddNumsTest.kt"

    testBazelWorkspace.initEmptyWorkspace()
    File(tempFolder.root, testFilePath).apply {
      parentFile?.mkdirs()
      writeText(getAddNumsTestContent())
    }

    val exception = assertThrows<IllegalStateException>() {
      main(
        tempFolder.root.absolutePath,
        testFilePath,
        "--format=Proto"
      )
    }

    assertThat(exception).hasMessageThat()
      .isEqualTo("No source file found for test path: $testFilePath")
  }

  @Test
  fun testRunCoverage_withIncorrectPackageStructure_generatesFailureReport() {
    val filePathList = listOf(
      "coverage/example/AddNums.kt",
    )

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/example",
      testSubpackage = "coverage/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val failureMessage = "Coverage retrieval failed for the test target: " +
      "//coverage/example:AddNumsTest"

    val expectedMarkdown = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failure Cases\n\n")
      append("| File | Failure Reason | Status |\n")
      append("|------|----------------|--------|\n")
      append("| //coverage/example:AddNumsTest | $failureMessage | :x: |")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedMarkdown)
  }

  @Test
  fun testRunCoverage_withNoDepsToSourceFile_generatesFailureReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/SubNums.kt",
    )

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val subTestFile = tempFolder.newFile("coverage/test/java/com/example/SubNumsTest.kt")
    subTestFile.writeText(
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      import com.example.AddNums
      
      class SubNumsTest {
      
          @Test
          fun testSubNumbers() {
              assertEquals(AddNums.sumNumbers(0, 1), 1)
              assertEquals(AddNums.sumNumbers(3, 4), 7)         
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
          }
      }
      """.trimIndent()
    )

    val testBuildFile = File(tempFolder.root, "coverage/test/java/com/example/BUILD.bazel")
    testBuildFile.appendText(
      """
      kt_jvm_test(
          name = "SubNumsTest",
          srcs = ["SubNumsTest.kt"],
          deps = [
            "//coverage/main/java/com/example:addnums",
            "@maven//:junit_junit",
          ],
          visibility = ["//visibility:public"],
          test_class = "com.example.SubNumsTest",
      )
      """.trimIndent()
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val failureMessage = "Source File: SubNums.kt not found in the coverage data"

    val expectedMarkdown = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failure Cases\n\n")
      append("| File | Failure Reason | Status |\n")
      append("|------|----------------|--------|\n")
      append("| //coverage/test/java/com/example:SubNumsTest | $failureMessage | :x: |")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedMarkdown)
  }

  @Test
  fun testRunCoverage_withMissingTestDeclarations_generatesFailureReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
    )

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val testBuildFile = File(tempFolder.root, "coverage/test/java/com/example/BUILD.bazel")
    testBuildFile.writeText("")

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val failureMessage = "Missing test declaration(s) for existing test file(s): " +
      "${listOf("coverage/test/java/com/example/AddNumsTest.kt")}."

    val expectedFailureReport = "| ${getFilenameAsDetailsSummary(filePathList.get(0))} " +
      "| $failureMessage |"

    assertThat(readFinalMdReport()).contains(expectedFailureReport)
  }

  @Test
  fun testRunCoverage_sampleTestsDefaultFormat_generatesCoverageReport() {
    val filePath = "coverage/main/java/com/example/AddNums.kt"

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    main(
      "${tempFolder.root}",
      filePath,
    )

    val expectedResult = getExpectedHtmlText(filePath)

    val unescapedHtmlReport = readHtmlReport(filePath)
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_sampleTestsMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf("coverage/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedMarkdownText(filePathList.get(0))

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withMultipleFilesMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/SubNums.kt"
    )

    val subSourceContent =
      """
      package com.example
      
      class SubNums {
        companion object {
          fun subNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a - b
            }
          }
        }
      }
      """.trimIndent()

    val subTestContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class SubNumsTest {
        @Test
        fun testSubNumbers() {
          assertEquals(SubNums.subNumbers(0, 0), "Both numbers are zero")
          assertEquals(SubNums.subNumbers(4, 3), 1)         
        }
      }
      """.trimIndent()

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "SubNums",
      testFilename = "SubNumsTest",
      sourceContent = subSourceContent,
      testContent = subTestContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 2\n")
      append("Overall Coverage: **75.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n")
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n"
      )
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(1))} | 75.00% | 3 / 4 (1 partial) | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withMultipleFiles_generatesOverallCoveragePercentage() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/SubNums.kt"
    )

    val subSourceContent =
      """
      package com.example
      
      class SubNums {
        companion object {
          fun subNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a - b
            }
          }
        }
      }
      """.trimIndent()

    val subTestContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class SubNumsTest {
        @Test
        fun testSubNumbers() {
          assertEquals(SubNums.subNumbers(0, 0), "Both numbers are zero")
          assertEquals(SubNums.subNumbers(4, 3), 1)         
        }
      }
      """.trimIndent()

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "SubNums",
      testFilename = "SubNumsTest",
      sourceContent = subSourceContent,
      testContent = subTestContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    assertThat(readFinalMdReport()).contains("Overall Coverage: **75.00%**")
  }

  @Test
  fun testRunCoverage_withCoverageStatusFail_throwsException() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/LowTestNums.kt"
    )

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowTestNums",
      testFilename = "LowTestNumsTest",
      sourceContent = getLowTestSourceContent(),
      testContent = getLowTestTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")
  }

  @Test
  fun testRunCoverage_withSuccessFiles_generatesFinalCoverageReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt"
    )

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedMarkdownText(filePathList.get(0))

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withFailureFiles_generatesFinalCoverageReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/LowTestNums.kt"
    )

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowTestNums",
      testFilename = "LowTestNumsTest",
      sourceContent = getLowTestSourceContent(),
      testContent = getLowTestTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failing coverage\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 0.00% | 0 / 4 | " +
          ":x: | $MIN_THRESHOLD% |\n"
      )
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_highCoverageExemptionFailFiles_generatesFinalCoverageReport() {
    val exemptedFile = "coverage/main/java/com/example/HighCoverageExempted.kt"
    val filePathList = listOf(exemptedFile)

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.overrideMinCoveragePercentRequired = 101
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    val sourceContent =
      """
      package com.example
      
      class HighCoverageExempted {
        companion object {
          fun sumNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a + b
            }
          }
        }
      }
      """.trimIndent()

    val testContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class HighCoverageExemptedTest {
        @Test
        fun testSumNumbers() {
          assertEquals(HighCoverageExempted.sumNumbers(0, 1), 1)
          assertEquals(HighCoverageExempted.sumNumbers(3, 4), 7)         
          assertEquals(HighCoverageExempted.sumNumbers(0, 0), "Both numbers are zero")
        }
      }
      """.trimIndent()

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "HighCoverageExempted",
      testFilename = "HighCoverageExemptedTest",
      sourceContent = sourceContent,
      testContent = testContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher,
        testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **75.00%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failing coverage\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":x: | 101% _*_ |"
      )
      append("\n\n>**_*_** represents tests with custom overridden pass/fail coverage thresholds")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_lowCoverageExemptionFailFiles_generatesFinalCoverageReport() {
    val exemptedFile = "coverage/main/java/com/example/LowCoverageExempted.kt"
    val filePathList = listOf(exemptedFile)

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.overrideMinCoveragePercentRequired = 0
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    val sourceContent =
      """
      package com.example
      
      class LowCoverageExempted {
        companion object {
          fun sumNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a + b
            }
          }
        }
      }
      """.trimIndent()

    val testContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class LowCoverageExemptedTest {
        @Test
        fun testSumNumbers() {
          assertEquals(1, 1)
        }
      }
      """.trimIndent()

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowCoverageExempted",
      testFilename = "LowCoverageExemptedTest",
      sourceContent = sourceContent,
      testContent = testContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher,
      testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n")
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 0.00% | 0 / 4 | " +
          ":white_check_mark: | 0% _*_ |"
      )
      append("\n\n>**_*_** represents tests with custom overridden pass/fail coverage thresholds\n")
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withSuccessAndFailureFiles_generatesFinalCoverageReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/LowTestNums.kt"
    )

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowTestNums",
      testFilename = "LowTestNumsTest",
      sourceContent = getLowTestSourceContent(),
      testContent = getLowTestTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 2\n")
      append("Overall Coverage: **37.50%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failing coverage\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(1))} | 0.00% | 0 / 4 | " +
          ":x: | $MIN_THRESHOLD% |\n\n"
      )
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withSuccessAndExemptedFiles_generatesFinalCoverageReport() {
    val exemptedFile = "TestExempted.kt"
    val exemptionReason = "This file is exempted from having a test file; skipping coverage check."
    val exemptionsReferenceNote = ">Refer [test_file_exemptions.textproto]" +
      "(https://github.com/oppia/oppia-android/blob/develop/" +
      "scripts/assets/test_file_exemptions.textproto) for the comprehensive " +
      "list of file exemptions and their required coverage percentages."

    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      exemptedFile
    )

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.testFileNotRequired = true
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher,
      testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 2\n")
      append("Overall Coverage: **75.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n")
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>\n\n")
      append("### Exempted coverage\n")
      append("<details><summary>Files exempted from coverage</summary><br>")
      append("\n\n")
      append("| File | Exemption Reason |\n")
      append("|------|------------------|\n")
      append("| ${getFilenameAsDetailsSummary(filePathList.get(1))} | $exemptionReason |")
      append("\n\n")
      append(exemptionsReferenceNote)
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withFailureAndExemptedFiles_generatesFinalCoverageReport() {
    val exemptedFile = "TestExempted.kt"
    val exemptionReason = "This file is exempted from having a test file; skipping coverage check."
    val exemptionsReferenceNote = ">Refer [test_file_exemptions.textproto]" +
      "(https://github.com/oppia/oppia-android/blob/develop/" +
      "scripts/assets/test_file_exemptions.textproto) for the comprehensive " +
      "list of file exemptions and their required coverage percentages."

    val filePathList = listOf(
      "coverage/main/java/com/example/LowTestNums.kt",
      exemptedFile
    )

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.testFileNotRequired = true
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowTestNums",
      testFilename = "LowTestNumsTest",
      sourceContent = getLowTestSourceContent(),
      testContent = getLowTestTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher,
        testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 2\n")
      append("Overall Coverage: **0.00%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failing coverage\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 0.00% | 0 / 4 | " +
          ":x: | $MIN_THRESHOLD% |\n\n"
      )
      append("\n")
      append("### Exempted coverage\n")
      append("<details><summary>Files exempted from coverage</summary><br>")
      append("\n\n")
      append("| File | Exemption Reason |\n")
      append("|------|------------------|\n")
      append("| ${getFilenameAsDetailsSummary(filePathList.get(1))} | $exemptionReason |")
      append("\n\n")
      append(exemptionsReferenceNote)
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withSuccessFailureAndExemptedFiles_generatesFinalCoverageReport() {
    val exemptedFile = "TestExempted.kt"
    val exemptionReason = "This file is exempted from having a test file; skipping coverage check."
    val exemptionsReferenceNote = ">Refer [test_file_exemptions.textproto]" +
      "(https://github.com/oppia/oppia-android/blob/develop/" +
      "scripts/assets/test_file_exemptions.textproto) for the comprehensive " +
      "list of file exemptions and their required coverage percentages."

    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/LowTestNums.kt",
      exemptedFile
    )

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.testFileNotRequired = true
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowTestNums",
      testFilename = "LowTestNumsTest",
      sourceContent = getLowTestSourceContent(),
      testContent = getLowTestTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher,
        testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 3\n")
      append("Overall Coverage: **37.50%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failing coverage\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(1))} | 0.00% | 0 / 4 | " +
          ":x: | $MIN_THRESHOLD% |\n\n"
      )
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>\n\n")
      append("### Exempted coverage\n")
      append("<details><summary>Files exempted from coverage</summary><br>")
      append("\n\n")
      append("| File | Exemption Reason |\n")
      append("|------|------------------|\n")
      append("| ${getFilenameAsDetailsSummary(filePathList.get(2))} | $exemptionReason |")
      append("\n\n")
      append(exemptionsReferenceNote)
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withSuccessFailureMissingTestAndExemptedFiles_generatesFinalReport() {
    val exemptedFile = "TestExempted.kt"
    val exemptionReason = "This file is exempted from having a test file; skipping coverage check."
    val exemptionsReferenceNote = ">Refer [test_file_exemptions.textproto]" +
      "(https://github.com/oppia/oppia-android/blob/develop/" +
      "scripts/assets/test_file_exemptions.textproto) for the comprehensive " +
      "list of file exemptions and their required coverage percentages."

    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/LowTestNums.kt",
      exemptedFile,
      "file.kt"
    )

    tempFolder.newFile("file.kt")

    val testFileExemption = TestFileExemptions.TestFileExemption.newBuilder().apply {
      this.exemptedFilePath = exemptedFile
      this.testFileNotRequired = true
    }.build()
    val testFileExemptions = TestFileExemptions.newBuilder().apply {
      addTestFileExemption(testFileExemption)
    }.build()

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "LowTestNums",
      testFilename = "LowTestNumsTest",
      sourceContent = getLowTestSourceContent(),
      testContent = getLowTestTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    val exception = assertThrows<IllegalStateException>() {
      RunCoverage(
        "${tempFolder.root}",
        filePathList,
        ReportFormat.MARKDOWN,
        longCommandExecutor,
        scriptBgDispatcher,
        testFileExemptionTextProtoPath = createTestFileExemptionsProtoFile(testFileExemptions)
      ).execute()
    }

    assertThat(exception).hasMessageThat()
      .contains("Coverage Analysis$BOLD$RED FAILED$RESET")

    val failureMessage =
      "No appropriate test file found for file.kt."

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 4\n")
      append("Overall Coverage: **37.50%**\n")
      append("Coverage Analysis: **FAIL** :x:\n")
      append("##\n\n")
      append("### Failure Cases\n\n")
      append("| File | Failure Reason | Status |\n")
      append("|------|----------------|--------|\n")
      append("| ${getFilenameAsDetailsSummary("file.kt")} | $failureMessage | :x: |\n\n")
      append("### Failing coverage\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(1))} | 0.00% | 0 / 4 | " +
          ":x: | $MIN_THRESHOLD% |\n\n"
      )
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>\n\n")
      append("### Exempted coverage\n")
      append("<details><summary>Files exempted from coverage</summary><br>")
      append("\n\n")
      append("| File | Exemption Reason |\n")
      append("|------|------------------|\n")
      append("| ${getFilenameAsDetailsSummary(filePathList.get(2))} | $exemptionReason |")
      append("\n\n")
      append(exemptionsReferenceNote)
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_scriptTestsMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf("scripts/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "scripts/java/com/example",
      testSubpackage = "scripts/javatests/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedMarkdownText(filePathList.get(0))

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_appTestsMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "app/main/java/com/example",
      testSubpackage = "app/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedMarkdownText(filePathList.get(0))

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_localTestsMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    val addTestContentLocal =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 1), 1)
              assertEquals(AddNums.sumNumbers(3, 4), 7)         
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
          }
      }
      """.trimIndent()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsLocalTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = addTestContentLocal,
      sourceSubpackage = "app/main/java/com/example",
      testSubpackage = "app/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedMarkdownText(filePathList.get(0))

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_sharedTestsMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "app/main/java/com/example",
      testSubpackage = "app/sharedTest/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedMarkdownText(filePathList.get(0))

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_sharedAndLocalTestsMarkdownFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()

    val addTestContentShared =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
              assertEquals(AddNums.sumNumbers(0, 1), 1)       
          }
      }
      """.trimIndent()

    val addTestContentLocal =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
              assertEquals(AddNums.sumNumbers(3, 4), 7)         
          }
      }
      """.trimIndent()

    testBazelWorkspace.addMultiLevelSourceAndTestFileWithContent(
      filename = "AddNums",
      sourceContent = getAddNumsSourceContent(),
      testContentShared = addTestContentShared,
      testContentLocal = addTestContentLocal,
      subpackage = "app"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **75.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n")
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withMultipleTestsForFile_analysingSameFile() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()

    val testContent1 =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
              assertEquals(AddNums.sumNumbers(0, 1), 1)       
          }
      }
      """.trimIndent()

    val testContent2 =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
              assertEquals(AddNums.sumNumbers(3, 4), 7)         
          }
      }
      """.trimIndent()

    testBazelWorkspace.addMultiLevelSourceAndTestFileWithContent(
      filename = "AddNums",
      sourceContent = getAddNumsSourceContent(),
      testContentShared = testContent1,
      testContentLocal = testContent2,
      subpackage = "app"
    )

    // Both the test files will correspond to one single source file
    // therefore no error would be thrown while aggregating the coverage reports.
    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.MARKDOWN,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **75.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n")
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePathList.get(0))} | 75.00% | 3 / 4 | " +
          ":white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    assertThat(readFinalMdReport()).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withMultipleTestsHittingSameLine_calculatesCoverageReportCorrectly() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")
    val protoOutputPath = "${tempFolder.root}/coverage_reports/" +
      "${filePathList.get(0).substringBeforeLast(".")}/coverage_report.pb"

    testBazelWorkspace.initEmptyWorkspace()

    val testContent1 =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")       
          }
      }
      """.trimIndent()

    val testContent2 =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")       
          }
      }
      """.trimIndent()

    testBazelWorkspace.addMultiLevelSourceAndTestFileWithContent(
      filename = "AddNums",
      sourceContent = getAddNumsSourceContent(),
      testContentShared = testContent1,
      testContentLocal = testContent2,
      subpackage = "app"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.PROTO,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val coverageReport = loadCoverageReportProto(protoOutputPath)
    val coveredLines = coverageReport.details.coveredLineList

    val expectedCoveredLine = CoveredLine.newBuilder()
      .setLineNumber(7)
      .setCoverage(Coverage.FULL)
      .build()

    assertThat(coveredLines).contains(expectedCoveredLine)
  }

  @Test
  fun testRunCoverage_withMultipleFilesHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf(
      "coverage/main/java/com/example/AddNums.kt",
      "coverage/main/java/com/example/SubNums.kt"
    )

    val subSourceContent =
      """
      package com.example
      
      class SubNums {
        companion object {
          fun subNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a - b
            }
          }
        }
      }
      """.trimIndent()

    val subTestContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class SubNumsTest {
        @Test
        fun testSubNumbers() {
          assertEquals(SubNums.subNumbers(0, 1), -1)
          assertEquals(SubNums.subNumbers(4, 3), 1)         
          assertEquals(SubNums.subNumbers(0, 0), "Both numbers are zero")
        }
      }
      """.trimIndent()

    testBazelWorkspace.initEmptyWorkspace()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "SubNums",
      testFilename = "SubNumsTest",
      sourceContent = subSourceContent,
      testContent = subTestContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult1 = getExpectedHtmlText(filePathList.get(0))
    val unescapedHtmlReport1 = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
    assertThat(unescapedHtmlReport1).isEqualTo(expectedResult1)

    val expectedResult2 = getExpectedHtmlText(filePathList.get(1))
    val unescapedHtmlReport2 = readHtmlReport(filePathList.get(1))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
    assertThat(unescapedHtmlReport2).isEqualTo(expectedResult2)
  }

  @Test
  fun testRunCoverage_sampleTestsHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf("coverage/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedHtmlText(filePathList.get(0))

    val unescapedHtmlReport = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_scriptTestsHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf("scripts/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "scripts/java/com/example",
      testSubpackage = "scripts/javatests/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedHtmlText(filePathList.get(0))

    val unescapedHtmlReport = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_appTestsHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "app/main/java/com/example",
      testSubpackage = "app/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedHtmlText(filePathList.get(0))

    val unescapedHtmlReport = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_localTestsHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    val addTestContentLocal =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 1), 1)
              assertEquals(AddNums.sumNumbers(3, 4), 7)         
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
          }
      }
      """.trimIndent()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsLocalTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = addTestContentLocal,
      sourceSubpackage = "app/main/java/com/example",
      testSubpackage = "app/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedHtmlText(filePathList.get(0))

    val unescapedHtmlReport = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_sharedTestsHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()
    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = getAddNumsTestContent(),
      sourceSubpackage = "app/main/java/com/example",
      testSubpackage = "app/sharedTest/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult = getExpectedHtmlText(filePathList.get(0))

    val unescapedHtmlReport = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_sharedAndLocalTestsHtmlFormat_generatesCoverageReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")

    testBazelWorkspace.initEmptyWorkspace()

    val addTestContentShared =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
              assertEquals(AddNums.sumNumbers(0, 1), 1)       
          }
      }
      """.trimIndent()

    val addTestContentLocal =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
              assertEquals(AddNums.sumNumbers(3, 4), 7)         
          }
      }
      """.trimIndent()

    testBazelWorkspace.addMultiLevelSourceAndTestFileWithContent(
      filename = "AddNums",
      sourceContent = getAddNumsSourceContent(),
      testContentShared = addTestContentShared,
      testContentLocal = addTestContentLocal,
      subpackage = "app"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.HTML,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val expectedResult =
      """
    <!DOCTYPE html>
    <html lang="en">
    <head>
      <meta charset="UTF-8">
      <meta name="viewport" content="width=device-width, initial-scale=1.0">
      <title>Coverage Report</title>
      <style>
        body {
          font-family: Arial, sans-serif;
          font-size: 12px;
          line-height: 1.6;
          padding: 20px;
        }
        table {
          width: 100%;
          border-collapse: collapse;
          margin-bottom: 20px;
        }
        th, td {
          padding: 8px;
          text-align: left;
          white-space: pre-wrap;
          border-bottom: 1px solid #e3e3e3;
        }
        .line-number-col {
          width: 4%;
        }
        .source-code-col {
          width: 96%;
        }
        .covered-line, .not-covered-line, .partially-covered-line, .uncovered-line {
          white-space: pre-wrap;
        }
        .covered-line {
          background-color: #c8e6c9; /* Light green */
        }
        .not-covered-line {
          background-color: #ffcdd2; /* Light red */
        }
        .partially-covered-line {
          background-color: #fff59d; /* Light yellow */
        }
        .uncovered-line {
          background-color: #f7f7f7; /* light gray */
        }
        .coverage-summary {
          margin-bottom: 20px;
        }
        h2 {
          text-align: center;
        }
        ul {
          list-style-type: none;
          padding: 0;
          text-align: center;
        }
        .summary-box {
          border: 1px solid #ccc;
          border-radius: 8px;
          padding: 10px;
          margin-bottom: 20px;
          display: flex;
          justify-content: space-between;
          align-items: flex-start;
        }
        .summary-left {
          text-align: left;
        }
        .summary-right {
          text-align: right;
        }
        .legend {
          display: flex;
          align-items: center;
        }
        .legend-item {
          width: 20px;
          height: 10px;
          margin-right: 5px;
          border-radius: 2px;
          display: inline-block;
        }
        .legend .covered {
          background-color: #c8e6c9; /* Light green */
        }
        .legend .not-covered {
          margin-left: 4px;
          background-color: #ffcdd2; /* Light red */
        }
        .legend .partially-covered {
          margin-left: 4px;
          background-color: #fff59d; /* Light yellow */
        }
        @media screen and (max-width: 768px) {
          body {
            padding: 10px;
          }
          table {
            width: auto;
          }
        }
      </style>
    </head>
    <body>
      <h2>Coverage Report</h2>
      <div class="summary-box">
        <div class="summary-left">
          <strong>Covered File:</strong> ${filePathList.get(0)} <br>
          <div class="legend">
            <div class="legend-item covered"></div>
            <span>Covered</span>
            <div class="legend-item not-covered"></div>
            <span>Uncovered</span>
            <div class="legend-item partially-covered"></div>
            <span>Partially covered</span>
          </div>
        </div>
        <div class="summary-right">
          <div><strong>Coverage percentage:</strong> 75.00%</div>
          <div><strong>Line coverage:</strong> 3 / 4 covered</div>
          <div><strong>Partially covered:</strong> 0</div>
        </div>
      </div>
      <table>
        <thead>
          <tr>
            <th class="line-number-col">Line No</th>
            <th class="source-code-col">Source Code</th>
          </tr>
        </thead>
        <tbody><tr>
      <td class="line-number-row">   1</td>
      <td class="uncovered-line">package com.example</td>
    </tr><tr>
      <td class="line-number-row">   2</td>
      <td class="uncovered-line"></td>
    </tr><tr>
      <td class="line-number-row">   3</td>
      <td class="not-covered-line">class AddNums {</td>
    </tr><tr>
      <td class="line-number-row">   4</td>
      <td class="uncovered-line">  companion object {</td>
    </tr><tr>
      <td class="line-number-row">   5</td>
      <td class="uncovered-line">    fun sumNumbers(a: Int, b: Int): Any {</td>
    </tr><tr>
      <td class="line-number-row">   6</td>
      <td class="covered-line">      return if (a == 0 && b == 0) {</td>
    </tr><tr>
      <td class="line-number-row">   7</td>
      <td class="covered-line">          "Both numbers are zero"</td>
    </tr><tr>
      <td class="line-number-row">   8</td>
      <td class="uncovered-line">      } else {</td>
    </tr><tr>
      <td class="line-number-row">   9</td>
      <td class="covered-line">          a + b</td>
    </tr><tr>
      <td class="line-number-row">  10</td>
      <td class="uncovered-line">      }</td>
    </tr><tr>
      <td class="line-number-row">  11</td>
      <td class="uncovered-line">    }</td>
    </tr><tr>
      <td class="line-number-row">  12</td>
      <td class="uncovered-line">  }</td>
    </tr><tr>
      <td class="line-number-row">  13</td>
      <td class="uncovered-line">}</td>
    </tr>    </tbody>
      </table>
    </body>
    </html>
      """.trimIndent()

    val unescapedHtmlReport = readHtmlReport(filePathList.get(0))
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")

    assertThat(unescapedHtmlReport).isEqualTo(expectedResult)
  }

  @Test
  fun testRunCoverage_withProtoReportFormat_savesCoverageReportProto() {
    val sampleFile = "file.kt"
    val outputFilePath = "${tempFolder.root}/coverage_reports/file/coverage_report.pb"
    testBazelWorkspace.initEmptyWorkspace()
    tempFolder.newFile(sampleFile)
    main(
      tempFolder.root.absolutePath,
      sampleFile,
      "--format=Proto"
    )

    assertThat(File(outputFilePath).exists()).isTrue()
  }

  @Test
  fun testRunCoverage_withPartiallyCoveredLine_marksLineAsPartialInProtoReport() {
    val filePathList = listOf("coverage/main/java/com/example/AddNums.kt")
    val protoOutputPath = "${tempFolder.root}/coverage_reports/" +
      "${filePathList.get(0).substringBeforeLast(".")}/coverage_report.pb"

    testBazelWorkspace.initEmptyWorkspace()

    val testContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(3, 4), 7)
          }
      }
      """.trimIndent()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = getAddNumsSourceContent(),
      testContent = testContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.PROTO,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val coverageReport = loadCoverageReportProto(protoOutputPath)
    val line6 = coverageReport.details.coveredLineList.find { it.lineNumber == 6 }

    assertThat(line6?.coverage).isEqualTo(Coverage.PARTIAL)
  }

  @Test
  fun testRunCoverage_withDuplicateBranchIdsOnSingleLine_remainsPartialInProtoReport() {
    val filePathList = listOf("coverage/main/java/com/example/AddNums.kt")
    val protoOutputPath = "${tempFolder.root}/coverage_reports/" +
      "${filePathList.get(0).substringBeforeLast(".")}/coverage_report.pb"

    testBazelWorkspace.initEmptyWorkspace()

    val sourceWithTwoClassesOnOneLine =
      """
      package com.example
      
      class AddNums { fun first(a: Int) = if (a > 0) 1 else 0 }; class Second { fun second(b: Int) = if (b > 0) 1 else 0 }
      """.trimIndent()

    val testContent =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testTwoClassesOnSameLine() {
              assertEquals(AddNums().first(1), 1)
              assertEquals(Second().second(0), 0)
          }
      }
      """.trimIndent()

    testBazelWorkspace.addSourceAndTestFileWithContent(
      filename = "AddNums",
      testFilename = "AddNumsTest",
      sourceContent = sourceWithTwoClassesOnOneLine,
      testContent = testContent,
      sourceSubpackage = "coverage/main/java/com/example",
      testSubpackage = "coverage/test/java/com/example"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.PROTO,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val coverageReport = loadCoverageReportProto(protoOutputPath)
    val line3 = coverageReport.details.coveredLineList.find { it.lineNumber == 3 }

    assertThat(line3?.coverage).isEqualTo(Coverage.PARTIAL)
  }

  @Test
  fun testRunCoverage_sharedAndLocalTestsWithUncoveredBranch_remainsPartialInProtoReport() {
    val filePathList = listOf("app/main/java/com/example/AddNums.kt")
    val protoOutputPath = "${tempFolder.root}/coverage_reports/" +
      "${filePathList.get(0).substringBeforeLast(".")}/coverage_report.pb"

    testBazelWorkspace.initEmptyWorkspace()

    val addTestContentShared =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
          }
      }
      """.trimIndent()

    val addTestContentLocal =
      """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsLocalTest {
      
          @Test
          fun testSumNumbers() {
              assertEquals(AddNums.sumNumbers(3, 4), 7)
          }
      }
      """.trimIndent()

    testBazelWorkspace.addMultiLevelSourceAndTestFileWithContent(
      filename = "AddNums",
      sourceContent = getAddNumsSourceContent(),
      testContentShared = addTestContentShared,
      testContentLocal = addTestContentLocal,
      subpackage = "app"
    )

    RunCoverage(
      "${tempFolder.root}",
      filePathList,
      ReportFormat.PROTO,
      longCommandExecutor,
      scriptBgDispatcher
    ).execute()

    val coverageReport = loadCoverageReportProto(protoOutputPath)
    val line6 = coverageReport.details.coveredLineList.find { it.lineNumber == 6 }

    assertThat(line6?.coverage).isEqualTo(Coverage.PARTIAL)
  }

  private fun getExpectedMarkdownText(filePath: String): String {
    val markdownText = buildString {
      append("## Coverage Report\n\n")
      append("### Results\n")
      append("Number of files assessed: 1\n")
      append("Overall Coverage: **75.00%**\n")
      append("Coverage Analysis: **PASS** :white_check_mark:\n")
      append("##\n")
      append("### Passing coverage\n\n")
      append("<details>\n")
      append("<summary>Files with passing code coverage</summary><br>\n\n")
      append("| File | Coverage | Lines Hit | Status | Min Required |\n")
      append("|------|:--------:|----------:|:------:|:------------:|\n")
      append(
        "| ${getFilenameAsDetailsSummary(filePath)} | 75.00% | " +
          "3 / 4 | :white_check_mark: | $MIN_THRESHOLD% |\n\n"
      )
      append("</details>")
      append(oppiaCoverageWikiPageLinkNote)
    }

    return markdownText
  }

  private fun getExpectedHtmlText(filePath: String): String {
    val htmlText =
      """
    <!DOCTYPE html>
    <html lang="en">
    <head>
      <meta charset="UTF-8">
      <meta name="viewport" content="width=device-width, initial-scale=1.0">
      <title>Coverage Report</title>
      <style>
        body {
          font-family: Arial, sans-serif;
          font-size: 12px;
          line-height: 1.6;
          padding: 20px;
        }
        table {
          width: 100%;
          border-collapse: collapse;
          margin-bottom: 20px;
        }
        th, td {
          padding: 8px;
          text-align: left;
          white-space: pre-wrap;
          border-bottom: 1px solid #e3e3e3;
        }
        .line-number-col {
          width: 4%;
        }
        .source-code-col {
          width: 96%;
        }
        .covered-line, .not-covered-line, .partially-covered-line, .uncovered-line {
          white-space: pre-wrap;
        }
        .covered-line {
          background-color: #c8e6c9; /* Light green */
        }
        .not-covered-line {
          background-color: #ffcdd2; /* Light red */
        }
        .partially-covered-line {
          background-color: #fff59d; /* Light yellow */
        }
        .uncovered-line {
          background-color: #f7f7f7; /* light gray */
        }
        .coverage-summary {
          margin-bottom: 20px;
        }
        h2 {
          text-align: center;
        }
        ul {
          list-style-type: none;
          padding: 0;
          text-align: center;
        }
        .summary-box {
          border: 1px solid #ccc;
          border-radius: 8px;
          padding: 10px;
          margin-bottom: 20px;
          display: flex;
          justify-content: space-between;
          align-items: flex-start;
        }
        .summary-left {
          text-align: left;
        }
        .summary-right {
          text-align: right;
        }
        .legend {
          display: flex;
          align-items: center;
        }
        .legend-item {
          width: 20px;
          height: 10px;
          margin-right: 5px;
          border-radius: 2px;
          display: inline-block;
        }
        .legend .covered {
          background-color: #c8e6c9; /* Light green */
        }
        .legend .not-covered {
          margin-left: 4px;
          background-color: #ffcdd2; /* Light red */
        }
        .legend .partially-covered {
          margin-left: 4px;
          background-color: #fff59d; /* Light yellow */
        }
        @media screen and (max-width: 768px) {
          body {
            padding: 10px;
          }
          table {
            width: auto;
          }
        }
      </style>
    </head>
    <body>
      <h2>Coverage Report</h2>
      <div class="summary-box">
        <div class="summary-left">
          <strong>Covered File:</strong> $filePath <br>
          <div class="legend">
            <div class="legend-item covered"></div>
            <span>Covered</span>
            <div class="legend-item not-covered"></div>
            <span>Uncovered</span>
            <div class="legend-item partially-covered"></div>
            <span>Partially covered</span>
          </div>
        </div>
        <div class="summary-right">
          <div><strong>Coverage percentage:</strong> 75.00%</div>
          <div><strong>Line coverage:</strong> 3 / 4 covered</div>
          <div><strong>Partially covered:</strong> 0</div>
        </div>
      </div>
      <table>
        <thead>
          <tr>
            <th class="line-number-col">Line No</th>
            <th class="source-code-col">Source Code</th>
          </tr>
        </thead>
        <tbody><tr>
      <td class="line-number-row">   1</td>
      <td class="uncovered-line">package com.example</td>
    </tr><tr>
      <td class="line-number-row">   2</td>
      <td class="uncovered-line"></td>
    </tr><tr>
      <td class="line-number-row">   3</td>
      <td class="not-covered-line">class ${getExpectedClassName(filePath)} {</td>
    </tr><tr>
      <td class="line-number-row">   4</td>
      <td class="uncovered-line">  companion object {</td>
    </tr><tr>
      <td class="line-number-row">   5</td>
      <td class="uncovered-line">    fun ${getExpectedFuncName(filePath)}(a: Int, b: Int): Any {</td>
    </tr><tr>
      <td class="line-number-row">   6</td>
      <td class="covered-line">      return if (a == 0 && b == 0) {</td>
    </tr><tr>
      <td class="line-number-row">   7</td>
      <td class="covered-line">          "Both numbers are zero"</td>
    </tr><tr>
      <td class="line-number-row">   8</td>
      <td class="uncovered-line">      } else {</td>
    </tr><tr>
      <td class="line-number-row">   9</td>
      <td class="covered-line">          ${getExpectedLogic(filePath)}</td>
    </tr><tr>
      <td class="line-number-row">  10</td>
      <td class="uncovered-line">      }</td>
    </tr><tr>
      <td class="line-number-row">  11</td>
      <td class="uncovered-line">    }</td>
    </tr><tr>
      <td class="line-number-row">  12</td>
      <td class="uncovered-line">  }</td>
    </tr><tr>
      <td class="line-number-row">  13</td>
      <td class="uncovered-line">}</td>
    </tr>    </tbody>
      </table>
    </body>
    </html>
      """.trimIndent()

    return htmlText
  }

  private fun createTestFileExemptionsProtoFile(testFileExemptions: TestFileExemptions): String {
    return tempFolder.newFile("test_file_exemptions.pb").also {
      it.outputStream().use(testFileExemptions::writeTo)
    }.path
  }

  private fun getExpectedClassName(filePath: String): String {
    return filePath.substringAfterLast("/").removeSuffix(".kt")
  }

  private fun getExpectedFuncName(filePath: String): String {
    when {
      filePath.endsWith("AddNums.kt") -> return "sumNumbers"
      filePath.endsWith("SubNums.kt") -> return "subNumbers"
      else -> return ""
    }
  }

  private fun getExpectedLogic(filePath: String): String {
    when {
      filePath.endsWith("AddNums.kt") -> return "a + b"
      filePath.endsWith("SubNums.kt") -> return "a - b"
      else -> return ""
    }
  }

  private fun readFinalMdReport(): String {
    return File(
      "${tempFolder.root}" +
        "$coverageDir/CoverageReport.md"
    ).readText()
  }

  private fun readHtmlReport(file: String): String {
    return File(
      "${tempFolder.root}" +
        "$coverageDir/${file.removeSuffix(".kt")}/coverage.html"
    ).readText()
  }

  private fun getAddNumsSourceContent(): String {
    return """
      package com.example
      
      class AddNums {
        companion object {
          fun sumNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a + b
            }
          }
        }
      }
    """.trimIndent()
  }

  private fun getAddNumsTestContent(): String {
    return """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class AddNumsTest {
        @Test
        fun testSumNumbers() {
          assertEquals(AddNums.sumNumbers(0, 1), 1)
          assertEquals(AddNums.sumNumbers(3, 4), 7)         
          assertEquals(AddNums.sumNumbers(0, 0), "Both numbers are zero")
        }
      }
    """.trimIndent()
  }

  private fun getLowTestSourceContent(): String {
    return """
      package com.example
      
      class LowTestNums {
        companion object {
          fun sumNumbers(a: Int, b: Int): Any {
            return if (a == 0 && b == 0) {
                "Both numbers are zero"
            } else {
                a + b
            }
          }
        }
      }
    """.trimIndent()
  }

  private fun getLowTestTestContent(): String {
    return """
      package com.example
      
      import org.junit.Assert.assertEquals
      import org.junit.Test
      
      class LowTestNumsTest {
        @Test
        fun testSumNumbers() {
          assertEquals(1, 1)
        }
      }
    """.trimIndent()
  }

  private fun initializeCommandExecutorWithLongProcessWaitTime(): CommandExecutorImpl {
    return CommandExecutorImpl(
      scriptBgDispatcher, processTimeout = 5, processTimeoutUnit = TimeUnit.MINUTES
    )
  }

  private fun getFilenameAsDetailsSummary(
    filePath: String
  ): String {
    val fileName = filePath.substringAfterLast("/")

    return "<details><summary><b>$fileName</b></summary>$filePath</details>"
  }

  private val oppiaCoverageWikiPageLinkNote = buildString {
    val wikiPageReferenceNote = ">To learn more, visit the [Oppia Android Code Coverage]" +
      "(https://github.com/oppia/oppia-android/wiki/Oppia-Android-Code-Coverage) wiki page"
    append("\n\n")
    append("#")
    append("\n")
    append(wikiPageReferenceNote)
  }

  private fun loadCoverageReportProto(
    coverageReportProto: String
  ): CoverageReport {
    return File("$coverageReportProto").inputStream().use { stream ->
      CoverageReport.newBuilder().also { builder ->
        builder.mergeFrom(stream)
      }.build()
    }
  }
}
