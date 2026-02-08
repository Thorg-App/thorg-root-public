package com.asgard.core.serialization

import com.asgard.core.data.value.Val

interface ValConvertible {
  fun toVal(): Val
}
