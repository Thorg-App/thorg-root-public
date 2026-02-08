package com.asgard.test.mock

import io.mockk.CapturingSlot

actual class CapturingSlotAs<T : Any> {
  var slot: CapturingSlot<T>

  actual val captured: T
    get() = slot.captured

  constructor(slot: CapturingSlot<T>) {
    this.slot = slot
  }
}
