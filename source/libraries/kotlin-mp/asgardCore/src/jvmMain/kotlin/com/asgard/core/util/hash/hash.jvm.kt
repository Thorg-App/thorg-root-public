package com.asgard.core.util.hash

import java.util.Objects

actual fun hash(vararg values: Any?): Int = Objects.hash(*values)
