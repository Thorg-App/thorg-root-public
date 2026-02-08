package com.asgard

import com.asgard.platform.getTmpDirRoot

class AsgardEnvironment {
  /** [Build Type](thorg://notes/s0px76unq0ftqxlox6qahbb)
   *
   * @AnchorPoint("anchor_point.lBgMxwU5YLgBqScIuAa9ndI3.E")
   *  */
  enum class BuildType(
    val shouldRunValidationsThatCanCrashApp: Boolean,
    val shouldAllowDevOnlyFilesInBuild: Boolean,
    /** [Is Non Release](thorg://notes/w2kmnn7fx31lpss687kaktk)
     *
     *  @AnchorPoint("anchor_point.xvArUJG8K0OOyTqJhAnsID7q.E")
     *  */
    val isNonRelease: Boolean,
    val isRelease: Boolean,
  ) {
    TEST_BUILD(
      shouldRunValidationsThatCanCrashApp = true,
      shouldAllowDevOnlyFilesInBuild = true,
      isNonRelease = true,
      isRelease = false,
    ),
    RELEASE_BUILD(
      shouldRunValidationsThatCanCrashApp = false,
      shouldAllowDevOnlyFilesInBuild = false,
      isNonRelease = false,
      isRelease = true,
    ),
  }

  companion object {
    /** Will be used to perform additional validation that could lead to application crashes.
     *  Hence, we must make sure that this value is that this value is set to
     *  false prior to release.
     *
     *  TODO: add automated validation that this is false for release.
     *
     *  For now dropped a note in a pre-launch checklist about this.
     *  Related note: thorg://notes/rvmm7wpx6204evgq0xhpn5c/
     *  */
    val buildType: BuildType = BuildType.TEST_BUILD

    /**
     * This is envisioned to solve the problem of having different file path
     * roots on different platforms.
     *
     * For now, we are hard coding these values. However, in the future at the
     * app StartUp we will allow to set the value a single time if it hasn't been
     * accessed yet.
     *
     * Example use case: get the tests to run on Android which have different
     * file path for tmp directory.
     * */
    val filePathRoots: FilePathRoots =
      FilePathRoots(
        tmpDirRoot = getTmpDirRoot(),
      )
  }
}
