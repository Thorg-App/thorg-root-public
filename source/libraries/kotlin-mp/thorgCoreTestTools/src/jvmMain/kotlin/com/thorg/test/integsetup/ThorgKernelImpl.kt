package com.thorg.test.integsetup

import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.InstantiationErrorEvent
import com.thorg.core.orchestration.events.toInstantiationErrorEvent

abstract class TestEventListener : EventListener {
  override val sourceComponentName: String
    get() = "test"

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false
}

class LookupReadyEventListener : TestEventListener() {
  var isLookupReadyEventReceived: Boolean = false

  override val eventTypes: Set<EventType>
    get() = setOf(EventType.LookupReady)
  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = { isLookupReadyEventReceived = true }
}

class InstantiationErrorEventListener : TestEventListener() {
  var isInstantiationErrorEventReceived: Boolean = false
  var event: InstantiationErrorEvent? = null

  override val eventTypes: Set<EventType>
    get() = setOf(EventType.InstantiationError)
  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = { rawEvent ->
      isInstantiationErrorEventReceived = true

      this.event = rawEvent.toInstantiationErrorEvent()
    }
}

val privateKeyPathProvider = sshKeyPathFactory.createSSHKeyPathProvider()

@Deprecated("Use [ThorgKernelDescribeSpec](thorg://notes/w376855p6ykism67pdj34cm) instead.")
class KernelInstanceHolderForTest {
  companion object {
    var thorgKernel: ThorgKernel? = null

    suspend fun close() {
      thorgKernel?.close()

      thorgKernel = null
    }

    private fun throwIfAlreadyExists() {
      if (thorgKernel != null) {
        throw IllegalStateException("Kernel already exists")
      }
    }

    fun registerThrowIfNonClosedExists(thorgKernel: ThorgKernel) {
      throwIfAlreadyExists()

      Companion.thorgKernel = thorgKernel
    }
  }
}
