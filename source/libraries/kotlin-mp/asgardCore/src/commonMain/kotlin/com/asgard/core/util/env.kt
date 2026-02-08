package com.asgard.core.util

import com.asgard.core.file.Directory
import com.asgard.core.file.directory

fun env(name: String): String = system().getEnvVariable(name) ?: throw RuntimeException("Environment variable $name is not set")

fun envDirectory(envVarName: String): Directory = directory(env(envVarName)).verifyExists()

fun envNullabe(name: String): String? = system().getEnvVariable(name)

fun envLongOrNull(envKey: String): Long? {
  val envVar = system().getEnvVariable(envKey)

  return envVar?.toLongOrNull()
}

fun envBooleanDefaultFalse(s: String): Boolean {
  val envVar = system().getEnvVariable(s)

  return stringIsNumericTrue(envVar) || (envVar?.toBoolean() ?: false)
}

/**
 * Gets the value of environment variable for the given key.
 *
 *  Expects value to be equal 'true' or 'false' when set.
 *
 *  - Will default false when not set.
 *  - Will throw if incorrectly set.
 *     - We want to throw on incorrect sets to make sure we don't confuse 0/1 setting with 'true'/'false' values. */
fun envBooleanStringThrows(s: String): Boolean {
  // if not set then default to false
  val envVar = system().getEnvVariable(s) ?: return false

  return when (envVar) {
    "true" -> true
    "false" -> false
    else -> throw RuntimeException("Environment variable $s is not set to 'true' or 'false'.")
  }
}

private fun stringIsNumericTrue(s: String?): Boolean = s == "0"
