package com.thorg.core.data.request

val DateFilter.Companion.SINCE_YESTERDAY: DateFilter
  get() = DateFilter(predefined = PredefinedTimeFilter.SINCE_YESTERDAY)
