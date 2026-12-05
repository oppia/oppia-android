package org.oppia.android.scripts.coverage

import org.oppia.android.scripts.common.BazelClient
import org.oppia.android.scripts.common.CommandExecutor
import org.oppia.android.scripts.common.ScriptBackgroundCoroutineDispatcher
import org.oppia.android.scripts.proto.BazelTestTarget
import org.oppia.android.scripts.proto.BranchCoverage
import org.oppia.android.scripts.proto.Coverage
import org.oppia.android.scripts.proto.CoverageDetails
import org.oppia.android.scripts.proto.CoverageFailure
import org.oppia.android.scripts.proto.CoverageReport
import org.oppia.android.scripts.proto.CoveredLine
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.security.MessageDigest

/**
 * Class responsible for running coverage analysis asynchronously.
 *
 * @param repoRoot the root directory of the repository
 * @param scriptBgDispatcher the [ScriptBackgroundCoroutineDispatcher] to be used for running the coverage command
 * @param commandExecutor executes the specified command in the specified working directory
 */
class CoverageRunner(
  private val repoRoot: File,
  private val scriptBgDispatcher: ScriptBackgroundCoroutineDispatcher,
  private val commandExecutor: CommandExecutor
) {
  private val bazelClient by lazy { BazelClient(repoRoot, commandExecutor) }

  /**
   * Runs coverage analysis asynchronously for the Bazel test target.
   *
   * @param bazelTestTarget Bazel test target to analyze coverage
   * @return the analysed coverage data report
   */
  fun retrieveCoverageDataForTestTarget(
    bazelTestTarget: String
  ): List<CoverageReport> {
    val coverageResults = bazelClient.runCoverageForTestTarget(bazelTestTarget)

    return coverageResults
      .map { singleCoverageDatFileLines ->
        parseCoverageDataFileLines(singleCoverageDatFileLines, bazelTestTarget)
      }.takeIf { it.isNotEmpty() } ?: listOf(
      generateFailedCoverageReport(
        bazelTestTarget,
        "Coverage retrieval failed for the test target: $bazelTestTarget"
      )
    )
  }

  private fun parseCoverageDataFileLines(
    coverageData: List<String>,
    bazelTestTarget: String
  ): CoverageReport {
    val extractedFileName = "${extractTargetName(bazelTestTarget)}.kt"

    val sfStartIdx = coverageData.indexOfFirst {
      it.startsWith("SF:") && it.substringAfter("SF:").substringAfterLast("/") == extractedFileName
    }
    if (sfStartIdx == -1) {
      return generateFailedCoverageReport(
        bazelTestTarget,
        "Source File: $extractedFileName not found in the coverage data"
      )
    }
    val eofIdx = coverageData.subList(sfStartIdx, coverageData.size)
      .indexOfFirst {
        it.startsWith("end_of_record")
      }

    if (eofIdx == -1) {
      return generateFailedCoverageReport(
        bazelTestTarget,
        "End of record for the test target $bazelTestTarget not found in the coverage report"
      )
    }

    val fileSpecificCovDatLines = coverageData.subList(sfStartIdx, sfStartIdx + eofIdx + 1)

    val coverageDataProps = fileSpecificCovDatLines.groupBy { line ->
      line.substringBefore(":")
    }.mapValues { (_, lines) ->
      lines.map { line ->
        line.substringAfter(":").split(",")
      }
    }

    val filePath = coverageDataProps["SF"]?.firstOrNull()?.get(0)
    val linesFound = coverageDataProps["LF"]?.singleOrNull()?.single()?.toInt() ?: 0

    val branchDataByLine = coverageDataProps["BRDA"]
      ?.groupBy { it[0].toInt() }
      .orEmpty()

    val coveredLines = coverageDataProps["DA"]?.map { (lineNumStr, hitCountStr) ->
      val lineNum = lineNumStr.toInt()
      val hitCount = hitCountStr.toInt()
      val branchCoverages = branchDataByLine[lineNum].orEmpty().mapNotNull { branchRecord ->
        val blockId = branchRecord.getOrNull(1) ?: return@mapNotNull null
        val branchId = branchRecord.getOrNull(2) ?: return@mapNotNull null
        val taken = branchRecord.getOrNull(3)
        val isTaken = taken != null && taken != "-" && (taken.toIntOrNull() ?: 0) > 0
        BranchCoverage.newBuilder()
          .setBlockId(blockId)
          .setBranchId(branchId)
          .setIsTaken(isTaken)
          .build()
      }
      val lineCoverage = if (hitCount > 0) {
        if (branchCoverages.isEmpty() || branchCoverages.all { it.isTaken }) {
          Coverage.FULL
        } else {
          Coverage.PARTIAL
        }
      } else {
        Coverage.NONE
      }
      CoveredLine.newBuilder().apply {
        this.lineNumber = lineNum
        this.coverage = lineCoverage
        addAllBranchCoverage(branchCoverages)
      }.build()
    }.orEmpty()

    val linesHit = coveredLines.count {
      it.coverage == Coverage.FULL || it.coverage == Coverage.PARTIAL
    }

    val file = File(repoRoot, filePath)
    val fileSha1Hash = calculateSha1(file.absolutePath)

    val bazelTestTargetName = BazelTestTarget.newBuilder()
      .setTestTargetName(bazelTestTarget)
      .build()

    val coverageDetails = CoverageDetails.newBuilder()
      .addBazelTestTargets(bazelTestTargetName)
      .setFilePath(filePath)
      .setFileSha1Hash(fileSha1Hash)
      .addAllCoveredLine(coveredLines)
      .setLinesFound(linesFound)
      .setLinesHit(linesHit)
      .build()

    return CoverageReport.newBuilder()
      .setDetails(coverageDetails)
      .build()
  }
}

private fun generateFailedCoverageReport(
  bazelTestTarget: String,
  failureMessage: String
): CoverageReport {
  val coverageFailure = CoverageFailure.newBuilder()
    .setBazelTestTarget(bazelTestTarget)
    .setFailureMessage(failureMessage)
    .build()

  return CoverageReport.newBuilder()
    .setFailure(coverageFailure)
    .build()
}

private fun extractTargetName(bazelTestTarget: String): String {
  val targetName = bazelTestTarget
    .substringAfterLast("/")
    .substringAfterLast(":")
    .trim()
  return targetName.removeSuffix("LocalTest").removeSuffix("Test")
}

private fun calculateSha1(filePath: String): String {
  val fileBytes = Files.readAllBytes(Paths.get(filePath))
  val digest = MessageDigest.getInstance("SHA-1")
  val hashBytes = digest.digest(fileBytes)
  return hashBytes.joinToString("") { "%02x".format(it) }
}
