package com.thorg.core.kernel.dev_only

import com.asgard.AsgardEnvironment
import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.kernel.ThorgKernel
import kotlinx.coroutines.runBlocking

/**
 * [GlobalKernel](thorg://notes/8l4rk4fkovtqhrlhxsxselk)
 *
 * Dev only class that is set by thorg integration tests.
 *
 * Use case: to be able to access objects from kernel, while debugging,
 * even when we are in the scope that does not have kernel access at the time.
 * */
@AnchorPoint("anchor_point.HrXOquOHgAdmYOYkiOiaL1r6")
object GlobalKernel {
  var kernel: ThorgKernel? = null

  fun isSet(): Boolean = kernel != null

  fun getNoteFromId(noteId: String): Note =
    runBlocking {
      kernel!!.workspace().noteIdIndex.getByIdOrThrow(noteId)
    }

  /** Should pull debug data from global kernel. */
  fun shouldPullDebugData(): Boolean = AsgardEnvironment.buildType.isNonRelease && isSet()
}

suspend fun String.toNoteDevOnly(): Note =
  GlobalKernel.kernel!!
    .workspace()
    .noteIdIndex
    .getByIdOrThrow(this)
