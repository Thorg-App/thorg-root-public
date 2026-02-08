package com.thorg.core.graph.bundler

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.bundler.data.RelationshipType
import com.thorg.core.graph.bundler.data.TraversalDirection
import com.thorg.core.graph.bundler.impl.RelationshipBundlerImpl
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import com.thorg.core.graph.traverserL1.data.JourneyDepths
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class RelationshipBundlerIntegTest :
  ThorgKernelDescribeSpec({

    describe("RelationshipBundler").config(isIntegTestEnabled()) {

      describe("Basic relationship bundling") {
        // Setup simple graph: Origin -> A -> B, Origin -> A (multiple link types)
        val origin =
          kernel.testNoteFactory.createTestNote(
            "BundlerTest.Origin",
            "[[BundlerTest.A]]\n![[BundlerTest.A]]",
          )

        val nodeA =
          kernel.testNoteFactory.createTestNote(
            "BundlerTest.A",
            "[[BundlerTest.B]]",
          )

        val nodeB =
          kernel.testNoteFactory.createTestNote(
            "BundlerTest.B",
            "Content of node B",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performBasicTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 2,
                    embed = 2,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val traversalResult = performBasicTraversal(origin.note.id)
        val bundler = RelationshipBundlerImpl()
        val bundledResult = bundler.bundle(traversalResult)

        it("should have expected number of nodes") {
          bundledResult.nodes shouldHaveSize 3
        }

        it("should include all expected nodes") {
          bundledResult.nodes.map { it.note.id }.shouldContain(origin.note.id)
          bundledResult.nodes.map { it.note.id }.shouldContain(nodeA.note.id)
          bundledResult.nodes.map { it.note.id }.shouldContain(nodeB.note.id)
        }

        describe("Origin node bundled relationships") {
          val originNode = bundledResult.nodes.find { it.note.id == origin.note.id }

          it("should have origin node") {
            originNode shouldNotBe null
          }

          it("should be marked as origin") {
            originNode!!.isOriginNote shouldBe true
          }

          it("should have shortest distance 0") {
            originNode!!.shortestDistanceFromOrigin shouldBe 0
          }

          it("should have outgoing relationships to A") {
            originNode!!.outgoingRelationships shouldHaveSize 1
            originNode.outgoingRelationships[0].toNoteId shouldBe nodeA.note.id
          }

          it("should have some outgoing relationships") {
            val outgoingFromOrigin = originNode!!.outgoingRelationships[0]

            outgoingFromOrigin.relationships.size shouldBe 2 // Should have both wikilink and embed
          }
        }

        describe("Node A bundled relationships") {
          val nodeAResult = bundledResult.nodes.find { it.note.id == nodeA.note.id }

          it("should have node A") {
            nodeAResult shouldNotBe null
          }

          it("should not be marked as origin") {
            nodeAResult!!.isOriginNote shouldBe false
          }

          it("should have shortest distance 1") {
            nodeAResult!!.shortestDistanceFromOrigin shouldBe 1
          }

          it("should have outgoing relationships to B") {
            nodeAResult!!.outgoingRelationships shouldHaveSize 1
            nodeAResult.outgoingRelationships[0].toNoteId shouldBe nodeB.note.id
          }
        }

        describe("Node B bundled relationships") {
          val nodeBResult = bundledResult.nodes.find { it.note.id == nodeB.note.id }

          it("should have node B") {
            nodeBResult shouldNotBe null
          }

          it("should have shortest distance 2") {
            nodeBResult!!.shortestDistanceFromOrigin shouldBe 2
          }

          it("should have no outgoing relationships") {
            nodeBResult!!.outgoingRelationships shouldHaveSize 0
          }
        }
      }

      describe("Multi-origin relationship bundling") {
        // Setup graph: OriginA -> X, OriginB -> X, X -> Y
        val originA =
          kernel.testNoteFactory.createTestNote(
            "MultiOriginBundler.OriginA",
            "[[MultiOriginBundler.X]]",
          )

        val originB =
          kernel.testNoteFactory.createTestNote(
            "MultiOriginBundler.OriginB",
            "[[MultiOriginBundler.X]]",
          )

        val nodeX =
          kernel.testNoteFactory.createTestNote(
            "MultiOriginBundler.X",
            "[[MultiOriginBundler.Y]]",
          )

        val nodeY =
          kernel.testNoteFactory.createTestNote(
            "MultiOriginBundler.Y",
            "Content of node Y",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performMultiOriginTraversal() =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originA.note.id, originB.note.id),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 2,
                    embed = 0,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val traversalResult = performMultiOriginTraversal()
        val bundler = RelationshipBundlerImpl()
        val bundledResult = bundler.bundle(traversalResult)

        it("should have expected number of nodes") {
          bundledResult.nodes shouldHaveSize 4
        }

        describe("Multiple origins behavior") {
          it("should mark both origins correctly") {
            val originANode = bundledResult.nodes.find { it.note.id == originA.note.id }
            val originBNode = bundledResult.nodes.find { it.note.id == originB.note.id }

            originANode shouldNotBe null
            originBNode shouldNotBe null

            originANode!!.isOriginNote shouldBe true
            originBNode!!.isOriginNote shouldBe true

            originANode.shortestDistanceFromOrigin shouldBe 0
            originBNode.shortestDistanceFromOrigin shouldBe 0
          }
        }

        describe("Node X with multiple incoming relationships") {
          val nodeXResult = bundledResult.nodes.find { it.note.id == nodeX.note.id }

          it("should have node X") {
            nodeXResult shouldNotBe null
          }

          it("should have shortest distance 1") {
            nodeXResult!!.shortestDistanceFromOrigin shouldBe 1
          }

          it("should have single outgoing relationship to Y") {
            nodeXResult!!.outgoingRelationships shouldHaveSize 1
            nodeXResult.outgoingRelationships[0].toNoteId shouldBe nodeY.note.id
          }
        }

        describe("Node Y reachable from multiple origins") {
          val nodeYResult = bundledResult.nodes.find { it.note.id == nodeY.note.id }

          it("should have node Y") {
            nodeYResult shouldNotBe null
          }

          it("should have shortest distance 2") {
            nodeYResult!!.shortestDistanceFromOrigin shouldBe 2
          }
        }
      }

      describe("Shortest distance calculation with multiple paths") {
        // Setup graph: Origin -> A -> C, Origin -> B -> C (different path lengths)
        val origin =
          kernel.testNoteFactory.createTestNote(
            "ShortestDistTest.Origin",
            "[[ShortestDistTest.A]]\n![[ShortestDistTest.B]]",
          )

        val nodeA =
          kernel.testNoteFactory.createTestNote(
            "ShortestDistTest.A",
            "[[ShortestDistTest.C]]",
          )

        val nodeB =
          kernel.testNoteFactory.createTestNote(
            "ShortestDistTest.B",
            "![[ShortestDistTest.Intermediate]]\n[[ShortestDistTest.C]]",
          )

        val intermediate =
          kernel.testNoteFactory.createTestNote(
            "ShortestDistTest.Intermediate",
            "[[ShortestDistTest.C]]",
          )

        val nodeC =
          kernel.testNoteFactory.createTestNote(
            "ShortestDistTest.C",
            "Content of node C",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performShortestDistTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 3,
                    embed = 3,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val traversalResult = performShortestDistTraversal(origin.note.id)
        val bundler = RelationshipBundlerImpl()
        val bundledResult = bundler.bundle(traversalResult)

        it("should calculate shortest distance correctly") {
          val nodeCResult = bundledResult.nodes.find { it.note.id == nodeC.note.id }
          nodeCResult shouldNotBe null

          // Node C should have shortest distance 2 (via Origin -> A -> C)
          // even though there's also a longer path (Origin -> B -> Intermediate -> C = 3 steps)
          nodeCResult!!.shortestDistanceFromOrigin shouldBe 2
        }

        it("should have outgoing relationships from A, B, and Intermediate to C") {
          val nodeAResult = bundledResult.nodes.find { it.note.id == nodeA.note.id }
          val nodeBResult = bundledResult.nodes.find { it.note.id == nodeB.note.id }
          val intermediateResult = bundledResult.nodes.find { it.note.id == intermediate.note.id }

          nodeAResult shouldNotBe null
          nodeBResult shouldNotBe null
          intermediateResult shouldNotBe null

          // A should have outgoing relationship to C
          nodeAResult!!.outgoingRelationships.any { it.toNoteId == nodeC.note.id } shouldBe true

          // B should have outgoing relationship to C
          nodeBResult!!.outgoingRelationships.any { it.toNoteId == nodeC.note.id } shouldBe true

          // Intermediate should have outgoing relationship to C
          intermediateResult!!.outgoingRelationships.any { it.toNoteId == nodeC.note.id } shouldBe true
        }
      }

      describe("Forward/backward relationship deduplication") {
        // Test case from documentation: Origin →embed note-A, Origin →wl note-B, note-B →wl note-C, note-C →wl note-A
        // Should drop note-A →backlink note-C and keep only note-C →wl note-A
        val origin =
          kernel.testNoteFactory.createTestNote(
            "ForwardBackwardDedup.Origin",
            "![[ForwardBackwardDedup.A]]\\n[[ForwardBackwardDedup.B]]", // embed A, wikilink B
          )

        val noteA =
          kernel.testNoteFactory.createTestNote(
            "ForwardBackwardDedup.A",
            "Content of note A",
          )

        val noteB =
          kernel.testNoteFactory.createTestNote(
            "ForwardBackwardDedup.B",
            "[[ForwardBackwardDedup.C]]", // wikilink to C
          )

        val noteC =
          kernel.testNoteFactory.createTestNote(
            "ForwardBackwardDedup.C",
            "[[ForwardBackwardDedup.A]]", // wikilink to A
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performForwardBackwardDedupTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 3, // Increased to ensure we can traverse Origin → B → C → A
                    embed = 2,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 2, // Increased to allow deeper backward traversal
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val traversalResult = performForwardBackwardDedupTraversal(origin.note.id)
        val bundler = RelationshipBundlerImpl()
        val bundledResult = bundler.bundle(traversalResult)

        it("should have expected number of nodes") {
          bundledResult.nodes shouldHaveSize 4 // Origin, A, B, C
        }

        it("should include all expected nodes") {
          bundledResult.nodes.map { it.note.id }.shouldContain(origin.note.id)
          bundledResult.nodes.map { it.note.id }.shouldContain(noteA.note.id)
          bundledResult.nodes.map { it.note.id }.shouldContain(noteB.note.id)
          bundledResult.nodes.map { it.note.id }.shouldContain(noteC.note.id)
        }

        it("should drop backward relationship A→C and keep forward relationship C→A") {
          val nodeAResult = bundledResult.nodes.find { it.note.id == noteA.note.id }!!
          val nodeCResult = bundledResult.nodes.find { it.note.id == noteC.note.id }!!

          // Node A should NOT have outgoing relationship to C (backward relationship dropped)
          nodeAResult.outgoingRelationships.none { it.toNoteId == noteC.note.id } shouldBe true

          // Node C should have outgoing relationship to A (forward relationship kept)
          nodeCResult.outgoingRelationships.any { it.toNoteId == noteA.note.id } shouldBe true

          // Verify the forward relationship is a regular wiki-link, not incoming
          val cToARel = nodeCResult.outgoingRelationships.find { it.toNoteId == noteA.note.id }!!
          cToARel.relationships.any {
            it.directedRelationshipType.type == RelationshipType.UNNAMED_WIKI_LINK &&
              it.directedRelationshipType.traversalDirection == TraversalDirection.FORWARD
          } shouldBe true
          // After flipping, there should be no INCOMING link types
          cToARel.relationships.all {
            it.directedRelationshipType.type in
              setOf(
                RelationshipType.UNNAMED_WIKI_LINK,
                RelationshipType.NAMED_WIKI_LINK,
                RelationshipType.EMBED,
                RelationshipType.HIERARCHY_DOWN,
              )
          } shouldBe true
        }

        it("should maintain other expected relationships") {
          val originResult = bundledResult.nodes.find { it.note.id == origin.note.id }!!
          val nodeBResult = bundledResult.nodes.find { it.note.id == noteB.note.id }!!

          // Origin should have relationships to A (embed) and B (wikilink)
          originResult.outgoingRelationships shouldHaveSize 2
          originResult.outgoingRelationships.map { it.toNoteId }.shouldContain(noteA.note.id)
          originResult.outgoingRelationships.map { it.toNoteId }.shouldContain(noteB.note.id)

          // B should have relationship to C
          nodeBResult.outgoingRelationships shouldHaveSize 1
          nodeBResult.outgoingRelationships[0].toNoteId shouldBe noteC.note.id
        }

        it("should calculate correct shortest distances") {
          val originResult = bundledResult.nodes.find { it.note.id == origin.note.id }!!
          val nodeAResult = bundledResult.nodes.find { it.note.id == noteA.note.id }!!
          val nodeBResult = bundledResult.nodes.find { it.note.id == noteB.note.id }!!
          val nodeCResult = bundledResult.nodes.find { it.note.id == noteC.note.id }!!

          originResult.shortestDistanceFromOrigin shouldBe 0
          nodeAResult.shortestDistanceFromOrigin shouldBe 1 // Origin → A (embed)
          nodeBResult.shortestDistanceFromOrigin shouldBe 1 // Origin → B (wikilink)
          nodeCResult.shortestDistanceFromOrigin shouldBe 2 // Origin → B → C
        }
      }
    }
  }, ThorgKernelDescribeSpecConfig.forIntegTest())
