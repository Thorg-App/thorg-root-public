package com.thorg.core.shared.sample

import asgard.core.shared.annotation.OmniExport

@OmniExport
external interface HiThorgInJsMain {
  fun hiThorg(): String
}

@OmniExport
object BasicThorgObject {
  fun helloWorld(hiThorgInJsMain: HiThorgInJsMain): String =
    "Hello World from thorgCoreShared. Interface implemented outside of kotlin says: ${hiThorgInJsMain.hiThorg()}"
}
