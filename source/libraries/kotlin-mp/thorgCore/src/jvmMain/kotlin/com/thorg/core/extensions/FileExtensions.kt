package com.thorg.core.extensions

import com.asgard.core.file.File

fun File.isMarkdownExtension(): Boolean = this.extension == "md"
