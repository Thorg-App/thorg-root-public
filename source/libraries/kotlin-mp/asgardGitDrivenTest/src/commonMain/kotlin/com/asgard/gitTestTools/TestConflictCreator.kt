package com.asgard.gitTestTools

import com.asgard.core.file.Directory

expect class TestConflictCreator {
  companion object {
    /** Expects the directories to contain

     *  The idea is that we can edit the
     *
     * - ours.md
     * - theirs.md
     *
     * And this method will generate the actual conflict.md file. Without us having to manually
     * edit the conflict file. So that we get realistic conflict file with much less effort.
     *
     * Note:
     * - ours.md and theirs.md will typically not be used in the test.
     * they are mainly there to facilitate the generation of generate the actual conflict file.
     * - In the test we only use the actual `conflict.md` and the `expected_resolved.md`
     *
     *
     * WHY we aren't running this during the tests: It takes a second to run per generation
     * of conflict file.
     *
     *  */
    fun generateConflictFilesInAllSubdirectories(dirWithWhenFolders: Directory)

    /**
     *  Given content from two files. Generates the conflicting content.
     *
     *  This will only be used for generation of test files as test tool.
     *
     *  This is envisioned not even to be called from the tests itself but to
     *  be used during coding to help generate test data. Hence, not investing
     *  into making the code pretty.*/
    fun generateConflictFileContent(
      ours: String,
      theirs: String,
    ): String
  }
}
