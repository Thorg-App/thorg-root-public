package com.thorg.testsetup.data

import com.asgard.core.file.Directory

data class Copied(
  val destinationDir: Directory,
  val searchTestNotes: List<com.thorg.testsetup.data.SearchTestNote>,
)
