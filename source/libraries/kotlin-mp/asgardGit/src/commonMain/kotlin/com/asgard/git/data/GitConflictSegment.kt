package com.asgard.git.data

enum class WhoToFavorInConflict {
  OURS,
  THEIRS,
}

/**
 * Use [[isThereConflict]] to find out if there is conflict:
. */
interface GitConflictSegment {
  /**
   * In the conflict file this is the part between <<<<<<< and =======
   *
   * Each line in the list is a line in the file.
   * */
  fun ours(): List<String>

  /**
   * In the conflict file this is the part between ======= and >>>>>>>
   *
   * Each line in the list is a line in the file.
   * */
  fun theirs(): List<String>

  /**
   * This is populated when we are dealing with a segment that
   * isn't in conflict.
   *
   * Each line in the list is a line in the file.
   * */
  fun common(): List<String>

  fun isEmpty(): Boolean

  /**
   * If there is conflict then this will return true.
   *
   * WHEN there is conflict then both 'ours' & 'theirs' should be populated.
   * WHEN there is no conflict then common should be populated
   *  */
  fun isThereConflict(): Boolean

  /** Reconstruct the original way that conflict segment looked like.
   *
   *  This is useful when the resolution strategy does not want to auto resolve.*/
  fun reconstructOriginal(): List<String>

  /**
   * Reconstructs the segment to how one side used to look like.
   *
   * If wer are in non-conflicting segment then we just return the common code.
   * Otherwise, we return the code of the side that we want to favor.
   *  */
  fun reconstructOneSide(whoToFavor: WhoToFavorInConflict): List<String>

  /**
   * Ours start marker will typically be:
   * <<<<<<< HEAD
   * */
  fun oursStartMarker(): String

  /**
   * Should always be "=======" but we will get it from actual conflict
   * for good measure to avoid using a constant that could be different in
   * some cases that we aren't aware of with GIT.
   * */
  fun conflictTransitionMarker(): String

  /**
   * Theirs end marker will typically be:
   * >>>>>>> $commit_hash */
  fun theirsEndMarker(): String
}
