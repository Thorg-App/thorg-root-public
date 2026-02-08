package com.asgard.core.file

import com.asgard.core.file.impl.FileImpl
import java.io.File as JavaFile

fun JavaFile.toAsgardFile(): File = FileImpl(this.path)
