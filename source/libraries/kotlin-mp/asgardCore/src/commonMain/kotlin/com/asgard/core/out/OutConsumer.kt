package com.asgard.core.out

import com.asgard.core.out.data.OutDataLine

/** Interface to consume values that are being fed to out.
 *
 *  The first use case for an implementation of this is having
 *  very basic metric collector. */
interface OutConsumer {
  suspend fun consume(outDataLine: OutDataLine)
}
