package com.asgard.platform

/**
 * Returns the platform-appropriate tmp directory root path.
 *
 * Currently only JVM is fully implemented. iOS and JS provide stubs
 * because asgardBuildConfig's filePathRoots is only accessed from JVM context
 * (thorg-server). The iOS/JS targets exist for API compatibility with
 * dependent modules.
 */
expect fun getTmpDirRoot(): String
