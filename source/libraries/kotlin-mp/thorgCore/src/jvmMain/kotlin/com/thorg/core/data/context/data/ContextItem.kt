package com.thorg.core.data.context.data

import com.asgard.core.file.File

sealed interface ContextItem

data class ContextFile(
  val file: File,
) : ContextItem
