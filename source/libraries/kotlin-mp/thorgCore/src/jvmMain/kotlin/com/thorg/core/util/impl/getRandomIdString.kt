package com.thorg.core.util.impl

import com.thorg.core.Constants

fun getRandomAlphaNumericIdString(
  prefix: String = "",
  length: Int = Constants.ID.ALPHA_NUMERIC_ID_DEFAULT_LENGTH,
): String =
  prefix +
    getRandomIdString(
      length = length,
      allowedChars = Constants.ID.ALPHA_NUMERIC_CHARS,
    )

fun getRandomIdString(
  length: Int,
  allowedChars: List<Char>,
): String =
  (1..length)
    .map { allowedChars.random() }
    .joinToString("")
