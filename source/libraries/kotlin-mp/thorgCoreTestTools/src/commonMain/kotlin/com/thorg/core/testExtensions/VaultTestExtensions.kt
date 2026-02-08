package com.thorg.core.testExtensions

import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Vault

fun Vault.pathForNote(noteName: String): FilePath = this.directory.path.resolveStrictlyPrefixed("$noteName.md")
