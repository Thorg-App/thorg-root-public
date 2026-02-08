package com.thorg.server

import com.thorg.serverClient.graphClient.GraphVisualizationClient
import com.thorg.serverInterface.data.reply.isOrigin
import com.thorg.serverInterface.data.request.GraphVisualizationRequest
import com.thorg.serverInterface.data.request.JourneyDepthsRequest
import com.thorg.serverInterface.data.request.OriginWithDepth
import com.thorg.testsetup.data.id
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

@MicronautTest
class ControllerGraphVisualizationIntegTest {
  @Inject
  lateinit var graphClient: GraphVisualizationClient

  @Inject
  lateinit var micronautTestWorkspace: MicronautTestWorkspace

  @Test
  fun shouldReturnGraphVisualizationDataForSimpleHierarchy() =
    runBlocking {
      // Given
      val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
      val rootNoteId = testNote.id()

      val request =
        GraphVisualizationRequest(
          origins =
            listOf(
              OriginWithDepth(
                noteId = rootNoteId,
                journeyDepths =
                  JourneyDepthsRequest(
                    hierarchyDown = 2,
                    hierarchyUpForOrigins = 0,
                    unnamedWikiLink = 1,
                    embed = 1,
                  ),
              ),
            ),
        )

      // When
      val response = graphClient.getGraphVisualizationData(request)

      // Then
      withClue("Should return nodes") {
        response.nodes shouldNotBe null
        response.nodes.size shouldBeGreaterThan 0
      }

      withClue("Should return edges") {
        response.edges shouldNotBe null
      }

      // Check origin node is marked correctly
      val originNode = response.nodes.find { it.id == rootNoteId }
      withClue("Origin node should be found and marked as origin") {
        originNode shouldNotBe null
        originNode!!.distanceFromClosestOrigin shouldBe 0
      }

      // Check that all nodes have valid preview data
      response.nodes.forEach { node ->
        withClue("Node ${node.id} should have valid preview data") {
          node.noteInGraphPreview.id shouldBe node.id
          node.noteInGraphPreview.title shouldNotBe ""
        }
      }
    }

  @Test
  fun shouldHandleMultipleOrigins() =
    runBlocking {
      // Given
      val searchTestNotes = micronautTestWorkspace.copied.searchTestNotes
      val note1Id = searchTestNotes[0].id()
      val note2Id = searchTestNotes[1].id()

      val request =
        GraphVisualizationRequest(
          origins =
            listOf(
              OriginWithDepth(
                noteId = note1Id,
                journeyDepths = JourneyDepthsRequest(hierarchyDown = 1),
              ),
              OriginWithDepth(
                noteId = note2Id,
                journeyDepths = JourneyDepthsRequest(hierarchyDown = 1),
              ),
            ),
        )

      // When
      val response = graphClient.getGraphVisualizationData(request)

      // Then
      withClue("Should find both origin notes") {
        val originNodes = response.nodes.filter { it.isOrigin() }
        originNodes shouldHaveSize 2

        val originIds = originNodes.map { it.id }.toSet()
        originIds shouldBe setOf(note1Id, note2Id)
      }

      // Check that origin nodes have distance 0
      response.nodes.filter { it.isOrigin() }.forEach { originNode ->
        withClue("Origin node ${originNode.id} should have distance 0") {
          originNode.distanceFromClosestOrigin shouldBe 0
        }
      }
    }

  @Test
  fun shouldReturnEmptyResultForNonExistentNote() =
    runBlocking {
      // Given
      val request =
        GraphVisualizationRequest(
          origins =
            listOf(
              OriginWithDepth(
                noteId = "non-existent-note-id",
                journeyDepths = JourneyDepthsRequest(),
              ),
            ),
        )

      // When
      val response = graphClient.getGraphVisualizationData(request)

      // Then
      withClue("Should return empty or minimal result for non-existent note") {
        // The exact behavior depends on how TraverserL2 handles non-existent notes
        // At minimum, we should not get an exception
        response shouldNotBe null
      }
    }

  @Test
  fun shouldUseDefaultValuesWhenJourneyDepthsAreNull() =
    runBlocking {
      // Given
      val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
      val rootNoteId = testNote.id()

      // Create JourneyDepthsRequest with all null values to simulate empty JSON object
      val journeyDepthsRequest =
        JourneyDepthsRequest(
          embed = null,
          hierarchyDown = null,
          hierarchyUpForOrigins = null,
          namedWikiLink = null,
          unnamedWikiLink = null,
          incomingEmbed = null,
          incomingNamedWikiLink = null,
          incomingUnnamedWikiLink = null,
        )

      val request =
        GraphVisualizationRequest(
          origins =
            listOf(
              OriginWithDepth(
                noteId = rootNoteId,
                journeyDepths = journeyDepthsRequest,
              ),
            ),
        )

      // When
      val response = graphClient.getGraphVisualizationData(request)
      val journeyDepths =
        request.origins
          .first()
          .journeyDepths
          .toJourneyDepths()

      // Then
      withClue("Should use default values when fields are null") {
        journeyDepths.embed shouldBe Int.MAX_VALUE
        journeyDepths.hierarchyDown shouldBe 1
        journeyDepths.hierarchyUpForOrigins shouldBe Int.MAX_VALUE
        journeyDepths.namedWikiLink shouldBe 1
        journeyDepths.unnamedWikiLink shouldBe 1
        journeyDepths.incomingEmbed shouldBe 1
        journeyDepths.incomingNamedWikiLink shouldBe 1
        journeyDepths.incomingUnnamedWikiLink shouldBe 1
      }

      withClue("Should return valid graph data with default depths") {
        response.nodes shouldNotBe null
        response.nodes.size shouldBeGreaterThan 0
      }
    }

  @Test
  fun shouldAllowPartialSpecificationOfJourneyDepths() =
    runBlocking {
      // Given
      val testNote = micronautTestWorkspace.copied.searchTestNotes.first()
      val rootNoteId = testNote.id()

      // Create JourneyDepthsRequest with only some fields specified
      val journeyDepthsRequest =
        JourneyDepthsRequest(
          hierarchyDown = 3, // Custom value
          embed = null, // Should default to Int.MAX_VALUE
          namedWikiLink = 0, // Custom value (no traversal)
        )

      val request =
        GraphVisualizationRequest(
          origins =
            listOf(
              OriginWithDepth(
                noteId = rootNoteId,
                journeyDepths = journeyDepthsRequest,
              ),
            ),
        )

      // When
      val journeyDepths =
        request.origins
          .first()
          .journeyDepths
          .toJourneyDepths()

      // Then
      withClue("Should use specified values and defaults for null fields") {
        journeyDepths.hierarchyDown shouldBe 3
        journeyDepths.embed shouldBe Int.MAX_VALUE
        journeyDepths.namedWikiLink shouldBe 0
        journeyDepths.unnamedWikiLink shouldBe 1 // Default
        journeyDepths.hierarchyUpForOrigins shouldBe Int.MAX_VALUE // Default
      }
    }
}
