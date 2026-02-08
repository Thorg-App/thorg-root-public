package com.thorg.core.context

import com.asgard.core.platform.SimplifiedOS
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.context.data.Context
import com.thorg.core.data.context.data.ContextFile
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testdata.SubmoduleMarkdownFiles
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

val TEST_DATA = SubmoduleMarkdownFiles.FOR_CONTEXT_TEST

@OptIn(ExperimentalKotest::class)
class ContextResolverUnixyIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("ContextResolverIntegTest").config(
        isIntegTestEnabled(
          SimplifiedOS.Unixy,
        ),
      ) {

        it("[ContextResolverIntegTest] - 1") {

          val noteWithContext =
            kernel
              .workspace()
              .noteIdIndex
              .getById(TEST_DATA.noteId)

          val context = noteWithContext!!.context()

          context.type shouldBe Context.Type.SELF_ONLY

          val actual =
            context.items
              .map { it as ContextFile }
              .map { it.file.path.absoluteNormalizedPathStr }

          actual shouldBe TEST_DATA.contextFiles
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(
        startWith =
          FilterNotesStartWith(
            "a.has-context",
          ),
      ),
  )
