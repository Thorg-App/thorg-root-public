package com.thorg.core.index.nameIndex

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.util.verify
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId

data class DeletedStub(
  private val stub: Note,
) {
  init {
    verify(stub.isStub) {
      MessageWithValues(
        "DeletedStub should only be created from a stub note",
        listOf(
          Val(stub, ValType.NOTE),
        ),
      )
    }
  }

  val id: NoteId get() = stub.id
  val noteNameLowercase: String get() = stub.noteNameLowercase
}

data class AddedStub(
  private val stub: Note,
) {
  init {
    verify(stub.isStub) {
      MessageWithValues(
        "AddedStub should only be created from a stub note",
        listOf(
          Val(stub, ValType.NOTE),
        ),
      )
    }
  }

  val id: NoteId get() = stub.id
  val noteNameLowercase: String get() = stub.noteNameLowercase
  val note: Note get() = stub
}

data class StubChanges(
  val addedStubs: List<AddedStub>,
  val deletedStubs: List<DeletedStub>,
)

data class NameIndexUpdateResult(
  val stubChanges: StubChanges,
)
