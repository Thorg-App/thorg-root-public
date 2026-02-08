package com.thorg.devCli.shellWrapped

fun main(args: Array<String>) {
  println("Hi Thorg!")
  if (args.isNotEmpty()) {
    println("You provided the following arguments: ${args.joinToString(", ")}")
  }
}
