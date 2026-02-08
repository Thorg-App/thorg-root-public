package com.asgard.git.internal

import com.asgard.core.file.File
import com.asgard.core.threading.collections.MutableSynchronizedList
import com.asgard.git.Constants
import com.asgard.git.Constants.GitConflictMarkers.Companion.CONFLICT_END
import com.asgard.git.Constants.GitConflictMarkers.Companion.CONFLICT_TRANSITION
import com.asgard.git.data.GitConflictSegment
import com.asgard.git.data.GitConflictingFile

private class SegmentCollector {
  val segments = MutableSynchronizedList<GitConflictSegment>()

  suspend fun takeIfNotEmpty(segment: GitConflictSegment) {
    if (segment.isEmpty()) {
      // We only care about segments with lines. And want to allow SegmentCollector
      // to be called even when segments haven't been populated, for ease of use.
      return
    }

    segments.add(segment)
  }
}

/**
 * State based off the markers in the file.
 *
 * The following are state transition markers:
 * "<<<<<<<" entry into State.IN_CONFLICT_OURS
 * "=======" entry into State.IN_CONFLICT_THEIRS
 * ">>>>>>>" exit from State.IN_CONFLICT_THEIRS into State.NOT_IN_CONFLICT */
private enum class ConflictState {
  IN_CONFLICT_OURS,
  IN_CONFLICT_THEIRS,
  NOT_IN_CONFLICT,
}

class GitConflictingFileParser {
  suspend fun parse(file: File): GitConflictingFile =
    GitConflictingFileImpl(
      segments = parseAsSegments(file.readText()),
      file = file,
    )

  suspend fun parseAsSegments(fileContent: String): List<GitConflictSegment> {
    val lines = fileContent.lines()

    val segmentCollector = SegmentCollector()

    var segmentBuilder = GitConflictSegmentBuilder()

    var conflictState = ConflictState.NOT_IN_CONFLICT

    val switchSegment =
      suspend {
        segmentCollector.takeIfNotEmpty(segmentBuilder.build())

        segmentBuilder = GitConflictSegmentBuilder()
      }

    for (line in lines) {
      if (line.startsWith(Constants.GitConflictMarkers.CONFLICT_START)) {
        // We are entering a new conflict segment, so we need to save the
        // previous one if there was one.
        switchSegment()

        // Record after the switch.
        segmentBuilder.recordSegmentMarker(SegmentMarker(ConflictMarkerType.OURS_START, line))

        conflictState = ConflictState.IN_CONFLICT_OURS
      } else if (line.startsWith(CONFLICT_TRANSITION)) {
        // We are transitioning from ours to theirs version of the conflict.
        // We are staying within the same segment, so we don't need to consume.
        conflictState = ConflictState.IN_CONFLICT_THEIRS
        segmentBuilder.recordSegmentMarker(SegmentMarker(ConflictMarkerType.TRANSITION_TO_THEIRS, line))
      } else if (line.startsWith(CONFLICT_END)) {
        // Record prior to the switch.
        segmentBuilder.recordSegmentMarker(SegmentMarker(ConflictMarkerType.THEIRS_END, line))

        // We are exiting the conflict segment, so we need to save the conflicted segment.
        switchSegment()

        conflictState = ConflictState.NOT_IN_CONFLICT
      } else {
        when (conflictState) {
          ConflictState.IN_CONFLICT_OURS -> {
            segmentBuilder.ours.add(line)
          }

          ConflictState.IN_CONFLICT_THEIRS -> {
            segmentBuilder.theirs.add(line)
          }

          ConflictState.NOT_IN_CONFLICT -> {
            segmentBuilder.common.add(line)
          }
        }
      }
    }

    // We are done with processing. If we were in common code we would have
    // a segment hanging around that we need to save.
    switchSegment()

    return segmentCollector.segments.toList()
  }
}
