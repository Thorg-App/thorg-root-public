package com.asgard.gitTestTools

import com.asgard.core.extensions.joinLines
import com.asgard.core.file.Directory
import com.asgard.git.Constants

class GitTestUtils {
  companion object {
    fun replaceConflictEndWithTheirHash(directory: Directory) {
      directory
        .listFilesRecursively(false)
        .filter { file -> file.isFile }
        .forEach { file ->
          file
            .readLines()
            .map { line ->
              if (line.contains(Constants.GitConflictMarkers.CONFLICT_END)) {
                // Not using constant value so that search of '>>>>>>> THEIR_HASH'
                // finds this string
                ">>>>>>> THEIR_HASH"
              } else {
                line
              }
            }.joinLines()
            .let { sanitizedContent ->
              file.writeText(sanitizedContent)
            }
        }
    }
  }
}
