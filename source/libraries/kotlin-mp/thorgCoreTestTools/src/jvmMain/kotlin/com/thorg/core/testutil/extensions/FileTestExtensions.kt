package com.thorg.core.testutil.extensions

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.file
import com.asgard.core.testTools.tmpTestDir
import com.asgard.core.util.system
import com.asgard.core.util.uuidFactory
import com.thorg.core.testutil.TF

data class NoteLikeWrittenResult(
  val id: String,
  val content: String,
  val title: String,
  val updated: Long,
  val file: File,
)

/** Writes note like content to file. */
fun File.writeNoteLikeContent(
  id: String = TF.noteIdGenerator.generateUniqueNoteId(),
  content: String = id.reversed(),
  title: String = "title-val",
  updated: Long = system().currentTimeMillis(),
): NoteLikeWrittenResult {
  this.writeText(
    """
---
id: $id
title: "$title"
desc: ''
updated: $updated
---

$content
    """.trimMargin(),
  )

  return NoteLikeWrittenResult(id, content, title, updated, this)
}

fun main(args: Array<String>) {
  val testDir = tmpTestDir()
  val file = testDir.resolve("test.md")
  file.writeNoteLikeContent()
  println(file.readText())
}
