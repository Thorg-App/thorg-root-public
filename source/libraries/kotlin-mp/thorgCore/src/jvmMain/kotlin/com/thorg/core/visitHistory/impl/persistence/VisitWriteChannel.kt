package com.thorg.core.visitHistory.impl.persistence

import com.asgard.core.out.OutFactory
import com.asgard.core.threading.channels.AwaitableChannelImpl
import com.thorg.core.visitHistory.data.VisitPairWriteRequest

/**
 * [com.asgard.core.threading.channels.AwaitableChannel] for writing visit pairs.
 *
 * This class is added for easier navigation of usages.
 *
 * Putting pairs onto this channel schedules them to be attempted
 * to be actually written to corresponding
 * [Visit history File](thorg://notes/uxidmwluyccup7we4z4aip2).
 * */
class VisitWriteChannel(
  outFactory: OutFactory,
) : AwaitableChannelImpl<VisitPairWriteRequest>(outFactory)

interface EnqueuerToVisitWriteChannel {
  suspend fun enqueueForWrite(request: VisitPairWriteRequest)
}

class RealWriteChannel(
  val channel: VisitWriteChannel,
) : EnqueuerToVisitWriteChannel {
  override suspend fun enqueueForWrite(request: VisitPairWriteRequest) {
    channel.enqueueEventOntoChannel(request)
  }
}
