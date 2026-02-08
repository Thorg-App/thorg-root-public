package com.asgard.core.data.value

fun Collection<Val>.hasType(valType: ValType): Boolean = this.any { it.valType == valType }
