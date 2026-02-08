package com.thorg.core.visitHistory.data

import com.asgard.core.annotation.AnchorPoint

@AnchorPoint("anchor_point.xuei44m5sdOdsY7BZPK6XtH2")
enum class VisitAction(
  val shortName: String,
) {
  FOCUS("F"),
  UNFOCUS("U"),
  ;

  companion object {
    fun fromShortName(shortName: String): VisitAction {
      /**
       * Optimization vs find, came out pretty much the same.
       *
       * Came out about 20% faster than using .find { it.shortName == shortName }
       * But this is going to be potentially called millions of times (when user
       * has long visit histories over tie), so still could be worthwhile to keep
       * as it's quite safe due to unit testing.
       *
       * ### .Find
       * | Metric       | (nanos)         | (millis)        |
       * |--------------|-----------------|-----------------|
       * | Min          |              10 |           0.000 |
       * | P50 (Median) |              20 |           0.000 |
       * | P90          |              21 |           0.000 |
       * | P95          |              70 |           0.000 |
       * | P99          |             110 |           0.000 |
       * | P99.9        |             671 |           0.001 |
       * | Max          |          34,367 |           0.034 |
       * | Total        |      25,688,308 |          25.688 |
       * | Iterations   |       1,000,000 |                 |
       *
       * ### When/Case
       * | Metric       | (nanos)         | (millis)        |
       * |--------------|-----------------|-----------------|
       * | Min          |              10 |           0.000 |
       * | P50 (Median) |              20 |           0.000 |
       * | P90          |              20 |           0.000 |
       * | P95          |              70 |           0.000 |
       * | P99          |              80 |           0.000 |
       * | P99.9        |             451 |           0.000 |
       * | Max          |          28,706 |           0.029 |
       * | Total        |      22,652,214 |          22.652 |
       * | Iterations   |       1,000,000 |                 |
       * */

      return when (shortName) {
        "F" -> {
          FOCUS
        }

        "U" -> {
          UNFOCUS
        }

        else -> {
          throw IllegalArgumentException("Unknown VisitAction shortName: $shortName")
        }
      }
    }
  }
}
