package com.asgard.testTools.describe_spec.extensions

import com.asgard.core.out.OutFactory
import io.kotest.core.extensions.SpecExtension
import io.kotest.core.spec.Spec

/**
 * A SpecExtension that runs code after a spec's afterSpec method has completed.
 * This ensures it runs after both the parent and child class's afterSpec methods.
 *
 * This is to make sure we can run after the test's after spec method has completed.
 */
class PostAfterSpecExtension(
  private val outFactory: OutFactory,
  private val postAfterSpecAction: suspend (Spec) -> Unit,
) : SpecExtension {
  private val out = outFactory.getOutForClass(PostAfterSpecExtension::class)

  override suspend fun intercept(
    spec: Spec,
    execute: suspend (Spec) -> Unit,
  ) {
    try {
      // First, let the regular spec execution happen (including its own afterSpec)
      execute(spec)
    } finally {
      // This will run after the spec's afterSpec method has completed
      postAfterSpecAction(spec)
    }
  }
}
