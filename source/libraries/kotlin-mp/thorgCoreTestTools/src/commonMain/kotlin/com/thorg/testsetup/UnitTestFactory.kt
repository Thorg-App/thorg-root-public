package com.thorg.testsetup

import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import com.asgard.core.platform.AppRuntime
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.git.internal.GitConflictingFileParser
import com.asgard.git.internal.ThorgTestKeyProvider
import com.asgard.ssh.IHavePrivateKeyContent
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor

class UnitTestFactory {
  companion object {
    fun yamlMapper(): YamlMapper =
      com.asgard.core.serialization.yaml
        .yamlMapper()

    fun markdownFrontMatterSeparator(): FrontMatterProcessor = FrontMatterProcessor(yamlMapper())

    fun gitConflictingFilerParser(): GitConflictingFileParser = GitConflictingFileParser()

    fun outFactory(): OutFactory = TestOutManagerStatic.testOutFactory

    fun markdownFrontMatterSeparatorRejoiner(): FrontMatterProcessor = FrontMatterProcessor(yamlMapper())

    fun appRuntime(): AppRuntime = AppRuntime.JVM_NON_MOBILE

    fun privateKeyContentHolder(): IHavePrivateKeyContent {
      // I haven't given much thought of what should be the key provider in the unit
      // tests, for now thorg test key provider seems to make sense.
      return ThorgTestKeyProvider()
    }
  }
}
