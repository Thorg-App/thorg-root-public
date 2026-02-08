package com.asgard.core.extensions

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType

fun <E : Enum<E>> E.toVal(description: String? = null): Val = Val(this, ValType.ENUM, description)
