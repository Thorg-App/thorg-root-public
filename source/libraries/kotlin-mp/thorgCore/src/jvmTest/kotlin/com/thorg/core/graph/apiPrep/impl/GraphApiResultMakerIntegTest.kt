package com.thorg.core.graph.api.impl

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import com.thorg.core.graph.traverserL1.data.JourneyDepths
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class GraphApiResultMakerIntegTest :
  ThorgKernelDescribeSpec({

    describe("GraphApiResultMaker integration").config(enabledIf = { isIntegTestEnabled() }) {
      val maker = GraphApiResultMakerImpl(kernel.workspace().noteIdIndex)

      it("should convert real graph data from TraverserL2") {
        // Given - Create some test notes with hierarchy relationship
        val rootNote = kernel.testNoteFactory.createTestNote("GraphApiTest.Root")
        val childNote = kernel.testNoteFactory.createTestNote("GraphApiTest.Root.Child")

        // Wait for processing
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // Create traversal request starting from root
        val request =
          GraphNeighborhoodRequest(
            originNoteIds = listOf(rootNote.note.id),
            allowedJourneyDepths =
              JourneyDepths(
                hierarchyDown = 1,
                hierarchyUpForOrigins = 0,
              ),
          )

        // When
        val bundledResult = kernel.workspace().traverserL2.traverseBundled(request)
        val graphApiResult = maker.makeGraphApiResult(bundledResult)

        // Then - Should include origin and child, plus any stubs created by hierarchy
        // Since we create "GraphApiTest.Root" and "GraphApiTest.Root.Child", no stubs are created
        graphApiResult.nodes shouldHaveSize 2

        // Check root node
        val rootApiNode = graphApiResult.nodes.find { it.id == rootNote.note.id }
        rootApiNode shouldNotBe null
        rootApiNode!!.isOriginNote shouldBe true
        rootApiNode.distanceFromClosestOrigin shouldBe 0
        rootApiNode.notePreview.title shouldBe "Root"

        // Check child node
        val childApiNode = graphApiResult.nodes.find { it.id == childNote.note.id }
        childApiNode shouldNotBe null
        childApiNode!!.isOriginNote shouldBe false
        childApiNode.distanceFromClosestOrigin shouldBe 1
        childApiNode.notePreview.title shouldBe "Child"

        // Check edge
        graphApiResult.edges shouldHaveSize 1
        val edge = graphApiResult.edges[0]
        edge.fromNoteId shouldBe rootNote.note.id
        edge.toNoteId shouldBe childNote.note.id
        edge.relationships shouldHaveSize 1
        edge.relationships[0].type shouldBe GraphLinkType.HIERARCHY_DOWN
      }

      it("should handle multiple origins with different journey depths") {
        // Given - Create test notes with wiki links
        val origin1 =
          kernel.testNoteFactory.createTestNote(
            "GraphApiTest.Origin1",
            "[[GraphApiTest.Shared]]",
          )
        val origin2 =
          kernel.testNoteFactory.createTestNote(
            "GraphApiTest.Origin2",
            "[[GraphApiTest.Shared]]",
          )
        val shared = kernel.testNoteFactory.createTestNote("GraphApiTest.Shared")

        // Wait for processing
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // Create request with multiple origins
        val request =
          GraphNeighborhoodRequest(
            originNoteIds = listOf(origin1.note.id, origin2.note.id),
            allowedJourneyDepths =
              JourneyDepths(
                unnamedWikiLink = 1,
              ),
          )

        // When
        val bundledResult = kernel.workspace().traverserL2.traverseBundled(request)
        val graphApiResult = maker.makeGraphApiResult(bundledResult)

        // Then - Expected nodes: Origin1, Origin2, Shared, plus "graphapitest" stub
        // The stub is created because all notes share the "GraphApiTest." prefix
        graphApiResult.nodes shouldHaveSize 4

        // Check origin nodes
        val origin1Node = graphApiResult.nodes.find { it.id == origin1.note.id }!!
        val origin2Node = graphApiResult.nodes.find { it.id == origin2.note.id }!!
        val sharedNode = graphApiResult.nodes.find { it.id == shared.note.id }!!

        origin1Node.isOriginNote shouldBe true
        origin1Node.distanceFromClosestOrigin shouldBe 0

        origin2Node.isOriginNote shouldBe true
        origin2Node.distanceFromClosestOrigin shouldBe 0

        sharedNode.isOriginNote shouldBe false
        sharedNode.distanceFromClosestOrigin shouldBe 1 // Distance from closest origin

        // Expected edges: 2 wiki links + 2 hierarchy edges to stub = 4 total
        graphApiResult.edges shouldHaveSize 4

        // Find wiki link edges from origins to shared note
        val edgeFromOrigin1 =
          graphApiResult.edges.find {
            it.fromNoteId == origin1.note.id && it.toNoteId == shared.note.id
          }!!
        val edgeFromOrigin2 =
          graphApiResult.edges.find {
            it.fromNoteId == origin2.note.id && it.toNoteId == shared.note.id
          }!!

        edgeFromOrigin1.toNoteId shouldBe shared.note.id
        edgeFromOrigin2.toNoteId shouldBe shared.note.id
      }

      xit("should include stubs in graph API result") {
        // Given - Create hierarchical structure with stub parent
        val ancestor =
          kernel.testNoteFactory.createTestNote(
            "GraphApiTest.Ancestor",
            "Ancestor content",
          )
        // Create origin note without creating intermediate parent - this creates a stub
        val origin =
          kernel.testNoteFactory.createTestNote(
            "GraphApiTest.Ancestor.StubParent.Origin",
            "Origin content",
          )

        // Wait for processing
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        // Create traversal request that should include stubs
        val request =
          GraphNeighborhoodRequest(
            originNoteIds = listOf(origin.note.id),
            allowedJourneyDepths =
              JourneyDepths(
                hierarchyUpForOrigins = 2, // Go up two levels to reach ancestor
              ),
          )

        // When
        val bundledResult = kernel.workspace().traverserL2.traverseBundled(request)
        val graphApiResult = maker.makeGraphApiResult(bundledResult)

        // Then - Should include origin, stub parent, and ancestor
        graphApiResult.nodes shouldHaveSize 3

        // Check origin node
        val originNode = graphApiResult.nodes.find { it.id == origin.note.id }!!
        originNode.isOriginNote shouldBe true
        originNode.distanceFromClosestOrigin shouldBe 0
        originNode.notePreview.title shouldBe "Origin"

        // Check stub parent node - find the node that is a stub and not the origin or ancestor
        val stubParentNode =
          graphApiResult.nodes.find { node ->
            val bundledNode = bundledResult.nodes.find { it.note.id == node.id }
            bundledNode?.note?.isStub == true && node.id != origin.note.id && node.id != ancestor.note.id
          }
        stubParentNode shouldNotBe null
        stubParentNode!!.isOriginNote shouldBe false
        stubParentNode.distanceFromClosestOrigin shouldBe 1

        // Check ancestor node
        val ancestorNode = graphApiResult.nodes.find { it.id == ancestor.note.id }!!
        ancestorNode.isOriginNote shouldBe false
        ancestorNode.distanceFromClosestOrigin shouldBe 2
        ancestorNode.notePreview.title shouldBe "Ancestor"

        // Check edges include both regular and stub relationships
        graphApiResult.edges shouldHaveSize 2

        // Edge from stub parent to origin
        val edgeFromStubToOrigin =
          graphApiResult.edges.find {
            it.toNoteId == origin.note.id && it.fromNoteId == stubParentNode.id
          }
        edgeFromStubToOrigin shouldNotBe null
        edgeFromStubToOrigin!!.relationships[0].type shouldBe GraphLinkType.HIERARCHY_DOWN

        // Edge from ancestor to stub parent
        val edgeFromAncestorToStub =
          graphApiResult.edges.find {
            it.toNoteId == stubParentNode.id && it.fromNoteId == ancestor.note.id
          }
        edgeFromAncestorToStub shouldNotBe null
        edgeFromAncestorToStub!!.relationships[0].type shouldBe GraphLinkType.HIERARCHY_DOWN
      }
    }
  })
