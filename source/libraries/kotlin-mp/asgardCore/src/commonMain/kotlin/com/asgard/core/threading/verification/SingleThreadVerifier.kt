package com.asgard.core.threading.verification

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import kotlinx.atomicfu.atomic
import kotlin.reflect.KClass

/**
 * This class exists as a sanity check to make sure the calling code is
 * actually running on a single thread.
 *
 * When this class is used it must be used with try/finally to ensure
 * that the exit() method is called even if an exception is thrown.
 * */
interface SingleThreadVerifier {
  suspend fun entry()

  fun exit()

  companion object {
    fun standard(
      outFactory: OutFactory,
      classHoldingVerifier: KClass<*>,
    ): SingleThreadVerifier =
      if (AsgardEnvironment.buildType.isNonRelease) {
        ThrowingSingleThreadVerifier(classHoldingVerifier)
      } else {
        WarningSingleThreadVerifier(
          out = outFactory.getOutForClass(WarningSingleThreadVerifier::class),
          classHoldingVerifier = classHoldingVerifier,
        )
      }
  }
}

abstract class BaseSingleThreadVerifier(
  private val onCountViolation: suspend (numberOfEntries: Int) -> Unit,
) : SingleThreadVerifier {
  private val counter = atomic(0L)

  override suspend fun entry() {
    val currentCount = counter.incrementAndGet()
    if (currentCount > 1) {
      onCountViolation(currentCount.toInt())
    }
  }

  override fun exit() {
    counter.decrementAndGet()
  }
}

class ThrowingSingleThreadVerifier(
  classHoldingVerifier: KClass<*>,
) : BaseSingleThreadVerifier(
    onCountViolation = { numberOfEntries ->
      throw AsgardIllegalStateException(buildMessage(numberOfEntries, classHoldingVerifier))
    },
  )

class WarningSingleThreadVerifier(
  out: Out,
  classHoldingVerifier: KClass<*>,
) : BaseSingleThreadVerifier(
    onCountViolation = { numberOfEntries ->
      out.warn(buildMessage(numberOfEntries, classHoldingVerifier))
    },
  )

private fun buildMessage(
  numberOfEntries: Int,
  classHoldingVerifier: KClass<*>,
) = MessageWithValues(
  "SingleThreadVerifier was called more than once. " +
    "This is a potential threading issue. Number of calls to entry() without exit(): [$numberOfEntries] from class=[$classHoldingVerifier]",
  Val(classHoldingVerifier, ValType.CLASS),
  Val(numberOfEntries, ValType.COUNT, "Number of calls to entry() without exit()"),
)
