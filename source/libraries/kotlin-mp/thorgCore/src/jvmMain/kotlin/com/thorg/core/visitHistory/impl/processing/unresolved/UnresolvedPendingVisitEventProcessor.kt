package com.thorg.core.visitHistory.impl.processing.unresolved

import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.threading.awaitable.Awaitable
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent

/**
 * Comes prior to [com.thorg.core.visitHistory.impl.processing.resolved.ResolvedPendingVisitEventProcessor], this scheduler will get events
 * that may not even be notes yet, as it will work on [UnresolvedPendingVisitEvent] level
 * that works at file path level and not yet note id level. */
interface UnresolvedPendingVisitEventProcessor :
  Awaitable,
  AsgardCloseable {
  suspend fun enqueue(unresolvedPendingVisitEvent: UnresolvedPendingVisitEvent)

  suspend fun enableConsumption()
}
