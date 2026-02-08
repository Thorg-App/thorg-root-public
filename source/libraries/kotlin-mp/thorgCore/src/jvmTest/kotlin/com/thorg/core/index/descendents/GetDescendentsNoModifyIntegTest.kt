package com.thorg.core.index.descendents

import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.graph.traverserL1.data.DescendentsRequest
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.equals.shouldBeEqual

@OptIn(ExperimentalKotest::class)
class GetDescendentsNoModifyIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("GetDescendentsIntegTest").config(isIntegTestEnabled()) {
        it("a.descendent-test-hierarchy.simple") {
          // a.descendent-test-hierarchy.simple / t7zq2w02120jlnpuiuovcug
          assertDescendentsAreAsExpected(DescendentsRequest("t7zq2w02120jlnpuiuovcug"))
        }

        it("a.descendent-test-hierarchy.with-stubs") {
          // a.descendent-test-hierarchy.with-stubs / yo19upabtrcci4g2jqxgcac
          assertDescendentsAreAsExpected(
            DescendentsRequest(
              "yo19upabtrcci4g2jqxgcac",
              includeStubs = true,
            ),
          )
        }

        it("a.descendent-test-hierarchy.with-stubs & with self") {
          // a.descendent-test-hierarchy.with-stubs / yo19upabtrcci4g2jqxgcac
          val request =
            DescendentsRequest(
              "yo19upabtrcci4g2jqxgcac",
              includeStubs = true,
              includeSelf = true,
            )

          val expectedNamesSorted =
            listOf(
              listOf("a.descendent-test-hierarchy.with-stubs"),
              getExpectedDescendentNames(request.startingNoteId),
            ).flatten()

          val descendents = getActualDescendents(request)

          descendents.descendentsDFS.map { it.noteNameLowercase } shouldBeEqual expectedNamesSorted
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(
        FilterNotesStartWith("a.descendent-test-hierarchy"),
      ),
  )

private suspend fun ThorgKernelDescribeSpec.assertDescendentsAreAsExpected(request: DescendentsRequest) {
  val expectedNamesSorted = getExpectedDescendentNames(request.startingNoteId)
  val descendents = getActualDescendents(request)
  descendents.descendentsDFS.map { it.noteNameLowercase } shouldBeEqual expectedNamesSorted
}

private suspend fun ThorgKernelDescribeSpec.getActualDescendents(descendentsRequest: DescendentsRequest) =
  kernel.workspace().traverser().descendents(
    descendentsRequest,
  )

private suspend fun ThorgKernelDescribeSpec.getExpectedDescendentNames(rootHierarchyNoteId: String) =
  getYamlListFromFrontmatter(rootHierarchyNoteId, "expected_descendents_names")

private suspend fun ThorgKernelDescribeSpec.getYamlListFromFrontmatter(
  noteId: String,
  frontmatterKey: String,
): List<String> {
  val note =
    kernel
      .workspace()
      .noteIdIndex
      .getById(noteId)

  val map = note!!.frontMatter.data.value

  val expectedNamesYaml = map.get(InternalYamlLiteral(frontmatterKey))

  if (expectedNamesYaml == null) {
    throw IllegalStateException("key=[$frontmatterKey]  not found in noteId=[$noteId] YAML")
  }

  val names =
    (expectedNamesYaml as InternalYamlList)
      .value
      .map {
        (it as InternalYamlLiteral).value
      }
  return names
}
