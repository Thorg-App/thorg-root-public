package com.thorg.core.orchestration.events.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class EventListenersRegistrarImplTest :
  AsgardDescribeSpec({

    lateinit var registrar: EventListenersRegistrar

    beforeEach {
      registrar = EventListenersRegistrar.standard()
    }

    describe("getListenersFor") {
      it("should return an empty list when no listeners are registered") {
        registrar.getListenersFor(EventType.FileNotification).shouldBeEmpty()
      }

      it("should return registered listeners for a specific event type") {
        val fileNotificationListener =
          TestEventListener("testListener-1", setOf(EventType.FileNotification))

        val hierarchyReadyListener =
          TestEventListener(
            "testListener-2",
            setOf(EventType.HierarchyIsReady),
          )

        runTest {
          registrar.registerDeduping(fileNotificationListener)
          registrar.registerDeduping(hierarchyReadyListener)
        }
        registrar.getListenersFor(EventType.FileNotification) shouldContainExactly listOf(fileNotificationListener)
        registrar.getListenersFor(EventType.HierarchyIsReady) shouldContainExactly listOf(hierarchyReadyListener)
      }

      it("should include listeners registered for EventType.All") {
        val allListener = TestEventListener("allListener", setOf(EventType.All))
        val hierarchyReadyListener =
          TestEventListener(
            "testListener-2",
            setOf(EventType.HierarchyIsReady),
          )

        runTest {
          registrar.registerDeduping(allListener)
          registrar.registerDeduping(hierarchyReadyListener)
        }

        registrar.getListenersFor(EventType.FileNotification) shouldContainExactly listOf(allListener)
      }
    }

    describe("unregisterAll") {
      it("should remove all registered listeners") {
        val listener = TestEventListener("testListener", setOf(EventType.FileNotification))
        runTest {
          registrar.registerDeduping(listener)
          registrar.unregisterAll()
        }
        registrar.getListenersFor(EventType.FileNotification).shouldBeEmpty()
      }
    }

    describe("registerDeduping") {
      it("should add a listener if not already registered") {
        val listener = TestEventListener("testListener", setOf(EventType.FileNotification))
        runTest { registrar.registerDeduping(listener) }
        registrar.getListenersFor(EventType.FileNotification) shouldContainExactly listOf(listener)
      }

      it("should not add duplicate listeners") {
        val listener = TestEventListener("testListener", setOf(EventType.FileNotification))
        runTest {
          registrar.registerDeduping(listener)
          registrar.registerDeduping(listener)
        }
        registrar.getListenersFor(EventType.FileNotification) shouldBe listOf(listener)
      }
    }

    describe("unregisterEventListener") {
      it("should remove a specific listener") {
        val fileNotificationListener = TestEventListener("testListener", setOf(EventType.FileNotification))
        val hierarchyReadyListener =
          TestEventListener(
            "testListener-2",
            setOf(EventType.HierarchyIsReady),
          )

        runTest {
          registrar.registerDeduping(fileNotificationListener)
          registrar.registerDeduping(hierarchyReadyListener)

          registrar.unregisterEventListener(fileNotificationListener)
        }

        registrar.getListenersFor(EventType.FileNotification).shouldBeEmpty()
        registrar.getListenersFor(EventType.HierarchyIsReady) shouldContainExactly listOf(hierarchyReadyListener)
      }
    }
  })

/** Helper class for testing event listeners */
data class TestEventListener(
  override val sourceComponentName: String,
  override val eventTypes: Set<EventType>,
  override val eventHandler: suspend (rawEvent: com.thorg.core.orchestration.events.data.Event) -> Unit = {},
) : EventListener {
  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false
}
