package com.asgard.git.internal

import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.joinLines
import com.asgard.core.util.verify
import com.asgard.git.data.GitConflictSegment
import com.asgard.git.data.WhoToFavorInConflict

enum class ConflictMarkerType {
  OURS_START,
  TRANSITION_TO_THEIRS,
  THEIRS_END,
}

data class SegmentMarker(
  val type: ConflictMarkerType,
  val line: String,
)

@NotThreadSafe("Git conflict for a file is expected to be processed by a single thread.")
class GitConflictSegmentBuilder {
  val markerMap = mutableMapOf<ConflictMarkerType, SegmentMarker>()
  val ours: MutableList<String> = mutableListOf()
  val theirs: MutableList<String> = mutableListOf()
  val common: MutableList<String> = mutableListOf()

  /**
   * We want to record the segment markers for cases where the resolution
   * strategy decides not to resolve the conflict, and hence by storing the
   * markers we will be able to re-construct how the conflict looked like
   * without losing data.*/
  fun recordSegmentMarker(segmentMarker: SegmentMarker) {
    verify(markerMap.containsKey(segmentMarker.type).not()) {
      MessageWithValues(
        "SegmentMarker already recorded for type",
        Val(segmentMarker.type.name, ValType.GIT_SEGMENT_MARKER_TYPE),
      )
    }

    markerMap[segmentMarker.type] = segmentMarker
  }

  fun build(): GitConflictSegment =
    GitConflictSegmentImpl(
      ours = ours,
      theirs = theirs,
      common = common,
      markerMap = markerMap,
    )
}

data class GitConflictSegmentImpl(
  val ours: List<String>,
  val theirs: List<String>,
  val common: List<String>,
  val markerMap: Map<ConflictMarkerType, SegmentMarker>,
) : GitConflictSegment {
  override fun ours(): List<String> {
    if (ours.isNotEmpty()) {
      verifyCommonIsEmpty()
    }

    return ours
  }

  override fun theirs(): List<String> {
    if (theirs.isNotEmpty()) {
      verifyCommonIsEmpty()
    }

    return theirs
  }

  override fun common(): List<String> {
    if (isCommonOnly()) {
      verifyCommonOnly()
    }

    return common
  }

  private fun isCommonOnly(): Boolean {
    if (common.isNotEmpty()) {
      verifyCommonOnly()

      return true
    }

    return false
  }

  private fun verifyCommonIsEmpty() {
    verify(
      common.isEmpty(),
    ) {
      MessageWithValues(
        "common should be empty when ours is populated",
        Val(common.joinLines(), ValType.FILE_CONTENT),
      )
    }
  }

  private fun verifyCommonOnly() {
    verify(
      ours.isEmpty(),
      "ours should be empty when common is populated",
    )
    verify(
      theirs.isEmpty(),
      "theirs should be empty when common is populated",
    )
  }

  override fun reconstructOriginal(): List<String> {
    if (isCommonOnly()) {
      // If there is no conflict then we just return the common code.
      return common
    } else {
      val reconstructed = mutableListOf<String>()

      markerMap.getValue(ConflictMarkerType.OURS_START).let {
        reconstructed.add(it.line)
      }
      reconstructed.addAll(ours)
      markerMap.getValue(ConflictMarkerType.TRANSITION_TO_THEIRS).let {
        reconstructed.add(it.line)
      }
      reconstructed.addAll(theirs)
      markerMap.getValue(ConflictMarkerType.THEIRS_END).let {
        reconstructed.add(it.line)
      }
      return reconstructed
    }
  }

  override fun reconstructOneSide(whoToFavor: WhoToFavorInConflict): List<String> =
    if (isCommonOnly()) {
      // If there is no conflict then we just return the common code.
      common
    } else {
      when (whoToFavor) {
        WhoToFavorInConflict.OURS -> {
          ours
        }

        WhoToFavorInConflict.THEIRS -> {
          theirs
        }
      }
    }

  override fun oursStartMarker(): String = markerMap[ConflictMarkerType.OURS_START]!!.line

  override fun conflictTransitionMarker(): String = markerMap[ConflictMarkerType.TRANSITION_TO_THEIRS]!!.line

  override fun theirsEndMarker(): String = markerMap[ConflictMarkerType.THEIRS_END]!!.line

  override fun isEmpty(): Boolean = ours.isEmpty() && theirs.isEmpty() && common.isEmpty()

  override fun isThereConflict(): Boolean = ours.isNotEmpty() || theirs.isNotEmpty()
}
