package com.asgard.core.util.hash

expect fun String.toSha256(): String

fun String.toSha256WithPrefix(): String = "sha256_" + this.toSha256()
