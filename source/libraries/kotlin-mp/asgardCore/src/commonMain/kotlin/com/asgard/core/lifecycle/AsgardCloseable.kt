package com.asgard.core.lifecycle

/**
 * kotlin.AutoCloseable does not have 'suspend close' hence creating this interface.
 *
 * Look at [[com.asgard.core.lifecycle.impl.CloseUtil]] for help to close
 * implementation of this interface.
 *
 * See [AsgardCloseable.use] extension method for 'use' kotlin-mp implementation.
 *  */
interface AsgardCloseable {
  /** Shutdown/closing command. Meant to clean up any resources upon closing. */
  suspend fun close()
}
