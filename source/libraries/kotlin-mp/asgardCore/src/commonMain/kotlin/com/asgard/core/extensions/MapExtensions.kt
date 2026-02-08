package com.asgard.core.extensions

fun <K, V> Map<K, V>.doesNotContainKey(key: K): Boolean = !this.containsKey(key)
