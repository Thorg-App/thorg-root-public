package com.thorg.devCli.shellWrapped.dogAndPony.circus

fun main(args: Array<String>) {
  println("Welcome to the Dog and Pony Circus Show!")
  if (args.isNotEmpty()) {
    println("Today's special acts: ${args.joinToString(", ")}")
  }
}
