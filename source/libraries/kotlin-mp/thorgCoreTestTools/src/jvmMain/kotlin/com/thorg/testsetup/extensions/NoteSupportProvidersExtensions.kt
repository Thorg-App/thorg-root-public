package com.thorg.testsetup.extensions

import com.asgard.test.mock.Mocker
import com.thorg.core.data.context.ContextResolver
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.index.linkIndex.LinkIndex
import com.thorg.core.index.nameIndex.NoteNameIndex

fun NoteSupportProviders.Companion.mock(relaxed: Boolean): NoteSupportProviders =
  NoteSupportProviders(
    noteNameIndex = NoteNameIndex.mock(relaxed),
    contextResolver = ContextResolver.mock(relaxed),
    linkIndex = LinkIndex.mock(relaxed),
    visitHistoryCacheReader = Mocker.mock(relaxed = relaxed),
  )

fun NoteSupportProvidersWithoutNameIndex.Companion.mock(relaxed: Boolean): NoteSupportProvidersWithoutNameIndex =
  NoteSupportProvidersWithoutNameIndex(
    contextResolver = ContextResolver.mock(relaxed),
    linkIndex = LinkIndex.mock(relaxed),
    visitHistoryCacheReader = Mocker.mock(relaxed = relaxed),
  )
