package com.asgard.git.testsetup

import com.asgard.core.file.File
import com.asgard.git.internal.GitConflictResolverImplTest
import com.asgard.testTools.impl.TestReaderImpl

fun readGitRelatedTestFile(name: String): String = TestReaderImpl.readTestFile(name, GitConflictResolverImplTest::class)

fun getGitRelatedTestFile(name: String): File = TestReaderImpl.getTestFile(name, GitConflictResolverImplTest::class)
