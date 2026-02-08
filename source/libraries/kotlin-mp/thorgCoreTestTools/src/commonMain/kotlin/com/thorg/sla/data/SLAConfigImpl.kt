package com.thorg.sla.data

import com.asgard.core.exception.surface.AsgardLateSuccessSLAMissException
import kotlin.reflect.KClass
import kotlin.time.Duration

open class SLAConfigImpl(
  final override val howManyNotes: Int,
  override val howLongToWaitPerAttempt: Duration,
  override val attemptsForPostTimeoutDeemedAsFailureIfMoreThan1: Int = 3,
  /** Default max attempt of 2 gives us about P50 SLA */
  override val maxTestAttemptsWhenExceptionIsRetryable: Int = 2,
  override val retryableExceptions: List<KClass<out Throwable>> =
    listOf(
      AsgardLateSuccessSLAMissException::class,
    ),
) : SLAConfig {
  init {
    require(howManyNotes > 0) { "howManyNotes must be greater than 0" }
  }

  fun applyMultiplier(multiplier: Double): SLAConfigImpl =
    SLAConfigImpl(
      howManyNotes = this.howManyNotes,
      howLongToWaitPerAttempt = this.howLongToWaitPerAttempt * multiplier,
      attemptsForPostTimeoutDeemedAsFailureIfMoreThan1 = this.attemptsForPostTimeoutDeemedAsFailureIfMoreThan1,
      maxTestAttemptsWhenExceptionIsRetryable = this.maxTestAttemptsWhenExceptionIsRetryable,
      retryableExceptions = this.retryableExceptions,
    )
}
