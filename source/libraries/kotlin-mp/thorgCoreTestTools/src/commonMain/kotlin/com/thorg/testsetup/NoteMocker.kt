package com.thorg.testsetup

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.hash.toSha256
import com.asgard.core.util.verify
import com.asgard.test.mock.Mocker
import com.asgard.test.mock.Mocker.Companion.mock
import com.thorg.core.data.core.Note
import com.thorg.core.data.impl.NoteUtil
import com.thorg.core.noteName.NoteNameUtil

/** Class for helping mock notes.
 *
 *  Side note: also check out [[SearchResultMocker]]*/
@AnchorPoint("anchor_point.vm7xjAclvcOdWVCZ18wE213t")
class NoteMocker {
  companion object {
    /** Will mock the notes returning a list of requested notes.
     *
     *  Will also mock out any missing stubs in the given hierarchy as well as
     *  create child/parent relationships between the notes.
     *
     *  Eg:
     *  - a1
     *  - a1.a2.a3
     *  - a1.a2.a4
     *
     *  Will return a list of 3 notes: a1, a1.a2.a3, a1.a2.a4
     *  - a1 will have a stub child a1.a2
     *  - a1.a2.a3 will have a stub parent a1.a2 (same instance as a1's child)
     *  - a1.a2.a4 will have a stub parent a1.a2 (same instance as a1's child)
     *  - a1.a2(stub) children will include a1.a2.a3 and a1.a2.a4
     *  */
    suspend fun mockNotes(vararg noteNamesOriginalCase: String): List<Note> {
      // First mock out the note names that we have been given.
      // These are the notes that we will return.
      val mockNotes = noteNamesOriginalCase.map { mockNoteWithName(it) }

      // Now let's figure out the relationships between the notes
      // and create stubs for the missing parents.
      val mapOfNotes =
        mockNotes.associateBy { it.noteNameOriginalCase }.toMutableMap()
      mockNotes.forEach { entryPointNote ->
        var note = entryPointNote
        var parentNameLowercase = NoteNameUtil.generateParentNoteName(note.noteNameLowercase)

        // We will traverse notes by names upwards until we reach the top level note.
        while (parentNameLowercase != null) {
          if (!mapOfNotes.containsKey(parentNameLowercase)) {
            // We don't have this note so let's create a stub for it:
            val stub = mockNoteWithName(parentNameLowercase, isStub = true)
            mapOfNotes[parentNameLowercase] = stub
          }

          // At this point we will always be able to get a parent since we did not
          // have a parent we would have created a stub for it.
          val parent = mapOfNotes[parentNameLowercase]!!

          // We should not double add the child to the parent, in case we are traversing
          // upwards across the same parent.
          //
          // Example
          // - a1.a2.a3
          // - a1.a2.a4
          //
          // When we are traversing a3, we will add a2 as a parent, but when we are traversing
          // a4, we will also add a2 as a parent. We should not double add a2 as a parent.
          // Hence, we check if the parent already contains the child.
          if (!parent.children().contains(note)) {
            // Add the child to the parent:
            val prevChildren = parent.children()
            Mocker.coEvery { parent.children() } returns (prevChildren + note)

            // Add the parent to the child:
            val prevParents = note.parents()
            Mocker.coEvery { note.parents() } returns (prevParents + parent)
          } else {
            verify(
              note.parents().contains(parent),
              "Parent ${parent.noteNameOriginalCase} should be in the parents of ${note.noteNameOriginalCase}",
            )
          }

          note = parent
          parentNameLowercase = NoteNameUtil.generateParentNoteName(parentNameLowercase)
        }
      }

      return mockNotes
    }

    fun mockNoteWithName(
      originalNoteName: String,
      isStub: Boolean = false,
    ): Note {
      // Some places expect the return object of this method to be a mock that can be
      // set with "Mocker.every{}" functionality. Hence, we cannot return a instance such as
      // NoteMock() (maybe we can "spy()"? NoteMock though?)
      val mockNote = mock<Note>()
      val mockVault = mock<com.thorg.core.data.core.Vault>()
      val mockDirectory = mock<com.asgard.core.file.Directory>()
      val mockPath = filePath("/test/vault")

      Mocker.every { mockVault.directory } returns mockDirectory
      Mocker.every { mockDirectory.path } returns mockPath
      Mocker.every { mockNote.vault } returns mockVault
      Mocker.every { mockNote.isStub } returns isStub
      Mocker.every { mockNote.id } returns (originalNoteName).toSha256()
      Mocker.every { mockNote.noteNameLowercase } returns originalNoteName.lowercase()
      Mocker.every { mockNote.noteNameOriginalCase } returns originalNoteName
      Mocker.every { mockNote.fullFilePathStr } returns "/path/to/$originalNoteName"
      Mocker.every { mockNote.title } returns "Test Title for $originalNoteName"
      Mocker.every { mockNote.description } returns "Test Description"
      Mocker.every { mockNote.toString() } returns originalNoteName

      // Attempting to add mutable lists to see if that helps with intermittent Mockk exception.
      val childrenList = mutableListOf<Note>()
      Mocker.coEvery { mockNote.children() } returns childrenList
      val parentsList = mutableListOf<Note>()
      Mocker.coEvery { mockNote.parents() } returns parentsList
      return mockNote
    }

    fun mockNotesMap(vararg noteNamesOriginalCase: String): Map<String, Note> =
      noteNamesOriginalCase
        .map {
          mockNoteWithName(it)
        }.associateBy {
          it.noteNameOriginalCase
        }

    fun mockNoteWithPath(
      path: String,
      isStub: Boolean = false,
    ): Note {
      val originalNoteName = NoteUtil.extractNoteNameFromFilePath(filePath(path))

      // Some places expect the return object of this method to be a mock that can be
      // set with "Mocker.every{}" functionality. Hence, we cannot return a instance such as
      // NoteMock() (maybe we can "spy()"? NoteMock though?)
      val mockNote = mock<Note>()
      val mockVault = mock<com.thorg.core.data.core.Vault>()
      val mockDirectory = mock<com.asgard.core.file.Directory>()
      val mockVaultPath = filePath("/test/vault")

      Mocker.every { mockVault.directory } returns mockDirectory
      Mocker.every { mockDirectory.path } returns mockVaultPath
      Mocker.every { mockNote.vault } returns mockVault
      Mocker.every { mockNote.isStub } returns isStub
      Mocker.every { mockNote.filePath } returns filePath(path)
      Mocker.every { mockNote.id } returns (originalNoteName).toSha256()
      Mocker.every { mockNote.noteNameLowercase } returns originalNoteName.lowercase()
      Mocker.every { mockNote.noteNameOriginalCase } returns originalNoteName
      Mocker.every { mockNote.fullFilePathStr } returns path
      Mocker.every { mockNote.title } returns "Test Title for $originalNoteName"
      Mocker.every { mockNote.description } returns "Test Description"
      Mocker.every { mockNote.toString() } returns originalNoteName
      Mocker.coEvery { mockNote.children() } returns listOf()
      Mocker.coEvery { mockNote.parents() } returns listOf()

      return mockNote
    }
  }
}
