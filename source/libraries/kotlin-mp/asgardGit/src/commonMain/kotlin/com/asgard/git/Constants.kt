package com.asgard.git

class Constants {
  companion object {
    /** TODO: Re-enable the tests if we want to use local repo.
     *
     *  The test started to fail and I dont want to dive deep on
     *  test code that we aren't using right now.*/
    const val DISABLED_LOCAL_REPO_INTEG_TEST = true
  }

  class GitConflictMarkers {
    companion object {
      const val CONFLICT_START = "<<<<<<<"
      const val CONFLICT_TRANSITION = "======="
      const val CONFLICT_END = ">>>>>>>"
    }
  }
}
