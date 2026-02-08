package com.asgard.core.nodejs.fs.path.impl

import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path

/**
 * Provides platform-specific access to kotlinx-io FileSystem.
 * Uses SystemFileSystem on all platforms.
 */
internal expect val platformFileSystem: FileSystem

/**
 * Gets the current working directory as an absolute path.
 */
internal expect fun getCurrentWorkingDirectory(): Path
