package com.asgard.testTools

import com.asgard.core.util.UUIDFactory

class UUIDFactoryPredictable(
  private val uuidToReturn: String,
) : UUIDFactory {
  override fun randomUUID(): String = uuidToReturn
}

fun uuidFactoryPredictable(uuidToReturn: String): UUIDFactory = UUIDFactoryPredictable(uuidToReturn)
