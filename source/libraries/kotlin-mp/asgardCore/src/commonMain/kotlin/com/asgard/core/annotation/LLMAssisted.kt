package com.asgard.core.annotation

import com.asgard.core.data.LLMModel

/**
 * Annotation to mark classes or functions where LLMs were heavily used to assist
 * in creation.
 *
 * Classes with this annotation had significantly more human review/involvement
 * compared to [VibedIn].
 *
 * Primary goal is to provide metadata on which LLM model(s) were used.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class LLMAssisted(
  val modelsUsed: Array<LLMModel> = [],
  val additionalInfo: String = "",
)
