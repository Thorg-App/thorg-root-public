package com.thorg.core.visitHistory.impl.processing.unresolved.impl

import com.asgard.core.out.OutFactory
import com.asgard.core.threading.channels.AwaitableChannelImpl
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent

class UnresolvedVisitChannel(
  outFactory: OutFactory,
) : AwaitableChannelImpl<UnresolvedPendingVisitEvent>(outFactory)
