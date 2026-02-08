package com.thorg.testsetup.extensions

import com.asgard.test.mock.Mocker
import com.thorg.core.index.linkIndex.LinkIndex

fun LinkIndex.Companion.mock(relaxed: Boolean): LinkIndex = Mocker.mock(relaxed = relaxed)
