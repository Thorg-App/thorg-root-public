package com.thorg.server.edgeCases

import com.thorg.serverClient.noteClient.GetNoteClientNotePreviews
import com.thorg.serverInterface.data.request.SearchApiRequest
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

@MicronautTest
class NoteResponseEdgeCases {
  @Inject
  lateinit var getNotePreviewsClient: GetNoteClientNotePreviews

  /**
   * Note: Collections are Special: For collection types (like List, Set, Map), a common default
   * behavior is to instantiate an empty collection if the corresponding JSON key is missing.
   * This is often considered more convenient and robust than failing the entire deserialization process.
   * The absence of a list ({}) and an explicitly empty list ({"notes": []}) often represent
   * the same semantic meaning: "no items".
   *
   * Hence, this test is pretty weak as it doesn't actually test that 'notes' are being sent as JSON.
   *
   * We will likely want to have some sanity checking testing at Typescript level closer
   * to the customer to cover such cases.
   * */
  @Test
  fun getEmptyResults(): Unit =
    runBlocking<Unit> {
      val noteResponse =
        getNotePreviewsClient
          .bySearch(
            // As for a string that does not exist at all, we should get an empty result.
            SearchApiRequest("2d74d37fidontexistlikeatall2d74d37f"),
          )

      // We expect response to deserialize correctly, and have 0 notes in response.
      withClue("We expect 0 notes") {
        noteResponse.previews.size shouldBe 0
      }
    }
}
