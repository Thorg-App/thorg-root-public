package com.asgard.core.util.preconditions

fun onlyOneIsNotNull(
  nullable1: Any?,
  nullable2: Any?,
): Boolean = (nullable1 != null) xor (nullable2 != null)
