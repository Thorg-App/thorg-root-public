package com.thorg.server

import io.micronaut.runtime.EmbeddedApplication
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

@MicronautTest
class ThorgServerTest {
  @Inject
  lateinit var application: EmbeddedApplication<*>

  @Test
  fun testThatMicronautApplicationIsAbleToRun() {
    Assertions.assertTrue(application.isRunning)
  }
}
