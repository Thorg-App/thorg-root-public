@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core

import com.asgard.core.CommonMetadata
import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.MainStartTimeMark
import com.thorg.core.data.extensions.names
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.search
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.sandboxThorg.TypeOfWorkspaceDirForDemo
import com.thorg.core.sandboxThorg.getKernelForSandbox
import com.thorg.core.sandboxThorg.impl.getOutFactoryForDemo
import kotlinx.coroutines.launch

private class ThorgCoreMainDemo

@AnchorPoint("anchor_point.IikUONo0GU2YPKHnK0QJ3rgM")
suspend fun main(args: Array<String>) {
  val mainStartTimeMark = MainStartTimeMark.standard()
  CommonMetadata.appStartTime

  val outFactory = getOutFactoryForDemo(LogLevel.DEBUG)

  val kernel =
    getKernelForSandbox(
      mainStartTimeMark,
      TypeOfWorkspaceDirForDemo.YourOwnWorkspace,
      outFactory,
      listOf(
        DemoEventListener(outFactory),
      ),
    )
  val out = kernel.outFactory.getOutForClass(ThorgCoreMainDemo::class)

  // From: /light-boned.gym.md
  val reply =
    kernel.search(SimpleSearchRequestUI("Turtle would cost"))

  out.info("Search reply: ${reply.noteBundle.asNotes().names()}")

  println("--------------------------------------------------------------------------------")
  kernel.internalObjects().topCoroutineScope.launch {
    out.info("I am going to throw an exception")
    throw RuntimeException("This is a test exception from ThorgCoreMainDemo")
  }

  kernel.close()
}

class DemoEventListener(
  outFactory: OutFactory,
) : EventListener {
  override val sourceComponentName: String = "DemoEventListener"
  override val eventTypes: Set<EventType> =
    setOf(
      EventType.DirectoriesAreNowBeingMonitored,
    )
  private val out = outFactory.getOutForClass(DemoEventListener::class)

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = {
      out.info("Received event in DemoEventListener", Val(it, ValType.EVENT))
    }
}
