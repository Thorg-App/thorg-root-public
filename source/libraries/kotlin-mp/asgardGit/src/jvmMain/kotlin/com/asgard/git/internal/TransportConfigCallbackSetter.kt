package com.asgard.git.internal

import org.eclipse.jgit.api.TransportCommand
import org.eclipse.jgit.api.TransportConfigCallback

interface TransportConfigCallbackSetter {
  fun setTransportConfigCallback(transportCommand: TransportCommand<*, *>)
}

class TransportConfigCallbackSetterImpl(
  private val transportConfigCallback: TransportConfigCallback,
) : TransportConfigCallbackSetter {
  override fun setTransportConfigCallback(transportCommand: TransportCommand<*, *>) {
    transportCommand.setTransportConfigCallback(transportConfigCallback)
  }
}

class NoOpTransportConfigCallbackSetter : TransportConfigCallbackSetter {
  override fun setTransportConfigCallback(transportCommand: TransportCommand<*, *>) {
    // No-op
  }
}
