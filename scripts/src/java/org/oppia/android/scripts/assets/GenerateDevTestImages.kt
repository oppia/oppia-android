package org.oppia.android.scripts.assets

import java.awt.Color
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import javax.imageio.ImageIO

/**
 * Generates the developer image rendering test fixtures at build time.
 *
 * The PNG is drawn manually to match the checked-in SVG fixture, so any change to
 * test_image.svg must be mirrored in [generatePng] to keep both images identical.
 * The SVGZ is a deterministic gzip of the SVG source.
 */

fun main(vararg args: String) {
  require(args.size == 3) {
    "Usage: GenerateDevTestImages <input.svg> <output.png> <output.svgz>"
  }
  val svg = File(args[0]).readBytes()
  generatePng(File(args[1]))
  writeGzip(svg, File(args[2]))
}

private fun generatePng(output: File) {
  val image = BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB)
  val graphics = image.createGraphics()
  try {
    // Keep this manually drawn pattern in sync with domain/src/main/assets/dev_image_rendering_test/images/test_image.svg.
    graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    graphics.color = Color(0xF5F8FF)
    graphics.fillRect(0, 0, 256, 256)
    graphics.paint = GradientPaint(
      24f,
      24f,
      Color(0x5577CC),
      232f,
      220f,
      Color(0x30A889),
    )
    val frame = RoundRectangle2D.Float(24f, 24f, 208f, 208f, 48f, 48f)
    graphics.fill(frame)
    graphics.clip(frame)
    graphics.color = Color(0xFFD447)
    graphics.fillOval(56, 58, 68, 68)
    graphics.color = Color(0x65B96E)
    graphics.fillOval(76, 158, 150, 100)
    graphics.color = Color(0x8BD18E)
    graphics.fillOval(20, 174, 150, 96)
  } finally {
    graphics.dispose()
  }

  check(ImageIO.write(image, "png", output)) { "No PNG writer is available." }
}

private fun writeGzip(input: ByteArray, output: File) {
  val compressed = ByteArrayOutputStream()
  val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
  try {
    DeflaterOutputStream(compressed, deflater).use { it.write(input) }
  } finally {
    deflater.end()
  }

  val checksum = CRC32().apply { update(input) }.value
  output.outputStream().use { gzip ->
    gzip.write(byteArrayOf(0x1f, 0x8b.toByte(), 8, 0, 0, 0, 0, 0, 0, 0xff.toByte()))
    gzip.write(compressed.toByteArray())
    writeLittleEndian(gzip, checksum)
    writeLittleEndian(gzip, input.size.toLong())
  }
}

private fun writeLittleEndian(output: OutputStream, value: Long) {
  for (shift in 0 until 32 step 8) {
    output.write((value shr shift).toInt() and 0xff)
  }
}
