package com.thorg.core.markdown.resolve.data

import com.asgard.core.data.SerializableThrowable
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.threading.parallel.ParallelExecutor
import com.thorg.core.data.core.Note
import kotlinx.serialization.Serializable

fun ParallelExecutor.InputAwareResult.Unsuccessful<Note>.toNoteProcessingUnsuccessful(): NoteProcessUnsuccessful =
  NoteProcessUnsuccessful(
    note = this.input,
    throwable = SerializableThrowable.fromThrowable(this.exception),
  )

/** Naming to encompass potential cancellation of processing not just failures. */
@Serializable
data class NoteProcessUnsuccessful(
  val note: Note,
  val throwable: SerializableThrowable,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toVal(): Val = Val(this, ValType.NOTE_PROCESS_UNSUCCESSFUL)
}
