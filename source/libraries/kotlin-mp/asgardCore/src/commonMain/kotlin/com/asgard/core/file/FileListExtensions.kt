package com.asgard.core.file

fun List<File>.toPathsList(): List<String> = this.map { it.absoluteNormalizedPathStr }
