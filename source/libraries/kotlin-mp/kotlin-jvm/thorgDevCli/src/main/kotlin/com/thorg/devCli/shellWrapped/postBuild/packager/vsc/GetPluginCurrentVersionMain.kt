package com.thorg.devCli.shellWrapped.postBuild.packager.vsc

import com.thorg.devCli.shellWrapped.postBuild.packager.vsc.impl.VSCodeVersionManipulator

fun main(args: Array<String>) {
  println(
    VSCodeVersionManipulator()
      .getCurrentVSThorgVersion()
      .toVersionString(),
  )
}
