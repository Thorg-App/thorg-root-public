package com.asgard.core.annotation

import com.asgard.core.data.LLMModel

/**
 * Annotation to put on classes/functions that have had large assistance
 * from LLM during creation.
 *
 * Classes with this annotation had much more human review/involvement than [VibedIn].
 *
 * One of the main goals of this is to provide additional metadata of which LLM
 * model was used.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class VibedIn(
  val primaryModelUsed: LLMModel = LLMModel.Unknown,
  val additionalInfo: String = "",
  val specUsed: String = "", // e.g. "thorg://notes/..."
)
