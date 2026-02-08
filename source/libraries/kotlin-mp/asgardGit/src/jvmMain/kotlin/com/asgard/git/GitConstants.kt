package com.asgard.git

class GitConstants {
  companion object {
    /**
     * Constant representing the HEAD reference in Git.
     *
     * In Git, "HEAD" is a reference to the current commit that the working
     * directory points to.
     *
     * Something to note we cannot create a branch with the name "HEAD" in Git.
     *
     * ```
     * mac> git checkout -b HEAD
     * fatal: 'HEAD' is not a valid branch name
     * ```
     */
    const val HEAD = "HEAD"
  }
}
