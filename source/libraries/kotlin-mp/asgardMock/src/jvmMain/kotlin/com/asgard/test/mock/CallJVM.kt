package com.asgard.test.mock

import io.mockk.Call

actual class CallAs {
  var mockkCall: Call

  constructor(mockkCall: Call) {
    this.mockkCall = mockkCall
  }
}
