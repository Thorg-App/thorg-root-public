package com.thorg.testdata

import com.asgard.core.file.impl.filePath

object SubmoduleMarkdownFiles {
  val FOR_CONTEXT_TEST =
    ContextTestData(
      "21gsawfsx6xbh8fn0falbf6",
      listOf(
        "/some/path/file-1",
        "/some/path/dir-1",
      ),
    )
}

data class ContextTestData(
  val noteId: String,
  val contextFiles: List<String>,
)
