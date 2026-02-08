package com.asgard.core.threading.delayedTaskScheduler

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.google.common.util.concurrent.ThreadFactoryBuilder
import com.thorg.core.testutil.TF
import io.kotest.assertions.throwables.shouldThrow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.milliseconds

class AbortableHandleImplTest :
  AsgardDescribeSpec({

    val scheduler =
      Executors.newScheduledThreadPool(
        2,
        ThreadFactoryBuilder()
          .setNameFormat("delayed-scheduler-thread-%d")
          .build(),
      )

    describe("GIVEN pending handle") {
      var handle: AbortableHandle? = null

      beforeEach {
        handle =
          AbortableHandleImpl.createAndSchedule(
            {
              println("hello world")
            },
            1000L,
            executor = scheduler,
            requestId = null,
            coroutineScope = TF.scope,
            outFactory = TF.outFactory,
          )
      }

      it("WHEN cancelled while awaiting on") {
        launch {
          delay(50)
          handle!!.abort()
        }

        shouldThrow<CancellationException> {
          handle!!.await(500.milliseconds)
        }
      }
    }
  })
