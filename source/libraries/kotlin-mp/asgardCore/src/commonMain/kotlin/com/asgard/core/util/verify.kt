package com.asgard.core.util

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.surface.AsgardVerifyException
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

/**
 * Alike Guava's Verify but in common Kotlin code. As well as with utilization of [[MessageWithValues]]
 * to keep data sensitivity in mind. And using lazy message evaluation so that the string formatting
 * is not invoked unless there is verification failure.*/
@OptIn(ExperimentalContracts::class)
fun verify(
  condition: Boolean,
  lazyMessage: () -> MessageWithValues,
) {
  contract {
    returns() implies condition
  }

  if (!condition) {
    throw AsgardVerifyException(lazyMessage())
  }
}

@OptIn(ExperimentalContracts::class)
fun verifyWithFailMsg(
  condition: Boolean,
  lazyMessage: () -> String,
) {
  contract {
    returns() implies condition
  }

  if (!condition) {
    throw AsgardVerifyException(lazyMessage())
  }
}

/**
 * This method evaluates the given conditions when the build type is not release.
 *
 * In release build these evaluations are skipped.
 *
 * Use case: add checks without the concern of performance degradation in
 * release builds. And without having to write extra if statements in application
 * code checking the release build.
 * */
fun verifyInNonRelease(
  lazyCondition: () -> Boolean,
  lazyMessage: () -> MessageWithValues,
) {
  if (AsgardEnvironment.buildType.isNonRelease) {
    verify(lazyCondition(), lazyMessage)
  }
}

fun verifyInNonReleaseIsLowercase(expectedLowercase: String) {
  if (AsgardEnvironment.buildType.isNonRelease) {
    verify(
      expectedLowercase == expectedLowercase.lowercase(),
      lazyMessage = {
        MessageWithValues("Expected string=[$expectedLowercase] to be lowercase.")
      },
    )
  }
}

/** Use this when you just have a simple string that you want to verify without values.
 *
 *  If you have values use more advanced approaches such as [[verify]] with
 *  `lazyMessage: () -> MessageWithValues`*/
@OptIn(ExperimentalContracts::class)
fun verify(
  condition: Boolean,
  simpleMessageWithoutValues: String,
) {
  contract {
    returns() implies condition
  }

  if (!condition) {
    throw AsgardVerifyException(MessageWithValues(simpleMessageWithoutValues))
  }
}

/**
 *  While we are prototyping etc. This is ok to use.
 *
 *  However, for long term code we would rather always use
 *  ```
 *  verify(condition: Boolean, lazyMessage: () -> MessageWithValues)
 *  ```
 *
 *  Method as that method leads us to correctly classify values
 *  rather than embedding values into string.
 *  */
@OptIn(ExperimentalContracts::class)
fun verifyTmp(
  condition: Boolean,
  lazyMessage: () -> String,
) {
  contract {
    returns() implies condition
  }

  if (!condition) {
    throw AsgardVerifyException(MessageWithValues(lazyMessage()))
  }
}

fun <T : Comparable<T>> verifyLessThanOrEqual(
  value1: T,
  value2: T,
  lazyMessage: (() -> String)? = null,
) {
  if (value1 > value2) {
    val message =
      lazyMessage?.invoke()
        ?: "First value=[$value1] must be less than or equal to second value=[$value2]."

    throw AsgardVerifyException(
      MessageWithValues("$message: $value1 must be <= $value2"),
    )
  }
}

fun <T : Comparable<T>> verifyGreaterThanOrEqual(
  value1: T,
  value2: T,
  lazyMessage: (() -> String)? = null,
) {
  if (value1 < value2) {
    val message =
      lazyMessage?.invoke()
        ?: "First value=[$value1] must be greater than or equal to second value=[$value2]."

    throw AsgardVerifyException(
      MessageWithValues("$message: $value1 must be >= $value2"),
    )
  }
}
