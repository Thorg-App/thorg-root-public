package com.asgard.core.out.impl

actual fun printlnToErrorOut(message: String) {
  System.err.println(message)
}
