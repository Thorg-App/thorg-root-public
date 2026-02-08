package com.asgard.core.platform

import com.asgard.core.platform.impl.JavaRetrievedOSName

private var cachedSimplifiedOS: SimplifiedOS? = null

actual fun getSimplifiedOS(): SimplifiedOS {
  if (cachedSimplifiedOS == null) {
    cachedSimplifiedOS = JavaRetrievedOSName.get().toSimplifiedOS()
  }

  return cachedSimplifiedOS!!
}
