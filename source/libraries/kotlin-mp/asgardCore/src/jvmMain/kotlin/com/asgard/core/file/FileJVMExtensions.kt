package com.asgard.core.file

/** Extension for [[File]] class that are particular to JVM land.
 *
 *  The use case is more around quick testing/benchmarking etc. Where
 *  we want to move fast and write code that might not even survive to
 *  the time we are going into cross-platform land.
 *
 *  For longer term code we should not use such extensions. And use
 *  our common interfaces instead.
 *  */
import java.io.File as JavaFile

fun File.toJavaFile(): JavaFile = JavaFile(this.absoluteNormalizedPathStr)
