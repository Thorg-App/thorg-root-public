package com.asgard.core.platform

/** Eager singleton. */
private val pidGetterInstance: PIDGetter = PIDGetterJVM()

actual fun pidGetter(): PIDGetter = pidGetterInstance
