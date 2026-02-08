package com.thorg.visitHistory.extensions

import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl

fun VisitationHistoryConfigImpl.Companion.defaultForTests(): VisitationHistoryConfigImpl =
  VisitationHistoryConfigImpl(
    minVisitationMillis = 3000,
    autoUnfocusTtlMillis = 180000L,
    inCloseVicinityMillis = 10000L,
  )
