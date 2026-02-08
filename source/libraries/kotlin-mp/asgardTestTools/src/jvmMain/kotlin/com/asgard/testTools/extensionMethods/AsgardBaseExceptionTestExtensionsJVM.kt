package com.asgard.testTools.extensionMethods

import com.asgard.core.exception.base.AsgardBaseException
import java.io.PrintWriter
import java.io.StringWriter
import java.lang.StringBuilder

/** FILE documentation:
 *  These JVM specific extension methods are not in common just to move faster for now
 *  (to be able to use JVM only classes to create quicker test related methods). */

/**
 * We have to be more careful with toString in production code due to user data
 * value sensitivity in values. In tests though it's nice to print out the
 * exception with values.
 *  */
fun AsgardBaseException.toStringInTests(): String {
  val builder = StringBuilder()

  builder.append("${this.message}\n")

  builder.append("Values:\n")
  this.values.forEach {
    builder.append("${it.valType}: ${it.value}\n")
  }

  builder.append("Stack trace:\n")
  builder.append(getStackTraceAsString(this))

  return builder.toString()
}

fun getStackTraceAsString(exception: Throwable): String {
  val sw = StringWriter()
  val pw = PrintWriter(sw)
  exception.printStackTrace(pw)
  return sw.toString() // stack trace as a string
}
