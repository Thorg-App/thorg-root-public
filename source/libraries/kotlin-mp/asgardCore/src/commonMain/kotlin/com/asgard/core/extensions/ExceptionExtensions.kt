package com.asgard.core.extensions

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val

fun Throwable.toVal(description: String? = null): Val = Val(this, description = description)

fun Throwable.toMWV(message: String): MessageWithValues = MessageWithValues(message, this.toVal())
