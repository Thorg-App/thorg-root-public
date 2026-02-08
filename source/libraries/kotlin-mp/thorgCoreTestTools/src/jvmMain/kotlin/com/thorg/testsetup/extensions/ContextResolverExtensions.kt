package com.thorg.testsetup.extensions

import com.asgard.test.mock.Mocker
import com.thorg.core.data.context.ContextResolver

fun ContextResolver.Companion.mock(relaxed: Boolean): ContextResolver = Mocker.mock(relaxed = relaxed)
