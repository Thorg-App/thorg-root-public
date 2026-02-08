package com.thorg.testsetup.describe_spec

import com.asgard.core.threading.awaitable.Awaitable
import com.thorg.core.orchestration.events.EventListener

interface AwaitingEventListener :
  Awaitable,
  EventListener
