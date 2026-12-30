package org.oppia.android.scripts.assets

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.GZIPInputStream
import org.oppia.android.scripts.assets.main as generateDevTestImages

/** Tests for [generateDevTestImages]. */
// Function name: test names are conventionally named with underscores.
@Suppress("FunctionName")
class GenerateDevTestImagesTest {
  @field:[Rule JvmField] val tempFolder = TemporaryFolder()

  @Test
  fun testGeneratePng_producesValidPngMagicBytes() {
    val generatedImages = generateImages("png")
    val expectedMagicBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)

    assertThat(generatedImages.png.readBytes().take(expectedMagicBytes.size).toByteArray())
      .isEqualTo(expectedMagicBytes)
  }

  @Test
  fun testGenerateSvgz_decompressesToExactInputSvg() {
    val generatedImages = generateImages("round_trip")
    val decompressedSvg =
      GZIPInputStream(generatedImages.svgz.inputStream()).use { it.readBytes() }

    assertThat(decompressedSvg).isEqualTo(generatedImages.inputSvg.readBytes())
  }

  @Test
  fun testGenerateSvgz_repeatedRunsProduceIdenticalBytes() {
    val firstImages = generateImages("first")
    val secondImages = generateImages("second")

    assertThat(secondImages.svgz.readBytes()).isEqualTo(firstImages.svgz.readBytes())
  }

  private fun generateImages(outputDirectoryName: String): GeneratedImages {
    val inputSvg = File(tempFolder.root, "input.svg").apply { writeText(SVG_CONTENT) }
    val outputDirectory = tempFolder.newFolder(outputDirectoryName)
    val png = File(outputDirectory, "output.png")
    val svgz = File(outputDirectory, "output.svgz")

    generateDevTestImages(inputSvg.absolutePath, png.absolutePath, svgz.absolutePath)

    return GeneratedImages(png, svgz, inputSvg)
  }

  private data class GeneratedImages(val png: File, val svgz: File, val inputSvg: File)

  private companion object {
    const val SVG_CONTENT = "<svg xmlns=\"http://www.w3.org/2000/svg\"><circle r=\"4\"/></svg>"
  }
}
