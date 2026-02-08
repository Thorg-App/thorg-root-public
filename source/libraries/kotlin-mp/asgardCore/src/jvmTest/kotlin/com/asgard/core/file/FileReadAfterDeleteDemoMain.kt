package com.asgard.core.file

import java.io.File

/**
 * This demo creates a temporary file with content, then opens an input stream
 * and deletes the file using standard file deletion semantics. It then reads from
 * the already-open stream. This helps us observe whether the file system clears
 * the file content (i.e. defiles) before the file marker is removed.
 *
 * Hypothesis under test:
 *   "When a file gets deleted, its presence (or an open handle) remains valid
 *    while the content is already cleared by the file system."
 *
 * Expected behavior on typical Unix-like systems:
 *   - The file is unlinked from the directory, so File.exists() returns false.
 *   - However, the open stream still returns the original content.
 */
fun main() {
  // Create a temporary file with initial content.
  val tempFile = File.createTempFile("demo", ".txt")
  tempFile.writeText("This is test content.")
  println("Before deletion -> exists: ${tempFile.exists()}, content: '${tempFile.readText()}'")

  // Open an input stream to simulate a parser that may read the file concurrently.
  val fileInputStream = tempFile.inputStream()

  // Delete the file using standard deletion semantics.
  val deletionResult = tempFile.delete()
  println("After deletion call -> deletionResult: $deletionResult, exists: ${tempFile.exists()}")

  // Read from the already-open stream.
  val contentAfterDeletion = fileInputStream.bufferedReader().readText()
  println("Content read from open stream after deletion: '$contentAfterDeletion'")

  // Clean up: close the open stream.
  fileInputStream.close()
}
