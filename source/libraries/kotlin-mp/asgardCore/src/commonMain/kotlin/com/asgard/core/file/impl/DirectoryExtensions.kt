package com.asgard.core.file.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.util.verify

/**
 * DirectoryExtensions:
 * Nice to have APIs without having to have 'actual' classes implement these separately.
 * */
fun Directory.listDirectories(): List<Directory> =
  this
    .listFiles()
    .filter { it.isDirectory() }
    .map { it.toDirectory(true) }

fun Directory.up(): Directory {
  val parentPath = this.path.parent()

  verify(
    parentPath != null,
    "Cannot go up from root directory",
  )

  return DirectoryImpl(parentPath!!)
}

fun Directory.resolveStartsWithOneAndOnly(namePrefix: String): File {
  val filtered =
    this
      .listFiles()
      .filter { it.name.startsWith(namePrefix) }

  verify(filtered.size == 1) {
    MessageWithValues("Expected to find exactly one file that starts with $namePrefix but found ${filtered.size}")
  }

  return filtered.first()
}
