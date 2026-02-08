package com.thorg.sla.data

import com.asgard.testTools.describe_spec.RetryableTestConfig
import kotlin.reflect.KClass
import kotlin.time.Duration

interface SLAConfig {
  val howManyNotes: Int

  /**
   * Maximum attempts for the waiting period.
   *
   * Note if it's not the 1st attempt, **then exception will be thrown**.
   *
   * Look at [[ThorgKernelForTests.executeAndWaitForAwaitingListener]] to understand this field.
   * In short this is when we wait longer than our SLA waiting period to see if we are able
   * to get to the desired state.
   * */
  val attemptsForPostTimeoutDeemedAsFailureIfMoreThan1: Int

  /**
   * Max attempts.
   *
   * Example 2, means 1 attempt + 1 retry.
   *
   * Note retry (going past attempt #1) will only happen if
   * 1. We have attempts left
   * 2. Attempts failed due to exception-of [[retryableExceptions]] type. */
  val maxTestAttemptsWhenExceptionIsRetryable: Int

  val retryableExceptions: List<KClass<out Throwable>>

  val howLongToWaitPerAttempt: Duration
}

fun SLAConfig.toRetryableTestConfig() =
  RetryableTestConfig(
    maxTestAttemptCount = maxTestAttemptsWhenExceptionIsRetryable,
    retryableExceptions = retryableExceptions,
  )
