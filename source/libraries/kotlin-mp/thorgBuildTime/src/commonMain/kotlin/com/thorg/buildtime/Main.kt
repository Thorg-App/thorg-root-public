package com.thorg.buildtime

import com.thorg.buildtime.event.impl.EventSyncTS

class Main {
  companion object {
    @JvmStatic
    fun main(args: Array<String>) {
      EventSyncTS().syncEventsToTS()
    }
  }
}
