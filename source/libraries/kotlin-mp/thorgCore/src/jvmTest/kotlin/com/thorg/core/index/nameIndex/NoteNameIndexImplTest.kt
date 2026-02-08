package com.thorg.core.index.nameIndex

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.LogLevel
import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.DontAutoVerify
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.extensionMethods.assertContain
import com.thorg.core.data.core.Note
import com.thorg.core.data.extensions.filePathsSorted
import com.thorg.core.index.NoteTestUtil.Companion.convertNoteNamesToMockNotes
import com.thorg.core.index.nameIndex.NoteStateUpdateDefinition.Companion.testNoteUpdateStateDefinition
import com.thorg.core.index.nameIndex.impl.LowercaseNameToNoteList
import com.thorg.core.index.nameIndex.impl.NameToNoteListMapImpl
import com.thorg.core.index.nameIndex.impl.NoteNameIndexImpl
import com.thorg.testsetup.NoteMocker
import com.thorg.testsetup.UnitTestFactory

class NoteNameIndexImplTest :
  AsgardDescribeSpec(
    {
      val testCases: List<NoteStateUpdateDefinition> =
        TestCases
          .allTestCases()
          .filter { it.expectedness.isExpected }

      describe("updateNoteNameIndex") {
        testCases.forEach { definition ->
          it(definition.description) {
            testNoteUpdateStateDefinition(definition)
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR),
      ),
  )

/** Checks un-expected cases that are expected to log issue level of LogLevels. */
class NoteNameIndexImplUnexpectedCasesTest :
  AsgardDescribeSpec(
    {
      val testCases: List<NoteStateUpdateDefinition> =
        TestCases
          .allTestCases()
          .filter { !it.expectedness.isExpected }

      val asgardDescribeSpec = this
      describe("updateNoteNameIndex") {
        testCases.forEach { definition ->
          it(definition.description) {
            testNoteUpdateStateDefinition(definition)

            assertOutLinesHaveUnexpectedMessage(definition, asgardDescribeSpec)
          }
        }
      }
    },
    AsgardDescribeSpecConfig(
      afterTestLogLevelVerifyConfig = DontAutoVerify,
    ),
  )

private suspend fun assertOutLinesHaveUnexpectedMessage(
  definition: NoteStateUpdateDefinition,
  asgardDescribeSpec: AsgardDescribeSpec,
) {
  asgardDescribeSpec.getOutLines().assertContain(
    (definition.expectedness as Expectedness.Unexpected).stringToFindInLogs,
  )
}

/**
 * By convention, At the test start we assume that any note name (just the substring after the last ".")
 * starting with "s" is a stub, and any other letter is a real note. For example, "a1.s2.s3" is a stub,
 * "a1" is real, and "a1.s2.s3.a4" is real. This logic is enforced above in [NoteTestUtil.Companion.convertNoteNamesToMockNotes]. Note: there will be, test cases where a note starts as real note
 * like ["a1", "a1.a2"] but then ["a1"] is deleted and "a1" is expected to become a stub at the
 * end of the test.
 */
private class TestCases {
  companion object {
    fun allTestCases(): List<NoteStateUpdateDefinition> =
      listOf(
        deletionTestCases(),
        additionTestCases(),
        uncategorizedTestCases(),
      ).flatten()

    /** [NoteNameIndex Deletion/Depopulation](thorg://notes/z2pwjyl6cqz8grkgbx6pfnp) */
    private fun deletionTestCases(): List<NoteStateUpdateDefinition> =
      listOf(
        NoteStateUpdateDefinition(
          "If a note is deleted which does not exist in the index, nothing breaks",
          initialNotes = listOf("a1"),
          notesToDelete = listOf("a2"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1")))),
              NameToNoteListMapImpl(),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If a note is deleted with no shared name in other " +
            "vaults, that entry is deleted from the note name index",
          initialNotes = listOf("a1"),
          notesToDelete = listOf("a1"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(),
              NameToNoteListMapImpl(),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If a deleted note shares a name with another vault, " +
            "that entry is not deleted from the index",
          initialNotes = listOf("a1", "a1", "a1.a2"),
          notesToDelete = listOf("a1"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
                LowercaseNameToNoteList("a1.a2", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If note deleted that has a note named alike it but with different letter casing",
          initialNotes = listOf("a1", "a1.a2", "a1.A2"),
          notesToDelete = listOf("a1.a2"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
                LowercaseNameToNoteList("a1.a2", convertNoteNamesToMockNotes(listOf("a1.A2"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1.A2"))),
              ),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If a note is deleted with no shared name in other vaults, " +
            "that entry is deleted from the children index",
          initialNotes = listOf("a1", "a1.a2"),
          notesToDelete = listOf("a1.a2"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
              ),
              NameToNoteListMapImpl(),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "if a deleted note shares a note name, the child index is not deleted",
          initialNotes = listOf("a1", "a1.a2", "a1.a2"),
          notesToDelete = listOf("a1.a2"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
                LowercaseNameToNoteList("a1.a2", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If a note was deleted which was an only child, and the parent was a stub, the stub is deleted",
          initialNotes = listOf("s1", "s1.a2"),
          notesToDelete = listOf("s1.a2"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(),
              NameToNoteListMapImpl(),
              mutableSetOf(),
            ),
        ),
        NoteStateUpdateDefinition(
          "In the case of multiple useless stubs above the deleted note, " +
            "all useless stubs are deleted until hitting a real note",
          initialNotes = listOf("a0.a1", "a0.a1.s2.s3.a4"),
          notesToDelete = listOf("a0.a1.s2.s3.a4"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList.mockToSingleNoteList("a0"),
                LowercaseNameToNoteList.mockToSingleNoteList("a0.a1"),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList.mockToNoteList("a0", listOf("a0.a1")),
              ),
              mutableSetOf(
                NoteMocker.mockNoteWithName("a0", isStub = true),
              ),
            ),
        ),
        NoteStateUpdateDefinition(
          "If deleted note has a stub that has other stub then no stubs are deleted." +
            " Visualization at [deletion eg#3](thorg://notes/rjyahrquli0108ru2mcct5c)",
          initialNotes = listOf("a1", "a1.s2.s3.a4", "a1.s2.s3.sb4.a5"),
          notesToDelete = listOf("a1.s2.s3.a4"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList.mockToSingleNoteList("a1"),
                LowercaseNameToNoteList.mockToSingleNoteList("a1.s2"),
                LowercaseNameToNoteList.mockToSingleNoteList("a1.s2.s3"),
                LowercaseNameToNoteList.mockToSingleNoteList("a1.s2.s3.sb4"),
                LowercaseNameToNoteList.mockToSingleNoteList("a1.s2.s3.sb4.a5"),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList.mockToNoteList("a1", listOf("a1.s2")),
                LowercaseNameToNoteList.mockToNoteList("a1.s2", listOf("a1.s2.s3")),
                LowercaseNameToNoteList.mockToNoteList("a1.s2.s3", listOf("a1.s2.s3.sb4")),
                LowercaseNameToNoteList.mockToNoteList("a1.s2.s3.sb4", listOf("a1.s2.s3.sb4.a5")),
              ),
              mutableSetOf(
                NoteMocker.mockNoteWithName("a1.s2", isStub = true),
                NoteMocker.mockNoteWithName("a1.s2.s3", isStub = true),
                NoteMocker.mockNoteWithName("a1.s2.s3.sb4", isStub = true),
              ),
            ),
        ),
        NoteStateUpdateDefinition(
          "When real note with children gets deleted a stub is created " +
            "in its place to point to the previous children notes.",
          initialNotes = listOf("a1", "a1.s2.a3"),
          notesToDelete = listOf("a1"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              directIndex =
                NameToNoteListMapImpl(
                  LowercaseNameToNoteList.mockToSingleNoteList("a1"),
                  LowercaseNameToNoteList.mockToSingleNoteList("a1.s2"),
                  LowercaseNameToNoteList.mockToSingleNoteList("a1.s2.a3"),
                ),
              childrenIndex =
                NameToNoteListMapImpl(
                  LowercaseNameToNoteList.mockToNoteList("a1", listOf("a1.s2")),
                  LowercaseNameToNoteList.mockToNoteList("a1.s2", listOf("a1.s2.a3")),
                ),
              setOf(
                NoteMocker.mockNoteWithName("a1", isStub = true),
                NoteMocker.mockNoteWithName("a1.s2", isStub = true),
              ),
            ),
        ),
        NoteStateUpdateDefinition(
          "When real note ancestor are deleted but leaf remains then " +
            "stubs are put in ancestors places.",
          initialNotes = listOf("a1", "a1.a2", "a1.a2.a3"),
          notesToDelete = listOf("a1", "a1.a2"),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              directIndex =
                NameToNoteListMapImpl(
                  LowercaseNameToNoteList.mockToSingleNoteList("a1"),
                  LowercaseNameToNoteList.mockToSingleNoteList("a1.a2"),
                  LowercaseNameToNoteList.mockToSingleNoteList("a1.a2.a3"),
                ),
              childrenIndex =
                NameToNoteListMapImpl(
                  LowercaseNameToNoteList.mockToNoteList("a1", listOf("a1.a2")),
                  LowercaseNameToNoteList.mockToNoteList("a1.a2", listOf("a1.a2.a3")),
                ),
              setOf(
                NoteMocker.mockNoteWithName("a1", isStub = true),
                NoteMocker.mockNoteWithName("a1.a2", isStub = true),
              ),
            ),
        ),
      )

    private fun additionTestCases(): List<NoteStateUpdateDefinition> =
      listOf(
        /** This test helped to show issue of stubs having duplicate registration in children index.  */
        NoteStateUpdateDefinition(
          "If one note with multiple stub ancestors is added.",
          initialNotes = listOf("s1.s2.a3"),
          notesToDelete = listOf(),
          notesToAdd = listOf(),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("s1.s2.a3", convertNoteNamesToMockNotes(listOf("s1.s2.a3"))),
                LowercaseNameToNoteList("s1.s2", convertNoteNamesToMockNotes(listOf("s1.s2"))),
                LowercaseNameToNoteList("s1", convertNoteNamesToMockNotes(listOf("s1"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("s1", convertNoteNamesToMockNotes(listOf("s1.s2"))),
                LowercaseNameToNoteList("s1.s2", convertNoteNamesToMockNotes(listOf("s1.s2.a3"))),
              ),
              convertNoteNamesToMockNotes(listOf("s1", "s1.s2")).toMutableSet(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If one note with multiple stub ancestors exists and new note with different " +
            "casing (same lowercase) is added. Then the new note is separately added to index.",
          initialNotes = listOf("s1.s2.a3"),
          notesToDelete = listOf(),
          notesToAdd = listOf("s1.s2.A3"),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("s1.s2.a3", convertNoteNamesToMockNotes(listOf("s1.s2.a3", "s1.s2.A3"))),
                LowercaseNameToNoteList("s1.s2", convertNoteNamesToMockNotes(listOf("s1.s2"))),
                LowercaseNameToNoteList("s1", convertNoteNamesToMockNotes(listOf("s1"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("s1", convertNoteNamesToMockNotes(listOf("s1.s2"))),
                LowercaseNameToNoteList("s1.s2", convertNoteNamesToMockNotes(listOf("s1.s2.a3", "s1.s2.A3"))),
              ),
              convertNoteNamesToMockNotes(listOf("s1", "s1.s2")).toMutableSet(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If two notes with multiple stubs in between are added, multiple stubs are added",
          initialNotes = listOf("a1"),
          notesToDelete = listOf(),
          notesToAdd = listOf("a1.s2.s3.a4"),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
                LowercaseNameToNoteList("a1.s2.s3.a4", convertNoteNamesToMockNotes(listOf("a1.s2.s3.a4"))),
                LowercaseNameToNoteList("a1.s2", convertNoteNamesToMockNotes(listOf("a1.s2"))),
                LowercaseNameToNoteList("a1.s2.s3", convertNoteNamesToMockNotes(listOf("a1.s2.s3"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1.s2"))),
                LowercaseNameToNoteList("a1.s2", convertNoteNamesToMockNotes(listOf("a1.s2.s3"))),
                LowercaseNameToNoteList("a1.s2.s3", convertNoteNamesToMockNotes(listOf("a1.s2.s3.a4"))),
              ),
              convertNoteNamesToMockNotes(listOf("a1.s2", "a1.s2.s3")).toMutableSet(),
            ),
        ),
        NoteStateUpdateDefinition(
          "If a note is added, it shows up in the child index of the parent",
          initialNotes = listOf("a1"),
          notesToDelete = listOf(),
          notesToAdd = listOf("a1.a2"),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
                LowercaseNameToNoteList("a1.a2", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              mutableSetOf(),
            ),
        ),
      )

    private fun uncategorizedTestCases(): List<NoteStateUpdateDefinition> =
      listOf(
        NoteStateUpdateDefinition(
          "If a note with the same name is deleted and added, " +
            "it appears in the note name index and child index as though it were only added",
          initialNotes = listOf("a1", "a1.a2"),
          notesToDelete = listOf("a1.a2"),
          notesToAdd = listOf("a1.a2"),
          expectedState =
            IndexState(
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1"))),
                LowercaseNameToNoteList("a1.a2", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              NameToNoteListMapImpl(
                LowercaseNameToNoteList("a1", convertNoteNamesToMockNotes(listOf("a1.a2"))),
              ),
              mutableSetOf(),
            ),
        ),
      )
  }
}

/**
 * Represents whether the case is expected healthy state or whether we receive
 * event that is not expected (such as deletion of note without ever knowing
 * about existence of the note) */
private sealed class Expectedness(
  val isExpected: Boolean,
) {
  /**
   * Represents unexpected case (like getting a note deletion for note that we do not know of).
   *
   * When it's unexpected case we expect there to be particular string logged.
   *
   * @param stringToFindInLogs string that we expect to see in logs during this test. */
  data class Unexpected(
    val stringToFindInLogs: String,
  ) : Expectedness(isExpected = false)

  /** Expected case, meaning the index is NOT in any unexpected state. */
  data object Expected : Expectedness(isExpected = true)
}

private class NoteStateUpdateDefinition(
  val description: String,
  val initialNotes: List<String>,
  val notesToDelete: List<String>,
  val notesToAdd: List<String>,
  val expectedState: IndexState,
  val expectedness: Expectedness = Expectedness.Expected,
) {
  companion object {
    val TEST_VAULT_NAME = "testVault"

    suspend fun testNoteUpdateStateDefinition(definition: NoteStateUpdateDefinition) {
      val indexPostUpdates = performAddAndRemoveFunctionsFromDefinition(definition)

      definition.expectedState.verifyMatch(indexPostUpdates)
    }

    private suspend fun performAddAndRemoveFunctionsFromDefinition(definition: NoteStateUpdateDefinition): IndexState {
      val index = processNoteUpdateDefinitionToIndexes(definition)

      val notesToAdd = convertNoteNamesToMockNotes(definition.notesToAdd)
      val notesToDelete = convertNoteNamesToFilePaths(definition.notesToDelete)

      index.updateIndexWithNotes(
        addedOrModifiedNotes = notesToAdd,
        deletedNotePaths = notesToDelete,
      )

      return indexStateForComparison(index)
    }

    private suspend fun processNoteUpdateDefinitionToIndexes(definition: NoteStateUpdateDefinition): NoteNameIndexImpl {
      val initialNoteObjectList = convertNoteNamesToMockNotes(definition.initialNotes)

      val index = NoteNameIndexImpl.standard(UnitTestFactory.outFactory(), Mocker.mock(true))

      index.updateIndexWithNotes(
        addedOrModifiedNotes = initialNoteObjectList,
        deletedNotePaths = listOf(),
      )

      return index
    }

    private fun indexStateForComparison(index: NoteNameIndexImpl): IndexState {
      val indexStateForDev = index.getIndexStateForDev()

      return IndexState(
        indexStateForDev.directIdxFromLowercase,
        indexStateForDev.childrenIdxFromLowercase,
        indexStateForDev.stubNotes,
      )
    }

    private fun convertNoteNamesToFilePaths(noteNames: List<String>): List<FilePath> {
      val filePathList = mutableListOf<FilePath>()

      noteNames.forEach { noteName ->
        val path = filePath("$TEST_VAULT_NAME/$noteName.md")
        filePathList.add(path)
      }
      return filePathList
    }
  }
}

private enum class TypeOfIndex {
  DIRECT,
  CHILDREN,
}

private class IndexState(
  val directIndex: NameToNoteListMap,
  val childrenIndex: NameToNoteListMap,
  val stubs: Set<Note>,
) {
  data class ExpectedAndActual(
    val expected: IndexState,
    val actual: IndexState,
  )

  fun verifyMatch(actual: IndexState) {
    val expected = this

    val expectedAndActual = ExpectedAndActual(expected, actual)

    assertStubsEquality(expectedAndActual)
    assertIndexesPointToEqualNames(expectedAndActual)
    assertChildrenIndexesPointToEqualNames(expectedAndActual)

    assertIndexesAreAlike(
      expectedAndActual,
      (expectedAndActual.expected.directIndex as NameToNoteListMapImpl).copyOfInternalMap(),
      (expectedAndActual.actual.directIndex as NameToNoteListMapImpl).copyOfInternalMap(),
      TypeOfIndex.DIRECT,
    )

    assertIndexesAreAlike(
      expectedAndActual,
      (expectedAndActual.expected.childrenIndex as NameToNoteListMapImpl).copyOfInternalMap(),
      (expectedAndActual.actual.childrenIndex as NameToNoteListMapImpl).copyOfInternalMap(),
      TypeOfIndex.CHILDREN,
    )
  }

  private fun assertIndexesAreAlike(
    expectedAndActual: ExpectedAndActual,
    mapExp: Map<String, List<Note>>,
    mapAct: Map<String, List<Note>>,
    typeOfIndex: TypeOfIndex,
  ) {
    assertTrue(
      mapExp.size == mapAct.size,
      expectedAndActual,
      "[$typeOfIndex] indexes keys are size does not match.",
    )

    assertTrue(
      mapExp.keys == mapAct.keys,
      expectedAndActual,
      "[$typeOfIndex] indexes keys are not alike.",
    )

    // For each key let's check the note file paths
    mapExp.keys.forEach { key ->
      val notesExp = mapExp[key]!!
      val notesAct = mapAct[key]!!

      assertTrue(
        notesExp.size == notesAct.size,
        expectedAndActual,
        "[$typeOfIndex] indexes notes size does not match for key=[$key].",
      )

      assertTrue(
        notesExp.filePathsSorted() == notesAct.filePathsSorted(),
        expectedAndActual,
        "[$typeOfIndex] indexes notes do not match when checking for note file paths for key=[$key].",
      )
    }
  }

  private fun assertChildrenIndexesPointToEqualNames(expectedAndActual: ExpectedAndActual) {
    val expected = expectedAndActual.expected
    val actual = expectedAndActual.actual

    assertTrue(
      doNoteIndexesPointToEqualNames(expected.childrenIndex, actual.childrenIndex),
      expectedAndActual,
      "Children indexes do not point to equal names.",
    )
  }

  private fun assertIndexesPointToEqualNames(expectedAndActual: ExpectedAndActual) {
    val expected = expectedAndActual.expected
    val actual = expectedAndActual.actual

    assertTrue(
      doNoteIndexesPointToEqualNames(expected.directIndex, actual.directIndex),
      expectedAndActual,
      "Direct indexes do not point to equal names.",
    )
  }

  private fun assertStubsEquality(expectedAndActual: ExpectedAndActual) {
    val doStubSetsHaveSameNoteNames =
      doStubSetsHaveSameNoteNames(
        expectedAndActual.expected.stubs,
        expectedAndActual.actual.stubs,
      )

    assertTrue(doStubSetsHaveSameNoteNames, expectedAndActual, "Stubs are not equal")
  }

  private fun assertTrue(
    condition: Boolean,
    expectedAndActual: ExpectedAndActual,
    msg: String,
  ) {
    if (!condition) {
      val expected = expectedAndActual.expected
      val actual = expectedAndActual.actual

      throw AssertionError(
        "$msg. Expected=[$expected], Actual=[$actual]",
      )
    }
  }

  private fun doNoteIndexesPointToEqualNames(
    indexA: NameToNoteListMap,
    indexB: NameToNoteListMap,
  ): Boolean {
    if (areSetsEqual(indexA.getNoteNameKeys(), indexB.getNoteNameKeys())) {
      indexA.getNoteNameKeys().forEach { noteNameKey ->
        val noteNamesA = getNoteNamesInIndex(indexA, noteNameKey)
        val noteNamesB = getNoteNamesInIndex(indexB, noteNameKey)

        if (noteNamesA.size != noteNamesB.size || !areSetsEqual(noteNamesA.toSet(), noteNamesB.toSet())) {
          return false
        }
      }
      return true
    }
    return false
  }

  private fun getNoteNamesInIndex(
    nameIndex: NameToNoteListMap,
    noteNameKey: String,
  ): List<String> =
    nameIndex.get(noteNameKey)?.map {
      it.noteNameLowercase
    }!!

  private fun <T> areSetsEqual(
    setA: Set<T>,
    setB: Set<T>,
  ): Boolean =
    setA.intersect(setB.toSet()).size == setA.size &&
      setA.size == setB.size

  private fun doStubSetsHaveSameNoteNames(
    setA: Set<Note>,
    setB: Set<Note>,
  ): Boolean {
    val noteNamesA = setA.map { it.noteNameLowercase }
    val noteNamesB = setB.map { it.noteNameLowercase }
    return areSetsEqual(noteNamesA.toSet(), noteNamesB.toSet())
  }

  override fun toString(): String {
    val noteNameIndexStr = "direct_name_index=$directIndex"
    val childrenIndexStr = "parent_name_to_children_index=$childrenIndex"
    val stubStr = "stubs=$stubs"
    return "$noteNameIndexStr, $childrenIndexStr, $stubStr"
  }
}

fun LowercaseNameToNoteList.Companion.mockToSingleNoteList(lowercaseNoteName: String): LowercaseNameToNoteList =
  LowercaseNameToNoteList(
    lowercaseNoteName,
    convertNoteNamesToMockNotes(listOf(lowercaseNoteName)),
  )

fun LowercaseNameToNoteList.Companion.mockToNoteList(
  lowercaseNoteName: String,
  noteNames: List<String>,
): LowercaseNameToNoteList =
  LowercaseNameToNoteList(
    lowercaseNoteName,
    convertNoteNamesToMockNotes(noteNames),
  )
