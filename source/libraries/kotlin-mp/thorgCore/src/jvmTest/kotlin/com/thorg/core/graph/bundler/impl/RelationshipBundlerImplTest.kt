package com.thorg.core.graph.bundler.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.bundler.data.BundledRelationship
import com.thorg.core.graph.bundler.data.DirectedRelationshipType
import com.thorg.core.graph.bundler.data.Relationship
import com.thorg.core.graph.bundler.data.RelationshipType
import com.thorg.core.graph.bundler.data.TraversalDirection
import com.thorg.core.graph.traverserL1.data.*
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class RelationshipBundlerImplTest :
  AsgardDescribeSpec({

    describe("RelationshipBundlerImpl") {

      val bundler = RelationshipBundlerImpl()

      fun createMockNote(
        id: NoteId,
        name: String,
      ): Note =
        mockk<Note> {
          every { this@mockk.id } returns id
          every { noteNameOriginalCase } returns name
        }

      fun createMockEvaluatedNoteLink(id: String): EvaluatedNoteLink =
        mockk<EvaluatedNoteLink> {
          every { this@mockk.toString() } returns "EvaluatedNoteLink($id)"
        }

      describe("basic single direction relationship") {
        it("should create correct outgoing relationships for Origin -> A") {
          val originNote = createMockNote("origin", "Origin")
          val noteA = createMockNote("a", "A")
          val evaluatedLink = createMockEvaluatedNoteLink("origin-to-a")

          val arrivalStep =
            ArrivalStep(
              fromNoteId = "origin",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLink,
            )

          val arrivalPath =
            ArrivalPath(
              originNoteId = "origin",
              steps = listOf(arrivalStep),
            )

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = originNote,
                    isOriginNote = true,
                    arrivalPaths = emptyList(),
                  ),
                  GraphTraversalNode(
                    note = noteA,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPath),
                  ),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 2

          // Origin node should have A as outgoing
          val originNodeResult = result.nodes.find { it.note.id == "origin" }!!
          originNodeResult.outgoingRelationships.size shouldBe 1
          originNodeResult.outgoingRelationships[0].toNoteId shouldBe "a"
          originNodeResult.shortestDistanceFromOrigin shouldBe 0

          // Node A should have no outgoing relationships
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          nodeAResult.outgoingRelationships.size shouldBe 0
          nodeAResult.shortestDistanceFromOrigin shouldBe 1
        }
      }

      describe("bidirectional wiki-link relationship (A <-> B)") {
        it("should create separate bundled relationships for both directions") {
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")
          val evaluatedLinkAB = createMockEvaluatedNoteLink("a-to-b")
          val evaluatedLinkBA = createMockEvaluatedNoteLink("b-to-a")

          val stepAtoB =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLinkAB,
            )

          val stepBtoA =
            ArrivalStep(
              fromNoteId = "b",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLinkBA,
            )

          val arrivalPathB =
            ArrivalPath(
              originNoteId = "a",
              steps = listOf(stepAtoB),
            )

          val arrivalPathA =
            ArrivalPath(
              originNoteId = "a",
              steps = listOf(stepAtoB, stepBtoA),
            )

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = noteA,
                    isOriginNote = true,
                    arrivalPaths = listOf(arrivalPathA), // A is reached via round trip
                  ),
                  GraphTraversalNode(
                    note = noteB,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPathB),
                  ),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 2

          // Should have two separate bundled relationships: A->B and B->A
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 2

          // Node A should have B as outgoing
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          nodeAResult.outgoingRelationships.size shouldBe 1
          nodeAResult.outgoingRelationships[0].toNoteId shouldBe "b"

          // Node B should have A as outgoing
          val nodeBResult = result.nodes.find { it.note.id == "b" }!!
          nodeBResult.outgoingRelationships.size shouldBe 1
          nodeBResult.outgoingRelationships[0].toNoteId shouldBe "a"
        }
      }

      describe("step deduplication") {
        it("should deduplicate identical steps from multiple arrival paths") {
          val originNote = createMockNote("origin", "Origin")
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")
          val evaluatedLinkOA = createMockEvaluatedNoteLink("origin-to-a")
          val evaluatedLinkAB = createMockEvaluatedNoteLink("a-to-b")

          val stepOriginToA =
            ArrivalStep(
              fromNoteId = "origin",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 2,
              evaluatedNoteLink = evaluatedLinkOA,
            )

          val stepAToB =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLinkAB,
            )

          // Two paths that include the same step Origin->A
          val arrivalPathToA =
            ArrivalPath(
              originNoteId = "origin",
              steps = listOf(stepOriginToA),
            )

          val arrivalPathToB =
            ArrivalPath(
              originNoteId = "origin",
              steps = listOf(stepOriginToA, stepAToB), // Same Origin->A step
            )

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = originNote,
                    isOriginNote = true,
                    arrivalPaths = emptyList(),
                  ),
                  GraphTraversalNode(
                    note = noteA,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPathToA),
                  ),
                  GraphTraversalNode(
                    note = noteB,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPathToB),
                  ),
                ),
              metadata = GraphTraversalMetadata(3, 100),
            )

          val result = bundler.bundle(traversalResult)

          // Should only have 2 bundled relationships: Origin->A and A->B (no duplicates)
          val allRelationships = result.nodes.flatMap { it.outgoingRelationships }
          allRelationships.size shouldBe 2

          val originToA = allRelationships.find { it.fromNoteId == "origin" && it.toNoteId == "a" }
          originToA shouldBe
            BundledRelationship(
              fromNoteId = "origin",
              toNoteId = "a",
              relationships =
                listOf(
                  Relationship(
                    DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.FORWARD),
                    evaluatedLinkOA,
                  ),
                ),
            )

          val aToB = allRelationships.find { it.fromNoteId == "a" && it.toNoteId == "b" }
          aToB shouldBe
            BundledRelationship(
              fromNoteId = "a",
              toNoteId = "b",
              relationships =
                listOf(
                  Relationship(
                    DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.FORWARD),
                    evaluatedLinkAB,
                  ),
                ),
            )
        }
      }

      describe("multiple relationships between same nodes") {
        it("should group different relationship types into single BundledRelationship") {
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")
          val evaluatedLink1 = createMockEvaluatedNoteLink("link1")
          val evaluatedLink2 = createMockEvaluatedNoteLink("link2")
          val evaluatedLink3 = createMockEvaluatedNoteLink("link3")

          val step1 =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLink1,
            )

          val step2 =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.NAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLink2,
            )

          val step3 =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.EMBED,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLink3,
            )

          val arrivalPath1 = ArrivalPath("a", listOf(step1))
          val arrivalPath2 = ArrivalPath("a", listOf(step2))
          val arrivalPath3 = ArrivalPath("a", listOf(step3))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = noteA,
                    isOriginNote = true,
                    arrivalPaths = emptyList(),
                  ),
                  GraphTraversalNode(
                    note = noteB,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPath1, arrivalPath2, arrivalPath3),
                  ),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          // Should have one BundledRelationship A->B with 3 different relationship types
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          nodeAResult.outgoingRelationships.size shouldBe 1

          val bundledRel = nodeAResult.outgoingRelationships[0]
          bundledRel.fromNoteId shouldBe "a"
          bundledRel.toNoteId shouldBe "b"
          bundledRel.relationships.size shouldBe 3

          val relationshipTypes = bundledRel.relationships.map { it.directedRelationshipType }
          relationshipTypes shouldContainExactlyInAnyOrder
            listOf(
              DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.FORWARD),
              DirectedRelationshipType(RelationshipType.NAMED_WIKI_LINK, TraversalDirection.FORWARD),
              DirectedRelationshipType(RelationshipType.EMBED, TraversalDirection.FORWARD),
            )
        }
      }

      describe("origin node distance calculation") {
        it("should calculate correct shortest distances from origin") {
          val originNote = createMockNote("origin", "Origin")
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")

          val stepOA = ArrivalStep("origin", "a", GraphLinkType.UNNAMED_WIKI_LINK, 2, null)
          val stepAB = ArrivalStep("a", "b", GraphLinkType.UNNAMED_WIKI_LINK, 1, null)

          val arrivalPathA = ArrivalPath("origin", listOf(stepOA))
          val arrivalPathB = ArrivalPath("origin", listOf(stepOA, stepAB))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = originNote,
                    isOriginNote = true,
                    arrivalPaths = emptyList(),
                  ),
                  GraphTraversalNode(
                    note = noteA,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPathA),
                  ),
                  GraphTraversalNode(
                    note = noteB,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPathB),
                  ),
                ),
              metadata = GraphTraversalMetadata(3, 100),
            )

          val result = bundler.bundle(traversalResult)

          val originResult = result.nodes.find { it.note.id == "origin" }!!
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          val nodeBResult = result.nodes.find { it.note.id == "b" }!!

          originResult.shortestDistanceFromOrigin shouldBe 0
          nodeAResult.shortestDistanceFromOrigin shouldBe 1
          nodeBResult.shortestDistanceFromOrigin shouldBe 2
        }
      }

      describe("complex multi-path scenarios") {
        it("should handle multiple paths to same node and select shortest distance") {
          val originNote = createMockNote("origin", "Origin")
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")
          val noteC = createMockNote("c", "C")

          // Two paths to C: Origin->A->C (2 steps) and Origin->B->C (2 steps)
          val stepOA = ArrivalStep("origin", "a", GraphLinkType.UNNAMED_WIKI_LINK, 2, null)
          val stepOB = ArrivalStep("origin", "b", GraphLinkType.UNNAMED_WIKI_LINK, 2, null)
          val stepAC = ArrivalStep("a", "c", GraphLinkType.UNNAMED_WIKI_LINK, 1, null)
          val stepBC = ArrivalStep("b", "c", GraphLinkType.UNNAMED_WIKI_LINK, 1, null)

          val pathToA = ArrivalPath("origin", listOf(stepOA))
          val pathToB = ArrivalPath("origin", listOf(stepOB))
          val pathToCviaA = ArrivalPath("origin", listOf(stepOA, stepAC))
          val pathToCviaB = ArrivalPath("origin", listOf(stepOB, stepBC))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(originNote, true, emptyList()),
                  GraphTraversalNode(noteA, false, listOf(pathToA)),
                  GraphTraversalNode(noteB, false, listOf(pathToB)),
                  GraphTraversalNode(noteC, false, listOf(pathToCviaA, pathToCviaB)),
                ),
              metadata = GraphTraversalMetadata(4, 100),
            )

          val result = bundler.bundle(traversalResult)

          val nodeCResult = result.nodes.find { it.note.id == "c" }!!

          // C should have shortest distance of 2 (both paths are equal length)
          nodeCResult.shortestDistanceFromOrigin shouldBe 2

          // Verify outgoing relationships exist from A and B to C
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          val nodeBResult = result.nodes.find { it.note.id == "b" }!!

          nodeAResult.outgoingRelationships.size shouldBe 1
          nodeAResult.outgoingRelationships[0].toNoteId shouldBe "c"

          nodeBResult.outgoingRelationships.size shouldBe 1
          nodeBResult.outgoingRelationships[0].toNoteId shouldBe "c"
        }
      }

      describe("incoming link types") {
        it("should flip UNNAMED_WIKI_LINK_INCOMING and preserve traversal direction") {
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")

          // Only test the backward step - UNNAMED_WIKI_LINK_INCOMING from B to A
          val backwardStep =
            ArrivalStep(
              fromNoteId = "b",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK_INCOMING,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = null,
            )

          val backwardPath = ArrivalPath("a", listOf(backwardStep))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(noteA, true, listOf(backwardPath)),
                  GraphTraversalNode(noteB, false, emptyList()),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          // After flipping, the backward relationship B→A becomes A→B
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 1

          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          nodeAResult.outgoingRelationships.size shouldBe 1

          val bundledRel = nodeAResult.outgoingRelationships[0]
          bundledRel.fromNoteId shouldBe "a" // Flipped from original B→A
          bundledRel.toNoteId shouldBe "b" // Flipped from original B→A
          bundledRel.relationships.size shouldBe 1

          // Verify the relationship type and traversal direction
          val relationship = bundledRel.relationships[0]
          relationship.directedRelationshipType.type shouldBe RelationshipType.UNNAMED_WIKI_LINK
          relationship.directedRelationshipType.traversalDirection shouldBe TraversalDirection.BACKWARD

          // Node B should have no outgoing relationships
          val nodeBResult = result.nodes.find { it.note.id == "b" }!!
          nodeBResult.outgoingRelationships.size shouldBe 0
        }
      }

      describe("empty relationship scenarios") {
        it("should handle isolated node with no connections gracefully") {
          val isolatedNote = createMockNote("isolated", "Isolated")

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = isolatedNote,
                    isOriginNote = true,
                    arrivalPaths = emptyList(),
                  ),
                ),
              metadata = GraphTraversalMetadata(1, 50),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 1

          val isolatedResult = result.nodes[0]
          isolatedResult.outgoingRelationships.size shouldBe 0
          isolatedResult.shortestDistanceFromOrigin shouldBe 0
        }
      }

      describe("mixed link types in bidirectional relationships") {
        it("should create separate BundledRelationship objects for different link types") {
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")

          val stepABNamed =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.NAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = null,
            )

          val stepBAUnnamed =
            ArrivalStep(
              fromNoteId = "b",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = null,
            )

          val pathToB = ArrivalPath("a", listOf(stepABNamed))
          val pathBackToA = ArrivalPath("a", listOf(stepABNamed, stepBAUnnamed))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(noteA, true, listOf(pathBackToA)),
                  GraphTraversalNode(noteB, false, listOf(pathToB)),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          // Should have two separate BundledRelationship objects with different link types
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 2

          val aToBRel = allOutgoingRels.find { it.fromNoteId == "a" && it.toNoteId == "b" }!!
          val bToARel = allOutgoingRels.find { it.fromNoteId == "b" && it.toNoteId == "a" }!!

          aToBRel.relationships[0].directedRelationshipType shouldBe
            DirectedRelationshipType(RelationshipType.NAMED_WIKI_LINK, TraversalDirection.FORWARD)
          bToARel.relationships[0].directedRelationshipType shouldBe
            DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.FORWARD)
        }
      }

      describe("wiki-link with incoming backlink scenario") {
        it("should handle A -wiki-link> B and B -incoming-wiki-link> A correctly") {
          val noteA = createMockNote("a", "A")
          val noteB = createMockNote("b", "B")
          val evaluatedLinkAB = createMockEvaluatedNoteLink("a-to-b-wikilink")
          val evaluatedLinkBA = createMockEvaluatedNoteLink("b-to-a-backlink")

          // A has a forward wiki-link to B
          val stepAtoB =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "b",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLinkAB,
            )

          // B has an incoming wiki-link from A (this represents the backlink traversal)
          val stepBtoA =
            ArrivalStep(
              fromNoteId = "b", // When traversing backwards, the step is from B to A
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK_INCOMING,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = evaluatedLinkBA,
            )

          val arrivalPathToB =
            ArrivalPath(
              originNoteId = "a",
              steps = listOf(stepAtoB),
            )

          // When we traverse backward from B to A (following the backlink)
          val arrivalPathBackToA =
            ArrivalPath(
              originNoteId = "a",
              steps = listOf(stepAtoB, stepBtoA),
            )

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(
                    note = noteA,
                    isOriginNote = true,
                    arrivalPaths = listOf(arrivalPathBackToA), // A can be reached via round trip
                  ),
                  GraphTraversalNode(
                    note = noteB,
                    isOriginNote = false,
                    arrivalPaths = listOf(arrivalPathToB),
                  ),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 2

          // After flipping, both relationships should be bundled as A->B
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 1

          // A should have outgoing relationship to B containing both forward and backward (flipped)
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          nodeAResult.outgoingRelationships.size shouldBe 1
          val aToBRel = nodeAResult.outgoingRelationships[0]
          aToBRel.fromNoteId shouldBe "a"
          aToBRel.toNoteId shouldBe "b"
          aToBRel.relationships.size shouldBe 2 // Both forward and backward (flipped)

          // Verify we have both traversal directions
          val forwardRel =
            aToBRel.relationships.find {
              it.directedRelationshipType.traversalDirection == TraversalDirection.FORWARD
            }!!
          val backwardRel =
            aToBRel.relationships.find {
              it.directedRelationshipType.traversalDirection == TraversalDirection.BACKWARD
            }!!

          forwardRel.directedRelationshipType.type shouldBe RelationshipType.UNNAMED_WIKI_LINK
          forwardRel.evaluatedNoteLink shouldBe evaluatedLinkAB

          backwardRel.directedRelationshipType.type shouldBe RelationshipType.UNNAMED_WIKI_LINK
          backwardRel.evaluatedNoteLink shouldBe evaluatedLinkBA

          // B should have no outgoing relationships
          val nodeBResult = result.nodes.find { it.note.id == "b" }!!
          nodeBResult.outgoingRelationships.size shouldBe 0
        }
      }

      describe("forward/backward relationship deduplication") {
        it("should drop backward relationship when forward relationship exists for same EvaluatedNoteLink") {
          val noteA = createMockNote("a", "A")
          val noteC = createMockNote("c", "C")
          // Same EvaluatedNoteLink instance used for both forward and backward steps
          val sharedEvaluatedLink = createMockEvaluatedNoteLink("c-to-a-shared")

          // Forward step: C → A (note-C has [[note-A]] in its content)
          val forwardStep =
            ArrivalStep(
              fromNoteId = "c",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = sharedEvaluatedLink,
            )

          // Backward step: A → C (discovered when traversing back from A to C)
          val backwardStep =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "c",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK_INCOMING,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = sharedEvaluatedLink, // Same EvaluatedNoteLink instance
            )

          val forwardPath = ArrivalPath("origin", listOf(forwardStep))
          val backwardPath = ArrivalPath("origin", listOf(backwardStep))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(noteA, true, listOf(backwardPath)),
                  GraphTraversalNode(noteC, false, listOf(forwardPath)),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 2

          // Should have only one bundled relationship: C → A (forward)
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 1

          // The single relationship should be the forward one (C → A)
          val forwardRel = allOutgoingRels[0]
          forwardRel.fromNoteId shouldBe "c"
          forwardRel.toNoteId shouldBe "a"
          forwardRel.relationships.size shouldBe 1
          forwardRel.relationships[0].directedRelationshipType shouldBe
            DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.FORWARD)

          // Node C should have the outgoing relationship
          val nodeCResult = result.nodes.find { it.note.id == "c" }!!
          nodeCResult.outgoingRelationships.size shouldBe 1
          nodeCResult.outgoingRelationships[0].toNoteId shouldBe "a"

          // Node A should have NO outgoing relationships (backward relationship was dropped)
          val nodeAResult = result.nodes.find { it.note.id == "a" }!!
          nodeAResult.outgoingRelationships.size shouldBe 0
        }

        it("should keep both relationships when they have different EvaluatedNoteLink instances") {
          val noteA = createMockNote("a", "A")
          val noteC = createMockNote("c", "C")
          // Different EvaluatedNoteLink instances
          val forwardEvaluatedLink = createMockEvaluatedNoteLink("c-to-a-forward")
          val backwardEvaluatedLink = createMockEvaluatedNoteLink("a-to-c-backward")

          val forwardStep =
            ArrivalStep(
              fromNoteId = "c",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = forwardEvaluatedLink,
            )

          val backwardStep =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "c",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK_INCOMING,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = backwardEvaluatedLink, // Different EvaluatedNoteLink instance
            )

          val forwardPath = ArrivalPath("origin", listOf(forwardStep))
          val backwardPath = ArrivalPath("origin", listOf(backwardStep))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(noteA, true, listOf(backwardPath)),
                  GraphTraversalNode(noteC, false, listOf(forwardPath)),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 2

          // After flipping, both relationships should be bundled as C → A
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 1

          // Should have one bundled relationship C → A with both forward and backward (flipped)
          val cToARel = allOutgoingRels.find { it.fromNoteId == "c" && it.toNoteId == "a" }!!
          cToARel.relationships.size shouldBe 2

          // Check both relationships
          val forwardRel = cToARel.relationships.find { it.evaluatedNoteLink == forwardEvaluatedLink }!!
          val backwardRel = cToARel.relationships.find { it.evaluatedNoteLink == backwardEvaluatedLink }!!

          forwardRel.directedRelationshipType shouldBe
            DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.FORWARD)
          backwardRel.directedRelationshipType shouldBe
            DirectedRelationshipType(RelationshipType.UNNAMED_WIKI_LINK, TraversalDirection.BACKWARD)
        }

        it("should handle null EvaluatedNoteLink gracefully") {
          val noteA = createMockNote("a", "A")
          val noteC = createMockNote("c", "C")

          // Both steps have null EvaluatedNoteLink - should not be affected by deduplication
          val forwardStep =
            ArrivalStep(
              fromNoteId = "c",
              toNoteId = "a",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = null,
            )

          val backwardStep =
            ArrivalStep(
              fromNoteId = "a",
              toNoteId = "c",
              linkType = GraphLinkType.UNNAMED_WIKI_LINK_INCOMING,
              remainingDepthAtThisStep = 1,
              evaluatedNoteLink = null,
            )

          val forwardPath = ArrivalPath("origin", listOf(forwardStep))
          val backwardPath = ArrivalPath("origin", listOf(backwardStep))

          val traversalResult =
            GraphTraversalResult(
              nodes =
                listOf(
                  GraphTraversalNode(noteA, true, listOf(backwardPath)),
                  GraphTraversalNode(noteC, false, listOf(forwardPath)),
                ),
              metadata = GraphTraversalMetadata(2, 100),
            )

          val result = bundler.bundle(traversalResult)

          result.nodes.size shouldBe 2

          // After flipping, both relationships should be bundled as C → A
          val allOutgoingRels = result.nodes.flatMap { it.outgoingRelationships }
          allOutgoingRels.size shouldBe 1

          val cToARel = allOutgoingRels.find { it.fromNoteId == "c" && it.toNoteId == "a" }!!
          cToARel.relationships.size shouldBe 2 // Both forward and backward (flipped)

          // Check both relationships have correct traversal directions
          val directions = cToARel.relationships.map { it.directedRelationshipType.traversalDirection }.toSet()
          directions shouldBe setOf(TraversalDirection.FORWARD, TraversalDirection.BACKWARD)

          // Both should be UNNAMED_WIKI_LINK type
          cToARel.relationships.forEach { rel ->
            rel.directedRelationshipType.type shouldBe RelationshipType.UNNAMED_WIKI_LINK
          }
        }
      }
    }
  })
