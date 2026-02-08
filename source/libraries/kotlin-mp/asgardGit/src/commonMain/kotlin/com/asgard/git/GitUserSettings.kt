package com.asgard.git

import com.asgard.core.out.OutFactory

/**
 * Interface for reading git user configuration from the system.
 *
 * This provides access to global git configuration settings such as
 * user email and name that are typically set via commands like:
 * - `git config --global user.email "user@example.com"`
 * - `git config --global user.name "User Name"`
 */
interface GitUserSettings {
  /**
   * Retrieves the user's email address from git configuration.
   *
   * Equivalent to running: `git config user.email`
   *
   * @return email address if configured, null if not set or on error
   */
  suspend fun getUserEmail(): String?

  /**
   * Retrieves the user's name from git configuration.
   *
   * Equivalent to running: `git config user.name`
   *
   * @return user name if configured, null if not set or on error
   */
  suspend fun getUserName(): String?
}

/**
 * Creates a platform-specific implementation of GitUserSettings.
 *
 * @param outFactory Factory for creating structured logging output
 * @return Platform-specific implementation of GitUserSettings
 */
expect fun createGitUserSettings(outFactory: OutFactory): GitUserSettings
