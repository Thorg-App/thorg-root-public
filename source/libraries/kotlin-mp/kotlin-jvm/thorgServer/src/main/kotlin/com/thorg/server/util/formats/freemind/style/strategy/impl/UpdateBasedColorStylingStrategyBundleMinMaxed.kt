package com.thorg.server.util.formats.freemind.style.strategy.impl

import com.thorg.core.data.NoteCompositeByNameFiltered
import com.thorg.core.data.impl.TreeBundle
import com.thorg.server.util.formats.freemind.style.strategy.ColorStylingStrategy

private const val BLACK = "#000000"
private const val GRAY = "#808080"
private const val ALUMINUM = "#A9A9A9"

/** Color styles based on the min/max update date within the given bundle.
 *
 *  Meaning the:
 *  MIN - coldest color will be based off the MIN value within the bundle.
 *  MAX - hottest color will be based off the MAX value within the bundle.
 *  */
class UpdateBasedColorStylingStrategyBundleMinMaxed private constructor(
  private val minMillis: Long,
  private val maxMillis: Long,
  /** Pre-computed map of composite id to updatedMillis for fast lookup. */
  private val updatedMillisMap: Map<String, Long>,
  private val fallbackColor: String = ALUMINUM,
) : ColorStylingStrategy {
  companion object {
    suspend fun create(
      treeBundle: TreeBundle,
      fallbackColor: String = ALUMINUM,
    ): UpdateBasedColorStylingStrategyBundleMinMaxed {
      val allNonEmptyInTree = treeBundle.allNonEmptyInTree()
      
      // Pre-compute all updatedMillis values
      val updatedMillisMap = allNonEmptyInTree.associate { it.id to it.updatedMillis() }
      
      val minMillis = if (allNonEmptyInTree.isEmpty()) 0L else updatedMillisMap.values.min()
      val maxMillis = if (allNonEmptyInTree.isEmpty()) 0L else updatedMillisMap.values.max()
      
      return UpdateBasedColorStylingStrategyBundleMinMaxed(
        minMillis = minMillis,
        maxMillis = maxMillis,
        updatedMillisMap = updatedMillisMap,
        fallbackColor = fallbackColor,
      )
    }
  }

  private fun interpolateThermalColor(
    minMillis: Long,
    maxMillis: Long,
    currentMillis: Long,
  ): String {
    val normalized = (currentMillis - minMillis).toFloat() / (maxMillis - minMillis)

    // Color points
    val colorRanges =
      listOf(
        Triple(0, 0, 139), // Dark Blue
        Triple(173, 216, 230), // Light Blue
        Triple(0, 128, 0), // Green
        Triple(255, 255, 0), // Yellow
        Triple(255, 165, 0), // Orange
        Triple(255, 0, 0), // Red
      )

    // Find the appropriate color range and interpolate
    val range = (colorRanges.size - 1) * normalized
    val index = range.toInt()
    val t = range - index
    val color =
      if (index < colorRanges.size - 1) {
        lerpColor(
          colorRanges[index],
          colorRanges[index + 1],
          t,
        )
      } else {
        colorRanges.last()
      }

    return "#%02x%02x%02x".format(color.first, color.second, color.third)
  }

  // Linearly interpolates between two color values
  private fun lerpColor(
    colorStart: Triple<Int, Int, Int>,
    colorEnd: Triple<Int, Int, Int>,
    t: Float,
  ): Triple<Int, Int, Int> =
    Triple(
      lerp(colorStart.first, colorEnd.first, t),
      lerp(colorStart.second, colorEnd.second, t),
      lerp(colorStart.third, colorEnd.third, t),
    )

  // Linear interpolation function
  private fun lerp(
    start: Int,
    end: Int,
    t: Float,
  ): Int = (start + (end - start) * t).toInt()

  private fun interpolateColor(
    minMillis: Long,
    maxMillis: Long,
    currentMillis: Long,
  ): String {
    if (currentMillis == 0L) {
      return fallbackColor
    }

    return interpolateThermalColor(minMillis, maxMillis, currentMillis)
  }

  override fun getColor(noteComposite: NoteCompositeByNameFiltered): String {
    val updatedMillis = updatedMillisMap[noteComposite.id] ?: 0L
    return interpolateColor(minMillis, maxMillis, updatedMillis)
  }
}
