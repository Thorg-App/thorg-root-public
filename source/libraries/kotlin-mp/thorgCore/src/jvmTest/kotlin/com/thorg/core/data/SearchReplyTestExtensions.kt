package com.thorg.core.data

import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.response.SearchReply
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.byName
import com.thorg.core.serialization.JsonUtil
import com.thorg.testsetup.extensions.topResultNoteOrNull
import io.kotest.matchers.collections.shouldContainAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlin.math.min

/**
 * Using JSON in assertion failure messages for failed data is much easier to deal
 * with than plain strings that we get from out of the box asserts. As it
 * allows us to format and post process failure responses using out of the box.
 * Allowing us to add much more data into the failed responses aiding quicker
 * resolution of issues.*/
@Serializable
data class SearchReplyAssertionFailure(
  val descriptionOfFailure: String,
  val searchReply: SearchReply,
  val exceptionMessage: String?,
) : AsgardSerializable {
  override fun toJson(): String = JsonUtil.toJson(serializer(), this)
}

@Serializable
data class NameDiff(
  val actualName: String,
  val expectedName: String,
  val index: Int,
)

@Serializable
data class ActualExpected private constructor(
  val actualList: List<String>,
  val expectedList: List<String>,
  @Transient
  val thorgKernel: ThorgKernel? = null,
  val nameDiff: List<NameDiff>,
) : AsgardSerializable {
  companion object {
    suspend fun create(
      actualList: List<String>,
      expectedList: List<String>,
      thorgKernel: ThorgKernel,
    ): ActualExpected =
      ActualExpected(
        actualList,
        expectedList,
        thorgKernel,
        computeNameDiff(
          actualList,
          expectedList,
          thorgKernel,
        ),
      )

    private suspend fun computeNameDiff(
      actualListS: List<String>,
      expectedListS: List<String>,
      thorgKernelS: ThorgKernel,
    ): List<NameDiff> {
      val minSize = min(actualListS.size, expectedListS.size)

      val list = mutableListOf<NameDiff>()

      for (i in 0 until minSize) {
        val actualNote = thorgKernelS.byName(actualListS[i]).firstOrNull()
        val expectedNote = thorgKernelS.byName(expectedListS[i]).firstOrNull()

        if (actualListS[i] != expectedListS[i]) {
          list.add(
            NameDiff(
              actualListS[i],
              expectedListS[i],
              i,
            ),
          )
        }
      }

      return list
    }
  }

  override fun toJson(): String = JsonUtil.toJson(serializer(), this)

  override fun toString(): String = this.toJson()
}

/**
 * Runs the given assert lambda if there are failures formats the failure
 * message with context in JSON format. */
fun <T> SearchReply.assertWithCustomMessage(
  descriptionOfFailure: String,
  blockWithAssertToRun: suspend () -> T,
) {
  try {
    runBlocking {
      blockWithAssertToRun()
    }
  } catch (exc: Throwable) {
    throw AssertionError(
      SearchReplyAssertionFailure(descriptionOfFailure, this, exc.message).toJson(),
      exc,
    )
  }
}

infix fun SearchReply.shouldHaveNoteNames(names: List<String>) {
  this.assertWithCustomMessage(
    "Expected note names to contain all and they did not",
  ) {
    this.noteBundle.asNotes().map { it.noteNameOriginalCase } shouldContainAll names
  }
}

infix fun SearchReply.shouldNotHaveNoteNames(expectedNotToHave: List<String>) {
  this.assertWithCustomMessage(
    "Expected note names to not contain any and they did",
  ) {
    val actualNames = this.noteBundle.asNotes().map { it.noteNameOriginalCase }
    val unexpectedNames = expectedNotToHave.filter { it in actualNames }

    if (unexpectedNames.isNotEmpty()) {
      throw AssertionError(
        "Found unexpected note names: $unexpectedNames in notes: $actualNames",
      )
    }
  }
}

fun SearchReply.shouldHaveNoteNamesInOrder(
  expected: List<String>,
  thorgKernel: ThorgKernel,
) {
  this.assertWithCustomMessage("Expected note names to be in order and they were not") {
    val actual = this.noteBundle.asNotes().map { it.noteNameOriginalCase }

    if (actual != expected) {
      throw AssertionError(ActualExpected.create(actual, expected, thorgKernel).toJson())
    }
  }
}

infix fun SearchReply.shouldHaveSize(expectedNoteSize: Int) {
  this.assertWithCustomMessage("Did not match the expected size of notes") {
    val actualSize = this.noteBundle.asNotes().size

    if (actualSize != expectedNoteSize) {
      val noteNames = this.noteBundle.asNotes().map { it.noteNameOriginalCase }
      val msg =
        "Expected the size of notes to be $expectedNoteSize, but was $actualSize. Current note_names in bundle are: $noteNames"
      throw AssertionError(
        msg,
      )
    }
  }
}

infix fun SearchReply.shouldHaveTopNoteName(expectedTopResultNoteName: String) {
  this.assertWithCustomMessage("Expected top note name") {
    if (this.noteBundle.topResultNoteOrNull()?.noteNameOriginalCase != expectedTopResultNoteName) {
      throw AssertionError(
        "Expected top note name to be $expectedTopResultNoteName, but was ${
          this.noteBundle.topResultNoteOrNull()?.noteNameOriginalCase
        }, bundle notes are: ${
          this.noteBundle.asNotes().map { it.noteNameOriginalCase }
        }",
      )
    }
  }
}
