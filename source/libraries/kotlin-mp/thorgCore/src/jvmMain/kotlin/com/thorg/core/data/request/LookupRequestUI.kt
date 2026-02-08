package com.thorg.core.data.request

import kotlinx.serialization.Serializable

/**
 * Look up request that is aligned with data that we are going to get from
 * User interface.
 * */
@Serializable
data class LookupRequestUI(
  /** Input string used by user. */
  val lookupString: String,
  val maxResultCount: Int? = null,
  /** Optional: filter the notes by update date. */
  val updateDateFilter: DateFilter? = null,
)
