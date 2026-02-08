package com.thorg.core.graph.traverserL1

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.ArrivalPath
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import com.thorg.core.graph.traverserL1.data.GraphTraversalNode
import com.thorg.core.graph.traverserL1.data.JourneyDepths
import com.thorg.core.graph.traverserL1.data.OriginExplorationRequest
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@OptIn(ExperimentalKotest::class)
class TraverserTraverseIntegTest :
  ThorgKernelDescribeSpec({

    describe("traverse API").config(isIntegTestEnabled()) {
      @AnchorPoint("anchor_point.SXS96fJ9l7ON1Yl2SCNn4Qzb")
      describe("[Test case: Hierarchy with Ancestors](thorg://notes/97pf31tzfjgszgjyfrjcevu)") {
        // Setup hierarchical structure: GrandParent -> Parent -> Origin -> Child1, Child2
        val grandParent =
          kernel.testNoteFactory.createTestNote(
            "HierarchyAncestors-GrandParent",
            "GrandParent content",
          )

        val parent =
          kernel.testNoteFactory.createTestNote(
            "HierarchyAncestors-GrandParent.Parent",
            "Parent content",
          )

        val origin =
          kernel.testNoteFactory.createTestNote(
            "HierarchyAncestors-GrandParent.Parent.Origin",
            "Origin node content",
          )

        val child1 =
          kernel.testNoteFactory.createTestNote(
            "HierarchyAncestors-GrandParent.Parent.Origin.Child1",
            "Child1 content",
          )

        val grandChild1 =
          kernel.testNoteFactory.createTestNote(
            "HierarchyAncestors-GrandParent.Parent.Origin.Child1.GrandChild1",
            "GrandChild1 content (this node should not be included in the result)",
          )

        val child2 =
          kernel.testNoteFactory.createTestNote(
            "HierarchyAncestors-GrandParent.Parent.Origin.Child2",
            "Child2 content",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performHierarchyTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = Int.MAX_VALUE, // Include all ancestors
                    hierarchyDown = 1, // Include direct children, BUT not ancestors.
                    unnamedWikiLink = 0,
                    embed = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performHierarchyTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + GrandParent (1) + Parent (1) + Child1 (1) + Child2 (1) = 5 total
          result.nodes shouldHaveSize 5
        }

        it("should include origin node") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
        }

        it("should include all ancestors with hierarchyUpForOrigins = MAX_VALUE") {
          result.nodes.map { it.note.id }.shouldContain(grandParent.note.id)
          result.nodes.map { it.note.id }.shouldContain(parent.note.id)
        }

        describe("Test inclusion of children") {
          describe("Child1") {
            val child1Node = result.nodes.find { it.note.id == child1.note.id }

            it("Child1 should be present in result") {
              child1Node shouldNotBe null
            }

            it("Child1 should have a single arrival path") {
              child1Node!!.arrivalPaths shouldHaveSize 1
            }

            it("Child1 arrival path should be as expected") {
              assertArrivalPathLinkTypes(
                child1Node!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.HIERARCHY_DOWN),
                ),
              )
            }
          }

          describe("Child2") {
            val child2Node = result.nodes.find { it.note.id == child2.note.id }

            it("Child2 should be present in result") {
              child2Node shouldNotBe null
            }

            it("Child2 should have a single arrival path") {
              child2Node!!.arrivalPaths shouldHaveSize 1
            }

            it("Child2 arrival path should be as expected") {
              assertArrivalPathLinkTypes(
                child2Node!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.HIERARCHY_DOWN),
                ),
              )
            }
          }
        }

        describe("should mark ancestors with HIERARCHY_UP in arrival steps") {
          it("parent arrival") {
            val parentNode = result.nodes.find { it.note.id == parent.note.id }

            assertArrivalPathLinkTypes(
              parentNode!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.HIERARCHY_UP),
              ),
            )
          }

          it("grandparent arrival") {
            val grandParentNode = result.nodes.find { it.note.id == grandParent.note.id }

            assertArrivalPathLinkTypes(
              grandParentNode!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.HIERARCHY_UP, GraphLinkType.HIERARCHY_UP),
              ),
            )
          }
        }
      }

      @AnchorPoint("anchor_point.BuRKz1T9rKoEo4avXqN3v9nw")
      describe("[exclusion due to depth of traversal](thorg://notes/g0ye4tftohtbpk3dgdtusj8)") {
        // Setup hierarchical structure with depth exclusions
        val grandParentNS =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.GrandParent_NS",
            "Content of grandparent that should not be shown",
          )

        val parent =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.GrandParent_NS.Parent",
            "[[ExclusionTest.LinkedFrom_Parent_NS]]",
          )

        val origin =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.GrandParent_NS.Parent.Origin",
            "![[ExclusionTest.Embed1]]",
          )

        val child =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.GrandParent_NS.Parent.Origin.Child",
            "[[ExclusionTest.LinkedFromChild_NS]]",
          )

        val grandChild1NS =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.GrandParent_NS.Parent.Origin.Child.GrandChild1_NS",
            "Content of grandchild that should not be shown",
          )

        // Embed chain
        val embed1 =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.Embed1",
            "![[ExclusionTest.Embed1A]]\n[[ExclusionTest.LinkedFrom_Embed1]]",
          )

        val embed1A =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.Embed1A",
            "[[ExclusionTest.LinkedFrom_Embed1A_NS]]",
          )

        // Wiki link targets
        val linkedFromEmbed1 =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.LinkedFrom_Embed1",
            "Content of LinkedFrom_Embed1",
          )

        val linkedFromEmbed1ANS =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.LinkedFrom_Embed1A_NS",
            "Content that should not be shown",
          )

        val linkedFromParentNS =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.LinkedFrom_Parent_NS",
            "Content that should not be shown",
          )

        val linkedFromChildNS =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.LinkedFromChild_NS",
            "Content that should not be shown",
          )

        // Backlink sources
        val linksToOrigin =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.LinksToOrigin",
            "[[ExclusionTest.GrandParent_NS.Parent.Origin]]",
          )

        val linksToEmbed1aNS =
          kernel.testNoteFactory.createTestNote(
            "ExclusionTest.LinksToEmbed1a_NS",
            "[[ExclusionTest.Embed1A]]",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performExclusionTraversal() =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(origin.note.id),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 1, // Include only Parent, not GrandParent_NS
                    hierarchyDown = 1, // Include only Child, not GrandChild1_NS
                    unnamedWikiLink = 1, // Include LinkedFrom_Embed1 but not LinkedFrom_Embed1A_NS
                    embed = 2, // Include Embed1 -> Embed1A chain
                    incomingUnnamedWikiLink = 1, // Include LinksToOrigin but not LinksToEmbed1a_NS
                    // Disable other incoming links for focused testing
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performExclusionTraversal()

        it("should have expected number of nodes (excluding depth-limited nodes)") {
          // Expected: Origin(1) + Parent(1) + Child(1) + Embed1(1) + Embed1A(1) + LinkedFrom_Embed1(1) + LinksToOrigin(1) = 7
          result.nodes shouldHaveSize 7
        }

        describe("Nodes within depth limits should be included") {
          it("should include core hierarchy nodes within depth") {
            result.nodes.map { it.note.id }.shouldContain(origin.note.id)
            result.nodes.map { it.note.id }.shouldContain(parent.note.id)
            result.nodes.map { it.note.id }.shouldContain(child.note.id)
          }

          it("should include embed chain nodes") {
            result.nodes.map { it.note.id }.shouldContain(embed1.note.id)
            result.nodes.map { it.note.id }.shouldContain(embed1A.note.id)
          }

          it("should include wiki link targets within depth") {
            result.nodes.map { it.note.id }.shouldContain(linkedFromEmbed1.note.id)
          }

          it("should include backlink sources within depth") {
            result.nodes.map { it.note.id }.shouldContain(linksToOrigin.note.id)
          }
        }

        describe("Nodes beyond depth limits should be excluded") {
          it("should exclude hierarchy nodes beyond depth limits") {
            result.nodes.find { it.note.id == grandParentNS.note.id } shouldBe null
            result.nodes.find { it.note.id == grandChild1NS.note.id } shouldBe null
          }

          it("should exclude wiki link targets beyond depth limits") {
            result.nodes.find { it.note.id == linkedFromEmbed1ANS.note.id } shouldBe null
            result.nodes.find { it.note.id == linkedFromParentNS.note.id } shouldBe null
            result.nodes.find { it.note.id == linkedFromChildNS.note.id } shouldBe null
          }

          it("should exclude backlink sources beyond depth limits") {
            result.nodes.find { it.note.id == linksToEmbed1aNS.note.id } shouldBe null
          }
        }

        describe("Depth configuration validation") {
          it("hierarchyUp=1 should include Parent but exclude GrandParent_NS") {
            result.nodes.map { it.note.id }.shouldContain(parent.note.id)
            result.nodes.find { it.note.id == grandParentNS.note.id } shouldBe null
          }

          it("hierarchyDown=1 should include Child but exclude GrandChild1_NS") {
            result.nodes.map { it.note.id }.shouldContain(child.note.id)
            result.nodes.find { it.note.id == grandChild1NS.note.id } shouldBe null
          }

          it("unnamedWikiLink=1 should include first-level targets but exclude second-level") {
            result.nodes.map { it.note.id }.shouldContain(linkedFromEmbed1.note.id)
            result.nodes.find { it.note.id == linkedFromEmbed1ANS.note.id } shouldBe null
          }

          it("embed=2 should include both levels of embed chain") {
            result.nodes.map { it.note.id }.shouldContain(embed1.note.id)
            result.nodes.map { it.note.id }.shouldContain(embed1A.note.id)
          }
        }
      }

      describe("[embed test case](thorg://notes/51wxyi2igs5z2fax6kvyhft)") {
        // Setup shared test data once
        val centralNote =
          kernel.testNoteFactory.createTestNote(
            "EmbedTraversal.CentralNote",
            "![[EmbedTraversal.Embed1]]",
          )

        val embed1 =
          kernel.testNoteFactory.createTestNote(
            "EmbedTraversal.Embed1",
            "Content of embed1\n![[EmbedTraversal.Embed1_1]]",
          )

        val linkedFrom =
          kernel.testNoteFactory.createTestNote(
            "EmbedTraversal.LinkedFromEmbed1_1",
            "Content of embed1\n![[EmbedTraversal.Embed1_1]]",
          )

        val embed1_1 =
          kernel.testNoteFactory.createTestNote(
            "EmbedTraversal.Embed1_1",
            "Content of embed1_1 [[EmbedTraversal.LinkedFromEmbed1_1]]",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performEmbedTraversal(centralNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(centralNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    embed = 10,
                    unnamedWikiLink = 1,
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0, // Only test embeds
                    // Disable backlinks to focus on forward traversal
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        it("should find correct number of embedded nodes") {
          val result = performEmbedTraversal(centralNote.note.id)
          result.nodes shouldHaveSize 4
        }

        it("should traverse first level embed correctly") {
          val result = performEmbedTraversal(centralNote.note.id)
          val embed1Node = result.nodes.find { it.note.id == embed1.note.id }
          embed1Node shouldNotBe null
          embed1Node!!.arrivalPaths shouldHaveSize 1
          embed1Node.arrivalPaths[0].steps[0].linkType shouldBe GraphLinkType.EMBED
        }

        it("should traverse nested embeds correctly") {
          val result = performEmbedTraversal(centralNote.note.id)
          val embed1_1Node = result.nodes.find { it.note.id == embed1_1.note.id }
          embed1_1Node shouldNotBe null
          embed1_1Node!!.arrivalPaths shouldHaveSize 1
          embed1_1Node.arrivalPaths[0].steps shouldHaveSize 2
          embed1_1Node.arrivalPaths[0].steps[1].linkType shouldBe GraphLinkType.EMBED
        }

        it("should include linked notes from embeds") {
          val result = performEmbedTraversal(centralNote.note.id)
          val linkedFromNode = result.nodes.find { it.note.id == linkedFrom.note.id }
          linkedFromNode shouldNotBe null
          linkedFromNode!!.arrivalPaths shouldHaveSize 1
          val arrivalPath1 = linkedFromNode.arrivalPaths[0]

          arrivalPath1.steps[0].linkType shouldBe GraphLinkType.EMBED
          arrivalPath1.steps[1].linkType shouldBe GraphLinkType.EMBED
          arrivalPath1.steps[2].linkType shouldBe GraphLinkType.UNNAMED_WIKI_LINK
        }
      }

      @AnchorPoint("anchor_point.G7EPXAUui4gG8wStejiH3rjH")
      describe("[Test case: cross-relationship-stopping](thorg://notes/r4uhx1g6xqertl1ylhq4hnu)") {
        // Setup graph: Origin -> A (via embed AND wiki-link), A -> B (via embed), A -> C (via wiki-link)
        val origin =
          kernel.testNoteFactory.createTestNote(
            "CrossRelStop.Origin",
            "![[CrossRelStop.A]]\n[[CrossRelStop.A]]",
          )

        val nodeA =
          kernel.testNoteFactory.createTestNote(
            "CrossRelStop.A",
            "![[CrossRelStop.B]]\n[[CrossRelStop.C]]",
          )

        val nodeB =
          kernel.testNoteFactory.createTestNote(
            "CrossRelStop.B",
            "Content of node B",
          )

        val nodeC =
          kernel.testNoteFactory.createTestNote(
            "CrossRelStop.C",
            "Content of node C",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performCrossRelStopTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 10,
                    embed = 10,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performCrossRelStopTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + A (1) + B (1) + C (1) = 4 total
          result.nodes shouldHaveSize 4
        }

        it("should include all expected nodes") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeA.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeB.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeC.note.id)
        }

        describe("Node A arrival paths") {
          val nodeAResult = result.nodes.find { it.note.id == nodeA.note.id }

          it("Node A should be present") {
            nodeAResult shouldNotBe null
          }

          it("Node A should have 4 arrival paths (direct embed, direct wiki-link, and backlinks)") {
            nodeAResult!!.arrivalPaths shouldHaveSize 2
          }

          it("Node A arrival paths should contain direct links and backlinks") {
            assertArrivalPathLinkTypes(
              nodeAResult!!.arrivalPaths,
              listOf(
                // Direct paths
                listOf(GraphLinkType.EMBED),
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }

        describe("Cross-relationship stopping validation") {
          it("Node B should have exactly 1 arrival path (cross-relationship stopping)") {
            val nodeBResult = result.nodes.find { it.note.id == nodeB.note.id }
            nodeBResult shouldNotBe null
            nodeBResult!!.arrivalPaths shouldHaveSize 1

            // Node B should be reached via: Origin -> A (embed) -> B (embed)
            // OR Origin -> A (wiki-link) -> B (embed)
            // But NOT both paths due to cross-relationship stopping
            assertEitherPathAcceptable(
              nodeBResult.arrivalPaths,
              listOf(
                listOf(GraphLinkType.EMBED, GraphLinkType.EMBED),
                listOf(GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.EMBED),
              ),
            )
          }

          it("Node C should have exactly 1 arrival path") {
            val nodeCResult = result.nodes.find { it.note.id == nodeC.note.id }
            nodeCResult shouldNotBe null
            nodeCResult!!.arrivalPaths shouldHaveSize 1

            // Node C should be reached via: Origin -> A (embed) -> C (wiki-link)
            // OR Origin -> A (wiki-link) -> C (wiki-link)
            // But NOT both paths due to cross-relationship stopping
            assertEitherPathAcceptable(
              nodeCResult.arrivalPaths,
              listOf(
                listOf(GraphLinkType.EMBED, GraphLinkType.UNNAMED_WIKI_LINK),
                listOf(GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }
      }

      @AnchorPoint("anchor_point.85by9ZlhUhvPKhjBKd3Y5081")
      describe("[Test case against visitation marking preventing embed traversal](thorg://notes/spgue8056etqaz6r2l1a2pb)") {
        // Setup graph: CentralNode -> Embed1 (embed) -> Embed1A (embed), Embed1 -> Embed2 (wl)
        //              CentralNode -> Embed2 (embed) -> Embed2A (embed), Embed2 -> Embed1 (wl)
        val centralNode =
          kernel.testNoteFactory.createTestNote(
            "VisitationTest.CentralNode",
            "![[VisitationTest.Embed1]]\n![[VisitationTest.Embed2]]",
          )

        val embed1 =
          kernel.testNoteFactory.createTestNote(
            "VisitationTest.Embed1",
            "![[VisitationTest.Embed1A]]\n[[VisitationTest.Embed2]]",
          )

        val embed1A =
          kernel.testNoteFactory.createTestNote(
            "VisitationTest.Embed1A",
            "Content of Embed1A",
          )

        val embed2 =
          kernel.testNoteFactory.createTestNote(
            "VisitationTest.Embed2",
            "![[VisitationTest.Embed2A]]\n[[VisitationTest.Embed1]]",
          )

        val embed2A =
          kernel.testNoteFactory.createTestNote(
            "VisitationTest.Embed2A",
            "Content of Embed2A",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performVisitationTest(centralNodeId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(centralNodeId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    embed = 2, // Deep embed traversal
                    unnamedWikiLink = 1, // Shallow wiki link traversal
                    // Enable backlinks to test the cross-relationship scenario
                    incomingEmbed = 0,
                    incomingUnnamedWikiLink = 0,
                    incomingNamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performVisitationTest(centralNode.note.id)

        it("should have expected number of nodes") {
          // Expected: CentralNode (1) + Embed1 (1) + Embed1A (1) + Embed2 (1) + Embed2A (1) = 5 total
          result.nodes shouldHaveSize 5
        }

        it("should include all expected nodes") {
          result.nodes.map { it.note.id }.shouldContain(centralNode.note.id)
          result.nodes.map { it.note.id }.shouldContain(embed1.note.id)
          result.nodes.map { it.note.id }.shouldContain(embed1A.note.id)
          result.nodes.map { it.note.id }.shouldContain(embed2.note.id)
          result.nodes.map { it.note.id }.shouldContain(embed2A.note.id)
        }

        describe("Deep embed traversal validation") {
          it("Embed1A should be reachable via direct embed path") {
            val embed1AResult = result.nodes.find { it.note.id == embed1A.note.id }
            embed1AResult shouldNotBe null

            assertArrivalPathLinkTypes(
              embed1AResult!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.EMBED, GraphLinkType.EMBED),
              ),
            )
          }

          it("Embed2A should be reachable via direct embed path despite wiki link cycle") {
            val embed2AResult = result.nodes.find { it.note.id == embed2A.note.id }
            embed2AResult shouldNotBe null

            assertArrivalPathLinkTypes(
              embed2AResult!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.EMBED, GraphLinkType.EMBED),
              ),
            )
          }
        }

        describe("Cross-relationship visitation behavior") {
          it("Embed2 should be reachable via both embed and wiki-link paths") {
            val embed2Result = result.nodes.find { it.note.id == embed2.note.id }
            embed2Result shouldNotBe null

            assertArrivalPathLinkTypes(
              embed2Result!!.arrivalPaths,
              listOf(
                // Direct embed path
                listOf(GraphLinkType.EMBED),
                // Wiki link path
                listOf(GraphLinkType.EMBED, GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }
      }

      /** [Test case: Basic Multi-Origin](thorg://notes/6lmyv6ie8rs9fus76ddzadd) */
      @AnchorPoint("anchor_point.p4C47O7kqwieTQm6jIkY31v5")
      describe("[Test case: Basic Multi-Origin](thorg://notes/6lmyv6ie8rs9fus76ddzadd)") {
        // Setup graph: Origin A -> X, Y; Origin B -> Y, W; X -> Origin B; Y -> Z
        val originA =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.OriginA",
            "[[BasicMultiOrigin.X]]\n[[BasicMultiOrigin.U]]",
          )

        val originB =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.OriginB",
            "[[BasicMultiOrigin.Y]]\n[[BasicMultiOrigin.W]]",
          )

        val nodeU =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.U",
            "[[BasicMultiOrigin.Y]]",
          )

        val nodeX =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.X",
            "[[BasicMultiOrigin.OriginB]]",
          )

        val nodeY =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.Y",
            "[[BasicMultiOrigin.Z]]",
          )

        val nodeW =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.W",
            "Content of node W",
          )

        val nodeZ =
          kernel.testNoteFactory.createTestNote(
            "BasicMultiOrigin.Z",
            "Content of node Z",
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
                    unnamedWikiLink = 3,
                    embed = 0,
                    // Disable incoming links for focused assertions
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performMultiOriginTraversal()

        it("should have expected number of nodes") {
          // Should include: OriginA (1) + OriginB (1) + U (1) + X (1) + Y (1) + W (1) + Z (1) = 6 total
          result.nodes shouldHaveSize 7
        }

        it("should include all expected nodes") {
          result.nodes.map { it.note.id }.shouldContain(originA.note.id)
          result.nodes.map { it.note.id }.shouldContain(originB.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeX.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeY.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeW.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeZ.note.id)
        }

        describe("Origin node behavior") {
          it("Origin A should have empty arrival path (starting point)") {
            val originAResult = result.nodes.find { it.note.id == originA.note.id }
            originAResult shouldNotBe null
            originAResult!!.arrivalPaths shouldHaveSize 1
            originAResult.arrivalPaths[0].steps shouldHaveSize 0
          }

          it("Origin B should have both empty path (origin) and A->X->B path") {
            val originBResult = result.nodes.find { it.note.id == originB.note.id }
            originBResult shouldNotBe null
            originBResult!!.arrivalPaths shouldHaveSize 2

            assertArrivalPathLinkTypes(
              originBResult.arrivalPaths,
              listOf(
                // Empty path as origin
                emptyList(),
                // Path from A via X
                listOf(GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }

        describe("Cross-origin stopping validation") {
          it("Node X should only be explored from Origin A (A->X->B recorded but B not explored further)") {
            val nodeXResult = result.nodes.find { it.note.id == nodeX.note.id }
            nodeXResult shouldNotBe null
            nodeXResult!!.arrivalPaths shouldHaveSize 1

            assertArrivalPathLinkTypes(
              nodeXResult.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }

        describe("Multiple arrival paths from different origins") {
          it("Node Y should have paths from both origins") {
            val nodeYResult = result.nodes.find { it.note.id == nodeY.note.id }
            nodeYResult shouldNotBe null
            nodeYResult!!.arrivalPaths shouldHaveSize 2

            assertArrivalPathLinkTypes(
              nodeYResult.arrivalPaths,
              listOf(
                // Direct from Origin A
                listOf(GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.UNNAMED_WIKI_LINK),
                // Direct from Origin B
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }

          describe("Node Z should be reachable") {
            val nodeZResult = result.nodes.find { it.note.id == nodeZ.note.id }

            it("Node Z should be reachable") {
              nodeZResult shouldNotBe null
            }

            it("Node Z last step should be a wiki link from Y") {
              nodeZResult!!.assertLastStep(
                LastStepArrival(
                  GraphLinkType.UNNAMED_WIKI_LINK,
                  nodeY.note.id,
                ),
              )
            }

            it("Node Z should have 1 arrival path (anti-duplicate filtering keeps shorter path)") {
              nodeZResult!!.assertArrivalPathLinkTypes(
                listOf(
                  listOf(GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.UNNAMED_WIKI_LINK),
                ),
              )
            }

            it("Node Z arrival paths should match expected traversal (shorter path only)") {

              nodeZResult!!.assertArrivalPathSteps(
                listOf(
                  ArrivalAssertionPath(
                    steps =
                      listOf(
                        ArrivalAssertionStep(
                          fromNameContains = "B",
                          graphLinkType = GraphLinkType.UNNAMED_WIKI_LINK,
                          toNameContains = "Y",
                        ),
                        ArrivalAssertionStep(
                          fromNameContains = "Y",
                          graphLinkType = GraphLinkType.UNNAMED_WIKI_LINK,
                          toNameContains = "Z",
                        ),
                      ),
                  ),
                ),
                kernel,
              )
            }
          }
        }

        describe("Origin-specific exploration") {
          it("Node W should only be reachable from Origin B") {
            val nodeWResult = result.nodes.find { it.note.id == nodeW.note.id }
            nodeWResult shouldNotBe null
            nodeWResult!!.arrivalPaths shouldHaveSize 1

            assertArrivalPathLinkTypes(
              nodeWResult.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }
      }

      @AnchorPoint("anchor_point.ITcP4Tv5C1gnoZqnlaMAXPJd")
      describe("[Test case: Large Test Graph-1 with Node Presence/Absence](thorg://notes/u4jtjklmjx4uug1x3z5q05g)") {
        // Core hierarchy: Ancestor -> Parent -> CentralNote -> ChildNote1, ChildNote2
        val ancestor =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Ancestor",
            "Content of ancestor",
          )

        val parent =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Ancestor.Parent",
            "[[LargerTestGraph1.BD_NotShown_LinkedFromParent]]\n![[LargerTestGraph1.BD_NotShown_EmbedFromParent]]",
          )

        val centralNote =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Ancestor.Parent.CentralNote",
            "![[LargerTestGraph1.Embed1]]",
          )

        val childNote1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Ancestor.Parent.CentralNote.ChildNote1",
            "[[LargerTestGraph1.Ancestor.Parent.CentralNote]]\n[[LargerTestGraph1.BD_NotShown_LinkedFromChild1]]\n![[LargerTestGraph1.BD_NotShown_EmbedFromChild1]]",
          )

        val childNote2 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Ancestor.Parent.CentralNote.ChildNote2",
            "Content of child2",
          )

        // Embed chain: CentralNote -> Embed1 -> Embed1_1
        val embed1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Embed1",
            "![[LargerTestGraph1.Embed1_1]]\n[[LargerTestGraph1.LinkedFromEmbed1A]]\n[[LargerTestGraph1.LinkedFromEmbed1B]]",
          )

        val embed1_1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Embed1_1",
            "[[LargerTestGraph1.LinkedFromEmbed1_1]]",
          )

        // Wiki link targets from embeds
        val linkedFromEmbed1A =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinkedFromEmbed1A",
            "[[LargerTestGraph1.Ancestor.Parent.CentralNote]]\n![[LargerTestGraph1.BD_NotShown_EmbedFrom_LinkedFromEmbed1A]]",
          )

        val linkedFromEmbed1B =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinkedFromEmbed1B",
            "Content of LinkedFromEmbed1B",
          )

        val linkedFromEmbed1_1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinkedFromEmbed1_1",
            "Content of LinkedFromEmbed1_1",
          )

        // Backlink sources (these link TO the main graph)
        val linksToCentral1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinksToCentral1",
            "[[LargerTestGraph1.Ancestor.Parent.CentralNote]]\n[[LargerTestGraph1.BD_NotShown_LinkedFromLinksToCentral1]]\n![[LargerTestGraph1.BD_NotShown_EmbedFrom_LinksToCentral1]]",
          )

        val linksToCentral2 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinksToCentral2",
            "[[LargerTestGraph1.Ancestor.Parent.CentralNote]]",
          )

        val linksToEmbed1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinksToEmbed1",
            "[[LargerTestGraph1.Embed1]]",
          )

        val linksToEmbed1_1_A =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinksToEmbed1_1_A",
            "[[LargerTestGraph1.Embed1_1]]",
          )

        val linksToEmbed1_1_B =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.LinksToEmbed1_1_B",
            "[[LargerTestGraph1.Embed1_1]]",
          )

        // BD_NotShown nodes - these should NOT appear in results
        val bdNotShownLinkedFromParent =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_LinkedFromParent",
            "Content that should not be shown",
          )

        val bdNotShownEmbedFromParent =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_EmbedFromParent",
            "Content that should not be shown",
          )

        val bdNotShownEmbedsParent =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_EmbedsParent",
            "![[LargerTestGraph1.Ancestor.Parent]]",
          )

        val bdNotShownLinkedFromChild1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_LinkedFromChild1",
            "Content that should not be shown",
          )

        val bdNotShownEmbedFromChild1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_EmbedFromChild1",
            "Content that should not be shown",
          )

        val bdNotShownGrandChild1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.Ancestor.Parent.CentralNote.ChildNote1.BD_NotShown_GrandChild1",
            "Content that should not be shown",
          )

        val bdNotShownEmbedsChildNote1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_EmbedsChildNote1",
            "![[LargerTestGraph1.Ancestor.Parent.CentralNote.ChildNote1]]",
          )

        val bdNotShownLinkedFromLinksToCentral1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_LinkedFromLinksToCentral1",
            "Content that should not be shown",
          )

        val bdNotShownEmbedFromLinksToCentral1 =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_EmbedFrom_LinksToCentral1",
            "Content that should not be shown",
          )

        val bdNotShownEmbedFromLinkedFromEmbed1A =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_EmbedFrom_LinkedFromEmbed1A",
            "Content that should not be shown",
          )

        val bdNotShownLinksToLinkedFromEmbed1A =
          kernel.testNoteFactory.createTestNote(
            "LargerTestGraph1.BD_NotShown_LinksTo_LinkedFromEmbed1A",
            "[[LargerTestGraph1.LinkedFromEmbed1A]]",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performLargeGraphTraversal() =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(centralNote.note.id),
                allowedJourneyDepths = JourneyDepths(),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performLargeGraphTraversal()

        describe("Expected nodes should be present") {
          it("should include core hierarchy nodes") {
            result.nodes.map { it.note.id }.shouldContain(centralNote.note.id)
            result.nodes.map { it.note.id }.shouldContain(ancestor.note.id)
            result.nodes.map { it.note.id }.shouldContain(parent.note.id)
            result.nodes.map { it.note.id }.shouldContain(childNote1.note.id)
            result.nodes.map { it.note.id }.shouldContain(childNote2.note.id)
          }

          it("should include embed chain nodes") {
            result.nodes.map { it.note.id }.shouldContain(embed1.note.id)
            result.nodes.map { it.note.id }.shouldContain(embed1_1.note.id)
            result.nodes.map { it.note.id }.shouldContain(linkedFromEmbed1A.note.id)
            result.nodes.map { it.note.id }.shouldContain(linkedFromEmbed1B.note.id)
            result.nodes.map { it.note.id }.shouldContain(linkedFromEmbed1_1.note.id)
          }

          it("should include backlink source nodes") {
            result.nodes.map { it.note.id }.shouldContain(linksToCentral1.note.id)
            result.nodes.map { it.note.id }.shouldContain(linksToCentral2.note.id)
            result.nodes.map { it.note.id }.shouldContain(linksToEmbed1.note.id)
            result.nodes.map { it.note.id }.shouldContain(linksToEmbed1_1_A.note.id)
            result.nodes.map { it.note.id }.shouldContain(linksToEmbed1_1_B.note.id)
          }
        }

        describe("BD_NotShown nodes should be excluded") {
          it("should exclude BD_NotShown nodes from Parent level") {
            result.nodes.find { it.note.id == bdNotShownLinkedFromParent.note.id } shouldBe null
            result.nodes.find { it.note.id == bdNotShownEmbedFromParent.note.id } shouldBe null
            result.nodes.find { it.note.id == bdNotShownEmbedsParent.note.id } shouldBe null
          }

          it("should exclude BD_NotShown nodes from Child level") {
            val linkedFromChild = result.nodes.find { it.note.id == bdNotShownLinkedFromChild1.note.id }

            linkedFromChild shouldBe null

            result.nodes.find { it.note.id == bdNotShownEmbedFromChild1.note.id } shouldBe null
            result.nodes.find { it.note.id == bdNotShownGrandChild1.note.id } shouldBe null
            result.nodes.find { it.note.id == bdNotShownEmbedsChildNote1.note.id } shouldBe null
          }

          it("should exclude BD_NotShown nodes from LinksToCentral level") {
            result.nodes.find { it.note.id == bdNotShownLinkedFromLinksToCentral1.note.id } shouldBe null
            result.nodes.find { it.note.id == bdNotShownEmbedFromLinksToCentral1.note.id } shouldBe null
          }

          it("should exclude BD_NotShown nodes from LinkedFromEmbed level") {
            result.nodes.find { it.note.id == bdNotShownEmbedFromLinkedFromEmbed1A.note.id } shouldBe null
            result.nodes.find { it.note.id == bdNotShownLinksToLinkedFromEmbed1A.note.id } shouldBe null
          }
        }

        describe("Cycle handling validation") {
          it("should handle circular link ChildNote1 -> CentralNote without issues") {
            // Both nodes should be present despite the cycle
            result.nodes.map { it.note.id }.shouldContain(centralNote.note.id)
            result.nodes.map { it.note.id }.shouldContain(childNote1.note.id)
          }
        }
      }

      @AnchorPoint("anchor_point.52j879z7e3nbziloxhzo84v")
      describe("[Test case: multi-vault-wiki-link](thorg://notes/52j879z7e3nbziloxhzo84v)") {
        // Setup graph: Origin -> NodeB (vault-1) and Origin -> NodeB (vault-2)
        // Tests ability to collect nodes in different vaults under the same name
        val origin =
          kernel.testNoteFactory.createTestNote(
            "MultiVault.Origin",
            "[[NodeB]]",
          )

        val allVaults = kernel.workspace().getVaults().toList()
        val vault1 = allVaults[0]
        val vault2 = allVaults[1]

        val nodeBVault1 =
          kernel.testNoteFactory.createTestNote(
            "NodeB",
            "Content of NodeB in vault-1",
            vault1,
          )

        val nodeBVault2 =
          kernel.testNoteFactory.createTestNote(
            "NodeB",
            "Content of NodeB in vault-2",
            vault2,
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performMultiVaultTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 1,
                    embed = 0,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performMultiVaultTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + NodeB-V1 (1) + NodeB-V2 (1) = 3 total
          result.nodes shouldHaveSize 3
        }

        it("should include origin node") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
        }

        it("should include both NodeB instances from different vaults") {
          result.nodes.map { it.note.id }.shouldContain(nodeBVault1.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeBVault2.note.id)
        }

        describe("Origin node behavior") {
          val originNode = result.nodes.find { it.note.id == origin.note.id }

          it("Origin should be present in result") {
            originNode shouldNotBe null
          }

          it("Origin should have empty arrival path (as origin)") {
            originNode!!.arrivalPaths shouldHaveSize 1
            originNode.arrivalPaths[0].steps shouldHaveSize 0
          }
        }

        describe("NodeB instances arrival paths") {
          val nodeBVault1Result = result.nodes.find { it.note.id == nodeBVault1.note.id }
          val nodeBVault2Result = result.nodes.find { it.note.id == nodeBVault2.note.id }

          it("NodeB-V1 should be present in result") {
            nodeBVault1Result shouldNotBe null
          }

          it("NodeB-V2 should be present in result") {
            nodeBVault2Result shouldNotBe null
          }

          it("NodeB-V1 should have single arrival path from origin") {
            nodeBVault1Result!!.arrivalPaths shouldHaveSize 1
            assertArrivalPathLinkTypes(
              nodeBVault1Result.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }

          it("NodeB-V2 should have single arrival path from origin") {
            nodeBVault2Result!!.arrivalPaths shouldHaveSize 1
            assertArrivalPathLinkTypes(
              nodeBVault2Result.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }

          it("Both NodeB instances should have arrival paths from the same origin") {
            nodeBVault1Result!!.arrivalPaths[0].steps[0].fromNoteId shouldBe origin.note.id
            nodeBVault2Result!!.arrivalPaths[0].steps[0].fromNoteId shouldBe origin.note.id
          }
        }

        describe("Multi-vault collection validation") {
          it("should successfully collect nodes with same name from different vaults") {
            // Verify that we can find multiple nodes with the same name
            val nodeBNodes =
              result.nodes.filter {
                it.note.noteNameOriginalCase == "NodeB"
              }
            nodeBNodes shouldHaveSize 2
          }

          it("should maintain distinct node identities despite same names") {
            // Even though both nodes have the same name, they should have different IDs
            nodeBVault1.note.id shouldNotBe nodeBVault2.note.id
          }
        }
      }

      @AnchorPoint("anchor_point.njjiqjd31zptuesksklxa67")
      describe("[Test case: multi-vault-parent](thorg://notes/njjiqjd31zptuesksklxa67)") {
        // Setup hierarchical structure with multiple parents in different vaults
        // Origin has two parents with same name but in different vaults
        val allVaults = kernel.workspace().getVaults().toList()
        val vault1 = allVaults[0]
        val vault2 = allVaults[1]

        // Create ancestor
        val ancestor =
          kernel.testNoteFactory.createTestNote(
            "MultiParentTest",
            "Content of ancestor node",
          )

        // Create parents first in different vaults
        val parentV1 =
          kernel.testNoteFactory.createTestNote(
            "MultiParentTest.Parent",
            "Content of parent in vault-1",
            vault1,
          )

        val parentV2 =
          kernel.testNoteFactory.createTestNote(
            "MultiParentTest.Parent",
            "Content of parent in vault-2",
            vault2,
          )

        // Create origin as child of the first parent (hierarchy is determined by naming convention)
        val origin =
          kernel.testNoteFactory.createTestNote(
            "MultiParentTest.Parent.Origin",
            "Content of origin node",
            vault1,
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performMultiVaultParentTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 2, // Need depth 2 to reach ancestor
                    hierarchyDown = 0,
                    unnamedWikiLink = 0,
                    embed = 0,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                    incomingUnnamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performMultiVaultParentTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + ParentV1 (1) + ParentV2 (1) + Ancestor (1) = 4 total
          result.nodes shouldHaveSize 4
        }

        it("should include origin node") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
        }

        it("should include both parent instances from different vaults") {
          result.nodes.map { it.note.id }.shouldContain(parentV1.note.id)
          result.nodes.map { it.note.id }.shouldContain(parentV2.note.id)
        }

        it("should include ancestor node") {
          result.nodes.map { it.note.id }.shouldContain(ancestor.note.id)
        }

        describe("Origin node behavior") {
          val originNode = result.nodes.find { it.note.id == origin.note.id }

          it("Origin should be present in result") {
            originNode shouldNotBe null
          }

          it("Origin should have empty arrival path (as origin)") {
            originNode!!.arrivalPaths shouldHaveSize 1
            originNode.arrivalPaths[0].steps shouldHaveSize 0
          }
        }

        describe("Parent instances arrival paths") {
          val parentV1Result = result.nodes.find { it.note.id == parentV1.note.id }
          val parentV2Result = result.nodes.find { it.note.id == parentV2.note.id }

          it("ParentV1 should be present in result") {
            parentV1Result shouldNotBe null
          }

          it("ParentV2 should be present in result") {
            parentV2Result shouldNotBe null
          }

          it("ParentV1 should have single arrival path from origin") {
            parentV1Result!!.arrivalPaths shouldHaveSize 1
            assertArrivalPathLinkTypes(
              parentV1Result.arrivalPaths,
              listOf(
                listOf(GraphLinkType.HIERARCHY_UP),
              ),
            )
          }

          it("ParentV2 should have single arrival path from origin") {
            parentV2Result!!.arrivalPaths shouldHaveSize 1
            assertArrivalPathLinkTypes(
              parentV2Result.arrivalPaths,
              listOf(
                listOf(GraphLinkType.HIERARCHY_UP),
              ),
            )
          }

          it("Both parent instances should have arrival paths from the same origin") {
            parentV1Result!!.arrivalPaths[0].steps[0].fromNoteId shouldBe origin.note.id
            parentV2Result!!.arrivalPaths[0].steps[0].fromNoteId shouldBe origin.note.id
          }
        }

        describe("Multi-vault parent hierarchy validation") {
          it("should successfully collect parent nodes with same name from different vaults") {
            // Verify that we can find multiple parents with the same name
            val parentNodes =
              result.nodes.filter {
                it.note.noteNameOriginalCase == "MultiParentTest.Parent"
              }
            parentNodes shouldHaveSize 2
          }

          it("should maintain distinct parent identities despite same names") {
            // Even though both parents have the same name, they should have different IDs
            parentV1.note.id shouldNotBe parentV2.note.id
          }

          it("should traverse hierarchy upward to find all parents") {
            // Verify that hierarchy traversal finds parents in both vaults
            val parentV1Result = result.nodes.find { it.note.id == parentV1.note.id }
            val parentV2Result = result.nodes.find { it.note.id == parentV2.note.id }

            parentV1Result shouldNotBe null
            parentV2Result shouldNotBe null

            // Both should be reached via hierarchy up relationship
            parentV1Result!!.arrivalPaths[0].steps[0].linkType shouldBe GraphLinkType.HIERARCHY_UP
            parentV2Result!!.arrivalPaths[0].steps[0].linkType shouldBe GraphLinkType.HIERARCHY_UP
          }
        }
      }

      /** [multi-origin-anti-duplicate-paths](thorg://notes/uf5dcvitm60vyxa4fru5kum) */
      @AnchorPoint("anchor_point.uf5dcvitm60vyxa4fru5kum")
      describe("[multi-origin-anti-duplicate-paths](thorg://notes/uf5dcvitm60vyxa4fru5kum)") {
        describe("longer path test case") {
          // Setup graph: OriginA -> Embed1 -> Embed2 -> DestNode, OriginB -> Embed2 -> DestNode
          // Should keep only the shorter path from OriginB
          val originA =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupe.OriginA",
              "![[MultiOriginAntiDupe.Embed1]]",
            )

          val originB =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupe.OriginB",
              "![[MultiOriginAntiDupe.Embed2]]",
            )

          val embed1 =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupe.Embed1",
              "![[MultiOriginAntiDupe.Embed2]]",
            )

          val embed2 =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupe.Embed2",
              "[[MultiOriginAntiDupe.DestNode]]",
            )

          val destNode =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupe.DestNode",
              "Content of destination node",
            )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          suspend fun performLongerPathTraversal() =
            run {
              val request =
                GraphNeighborhoodRequest(
                  originNoteIds = listOf(originA.note.id, originB.note.id),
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

          val result = performLongerPathTraversal()

          it("should have expected number of nodes") {
            // Should include: OriginA (1) + OriginB (1) + Embed1 (1) + Embed2 (1) + DestNode (1) = 5 total
            result.nodes shouldHaveSize 5
          }

          it("should include all expected nodes") {
            result.nodes.map { it.note.id }.shouldContain(originA.note.id)
            result.nodes.map { it.note.id }.shouldContain(originB.note.id)
            result.nodes.map { it.note.id }.shouldContain(embed1.note.id)
            result.nodes.map { it.note.id }.shouldContain(embed2.note.id)
            result.nodes.map { it.note.id }.shouldContain(destNode.note.id)
          }

          describe("DestNode should have only the shorter path") {
            val destNodeResult = result.nodes.find { it.note.id == destNode.note.id }

            it("DestNode should be present") {
              destNodeResult shouldNotBe null
            }

            it("DestNode should have only 1 arrival path (shorter from OriginB)") {
              destNodeResult!!.arrivalPaths shouldHaveSize 1
            }

            it("DestNode should be reached via the shorter path from OriginB") {
              assertArrivalPathLinkTypes(
                destNodeResult!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.EMBED, GraphLinkType.UNNAMED_WIKI_LINK),
                ),
              )
            }

            it("DestNode path should come from OriginB via Embed2") {
              val arrivalPath = destNodeResult!!.arrivalPaths[0]
              arrivalPath.steps[0].fromNoteId shouldBe originB.note.id
              arrivalPath.steps[1].fromNoteId shouldBe embed2.note.id
            }
          }

          describe("Embed2 should still have multiple arrival paths") {
            val embed2Result = result.nodes.find { it.note.id == embed2.note.id }

            it("Embed2 should be present") {
              embed2Result shouldNotBe null
            }

            it("Embed2 should have 2 arrival paths (from both origins)") {
              embed2Result!!.arrivalPaths shouldHaveSize 2
            }

            it("Embed2 should have paths from both origins") {
              assertArrivalPathLinkTypes(
                embed2Result!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.EMBED),
                  listOf(GraphLinkType.EMBED, GraphLinkType.EMBED),
                ),
              )
            }
          }
        }

        describe("same path length test case") {
          // Setup graph: OriginA -> Embed2 -> DestNode, OriginB -> Embed2 -> DestNode
          // Should keep only one path (first origin that reaches Embed2)
          val originASame =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeSame.OriginA",
              "![[MultiOriginAntiDupeSame.Embed2]]",
            )

          val originBSame =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeSame.OriginB",
              "![[MultiOriginAntiDupeSame.Embed2]]",
            )

          val embed2Same =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeSame.Embed2",
              "[[MultiOriginAntiDupeSame.DestNode]]",
            )

          val destNodeSame =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeSame.DestNode",
              "Content of destination node",
            )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          suspend fun performSamePathTraversal() =
            run {
              val request =
                GraphNeighborhoodRequest(
                  originNoteIds = listOf(originASame.note.id, originBSame.note.id),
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

          val resultSame = performSamePathTraversal()

          it("should have expected number of nodes") {
            // Should include: OriginA (1) + OriginB (1) + Embed2 (1) + DestNode (1) = 4 total
            resultSame.nodes shouldHaveSize 4
          }

          it("should include all expected nodes") {
            resultSame.nodes.map { it.note.id }.shouldContain(originASame.note.id)
            resultSame.nodes.map { it.note.id }.shouldContain(originBSame.note.id)
            resultSame.nodes.map { it.note.id }.shouldContain(embed2Same.note.id)
            resultSame.nodes.map { it.note.id }.shouldContain(destNodeSame.note.id)
          }

          describe("DestNode should have only one path when paths are same length") {
            val destNodeSameResult = resultSame.nodes.find { it.note.id == destNodeSame.note.id }

            it("DestNode should be present") {
              destNodeSameResult shouldNotBe null
            }

            it("DestNode should have only 1 arrival path (first origin to reach Embed2)") {
              destNodeSameResult!!.arrivalPaths shouldHaveSize 1
            }

            it("DestNode should be reached via path from first origin") {
              assertArrivalPathLinkTypes(
                destNodeSameResult!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.EMBED, GraphLinkType.UNNAMED_WIKI_LINK),
                ),
              )
            }

            it("DestNode path should come from first origin via Embed2") {
              val arrivalPath = destNodeSameResult!!.arrivalPaths[0]
              arrivalPath.steps[1].fromNoteId shouldBe embed2Same.note.id
              // The first step should be from one of the origins (whichever was processed first)
              val isFromOriginA = arrivalPath.steps[0].fromNoteId == originASame.note.id
              val isFromOriginB = arrivalPath.steps[0].fromNoteId == originBSame.note.id
              (isFromOriginA || isFromOriginB) shouldBe true
            }
          }

          describe("Embed2 should still have multiple arrival paths") {
            val embed2SameResult = resultSame.nodes.find { it.note.id == embed2Same.note.id }

            it("Embed2 should be present") {
              embed2SameResult shouldNotBe null
            }

            it("Embed2 should have 2 arrival paths (from both origins)") {
              embed2SameResult!!.arrivalPaths shouldHaveSize 2
            }

            it("Embed2 should have direct embed paths from both origins") {
              assertArrivalPathLinkTypes(
                embed2SameResult!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.EMBED),
                  listOf(GraphLinkType.EMBED),
                ),
              )
            }
          }
        }

        describe("different links test case") {
          // Setup graph: OriginA -> Embed1 -> DestNode (via multiple different wiki links)
          // Should preserve both links since they have different EvaluatedNoteLink instances
          val originADiff =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeDiff.OriginA",
              "![[MultiOriginAntiDupeDiff.Embed1]]",
            )

          val embed1Diff =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeDiff.Embed1",
              "[[MultiOriginAntiDupeDiff.DestNode]]\n\n[[MultiOriginAntiDupeDiff.DestNode]]",
            )

          val destNodeDiff =
            kernel.testNoteFactory.createTestNote(
              "MultiOriginAntiDupeDiff.DestNode",
              "Content of destination node",
            )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          suspend fun performDifferentLinksTraversal() =
            run {
              val request =
                GraphNeighborhoodRequest(
                  originNoteIds = listOf(originADiff.note.id),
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

          val resultDiff = performDifferentLinksTraversal()

          it("should have expected number of nodes") {
            // Should include: OriginA (1) + Embed1 (1) + DestNode (1) = 3 total
            resultDiff.nodes shouldHaveSize 3
          }

          it("should include all expected nodes") {
            resultDiff.nodes.map { it.note.id }.shouldContain(originADiff.note.id)
            resultDiff.nodes.map { it.note.id }.shouldContain(embed1Diff.note.id)
            resultDiff.nodes.map { it.note.id }.shouldContain(destNodeDiff.note.id)
          }

          describe("DestNode should preserve multiple different wiki links") {
            val destNodeDiffResult = resultDiff.nodes.find { it.note.id == destNodeDiff.note.id }

            it("DestNode should be present") {
              destNodeDiffResult shouldNotBe null
            }

            it("DestNode should have 2 arrival paths (different EvaluatedNoteLinks)") {
              destNodeDiffResult!!.arrivalPaths shouldHaveSize 2
            }

            it("DestNode should have two identical link type paths from same source") {
              assertArrivalPathLinkTypes(
                destNodeDiffResult!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.EMBED, GraphLinkType.UNNAMED_WIKI_LINK),
                  listOf(GraphLinkType.EMBED, GraphLinkType.UNNAMED_WIKI_LINK),
                ),
              )
            }

            it("DestNode paths should both come from same origin and embed but different links") {
              destNodeDiffResult!!.arrivalPaths.forEach { arrivalPath ->
                arrivalPath.steps[0].fromNoteId shouldBe originADiff.note.id
                arrivalPath.steps[1].fromNoteId shouldBe embed1Diff.note.id
                arrivalPath.steps[1].linkType shouldBe GraphLinkType.UNNAMED_WIKI_LINK
              }

              // The EvaluatedNoteLinks should be different (different instances)
              val link1 = destNodeDiffResult.arrivalPaths[0].steps[1].evaluatedNoteLink
              val link2 = destNodeDiffResult.arrivalPaths[1].steps[1].evaluatedNoteLink

              // Both should exist and be different instances
              link1 shouldNotBe null
              link2 shouldNotBe null
              link1 shouldNotBe link2 // Different EvaluatedNoteLink instances
            }
          }

          describe("Embed1 should have single arrival path") {
            val embed1DiffResult = resultDiff.nodes.find { it.note.id == embed1Diff.note.id }

            it("Embed1 should be present") {
              embed1DiffResult shouldNotBe null
            }

            it("Embed1 should have 1 arrival path (from origin)") {
              embed1DiffResult!!.arrivalPaths shouldHaveSize 1
            }

            it("Embed1 should be reached via embed from origin") {
              assertArrivalPathLinkTypes(
                embed1DiffResult!!.arrivalPaths,
                listOf(
                  listOf(GraphLinkType.EMBED),
                ),
              )
            }
          }
        }
      }

      @AnchorPoint("anchor_point.wrqH1akYMGWTxODoj3PAeU4r")
      describe("[origin-self-referencing](thorg://notes/f8leg0dmv6r7yt5sp89z3z8)") {
        // Setup graph: Origin -> Origin (self-reference) and Origin -> A
        val origin =
          kernel.testNoteFactory.createTestNote(
            "SelfRef.Origin",
            "[[SelfRef.Origin]]\n[[SelfRef.A]]",
          )

        val nodeA =
          kernel.testNoteFactory.createTestNote(
            "SelfRef.A",
            "Content of node A",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performSelfRefTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performSelfRefTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + A (1) = 2 total
          result.nodes shouldHaveSize 2
        }

        it("should include origin node") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
        }

        it("should include node A") {
          result.nodes.map { it.note.id }.shouldContain(nodeA.note.id)
        }

        describe("Origin node behavior with self-reference") {
          val originNode = result.nodes.find { it.note.id == origin.note.id }

          it("Origin should be present in result") {
            originNode shouldNotBe null
          }

          it("Origin should have 3 arrival paths: empty (as origin) and self-reference (link and created backlink)") {
            originNode!!.arrivalPaths shouldHaveSize 3
          }

          it("Origin arrival paths should include both origin path and self-reference path") {
            assertArrivalPathLinkTypes(
              originNode!!.arrivalPaths,
              listOf(
                // Empty path as origin
                emptyList(),
                // Self-reference path
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
                listOf(GraphLinkType.UNNAMED_WIKI_LINK_INCOMING),
              ),
            )
          }
        }

        describe("Node A arrival path") {
          val nodeAResult = result.nodes.find { it.note.id == nodeA.note.id }

          it("Node A should be present in result") {
            nodeAResult shouldNotBe null
          }

          it("Node A should have a single arrival path from origin") {
            nodeAResult!!.arrivalPaths shouldHaveSize 1
          }

          it("Node A arrival path should be direct wiki link from origin") {
            assertArrivalPathLinkTypes(
              nodeAResult!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }
      }

      /** [backlink-having-right-link-type](thorg://notes/c5jblvrsdmpvevr7clrv6l3) */
      @AnchorPoint("anchor_point.c5jblvrsdmpvevr7clrv6l3")
      describe("[Test case: backlink-having-right-link-type](thorg://notes/c5jblvrsdmpvevr7clrv6l3)") {
        // Setup graph: LinksToOrigin -> Origin (wiki link)
        // Tests that the path from Origin to LinksToOrigin is marked as incoming wiki link type
        val origin =
          kernel.testNoteFactory.createTestNote(
            "BacklinkLinkType.Origin",
            "Content of origin node",
          )

        val linksToOrigin =
          kernel.testNoteFactory.createTestNote(
            "BacklinkLinkType.LinksToOrigin",
            "[[BacklinkLinkType.Origin]]",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performBacklinkTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = 0,
                    hierarchyDown = 0,
                    unnamedWikiLink = 0,
                    embed = 0,
                    // Enable incoming wiki links to test backlink behavior
                    incomingUnnamedWikiLink = 1,
                    incomingEmbed = 0,
                    incomingNamedWikiLink = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performBacklinkTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + LinksToOrigin (1) = 2 total
          result.nodes shouldHaveSize 2
        }

        it("should include origin node") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
        }

        it("should include linksToOrigin node") {
          result.nodes.map { it.note.id }.shouldContain(linksToOrigin.note.id)
        }

        describe("Origin node behavior") {
          val originNode = result.nodes.find { it.note.id == origin.note.id }

          it("Origin should be present in result") {
            originNode shouldNotBe null
          }

          it("Origin should have empty step arrival path (as origin)") {
            originNode!!.arrivalPaths shouldHaveSize 1
            originNode.arrivalPaths[0].steps shouldHaveSize 0
          }
        }

        describe("LinksToOrigin node behavior") {
          val linksToOriginNode = result.nodes.find { it.note.id == linksToOrigin.note.id }

          it("LinksToOrigin should be present in result") {
            linksToOriginNode shouldNotBe null
          }

          it("LinksToOrigin should have single arrival path from origin") {
            linksToOriginNode!!.arrivalPaths shouldHaveSize 1
          }

          it("LinksToOrigin arrival path should be marked as incoming wiki link type") {
            assertArrivalPathLinkTypes(
              linksToOriginNode!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK_INCOMING),
              ),
            )
          }

          it("LinksToOrigin arrival path should come from origin") {
            val arrivalPath = linksToOriginNode!!.arrivalPaths[0]
            arrivalPath.steps[0].fromNoteId shouldBe origin.note.id
            arrivalPath.steps[0].toNoteId shouldBe linksToOrigin.note.id
          }
        }
      }

      /** [allow-different-journey-depths-per-origin](thorg://notes/ij8zrbjbrbz5ixaigj8lcqi) */
      @AnchorPoint("anchor_point.ij8zrbjbrbz5ixaigj8lcqi")
      describe("[Test case: allow-different-journey-depths-per-origin](thorg://notes/ij8zrbjbrbz5ixaigj8lcqi)") {
        // Setup graph: Origin1 -> A1 -> A1_1, Origin2 -> B1 -> B1_1
        // Origin1 will have wiki-link exploration depth of 1
        // Origin2 will have wiki-link exploration depth of 2
        val origin1 =
          kernel.testNoteFactory.createTestNote(
            "PerOriginDepth.Origin1",
            "[[PerOriginDepth.A1]]",
          )

        val origin2 =
          kernel.testNoteFactory.createTestNote(
            "PerOriginDepth.Origin2",
            "[[PerOriginDepth.B1]]",
          )

        val nodeA1 =
          kernel.testNoteFactory.createTestNote(
            "PerOriginDepth.A1",
            "[[PerOriginDepth.A1_1]]",
          )

        val nodeA1_1 =
          kernel.testNoteFactory.createTestNote(
            "PerOriginDepth.A1_1",
            "Content of A1_1 (should not be shown for Origin1)",
          )

        val nodeB1 =
          kernel.testNoteFactory.createTestNote(
            "PerOriginDepth.B1",
            "[[PerOriginDepth.B1_1]]",
          )

        val nodeB1_1 =
          kernel.testNoteFactory.createTestNote(
            "PerOriginDepth.B1_1",
            "Content of B1_1 (should be shown for Origin2)",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performPerOriginDepthTraversal() =
          run {
            val request =
              GraphNeighborhoodRequest(
                originExplorationRequests =
                  listOf(
                    OriginExplorationRequest(
                      originNoteId = origin1.note.id,
                      allowedJourneyDepths =
                        JourneyDepths(
                          hierarchyUpForOrigins = 0,
                          hierarchyDown = 0,
                          unnamedWikiLink = 1, // Depth 1 for Origin1
                          embed = 0,
                          incomingEmbed = 0,
                          incomingNamedWikiLink = 0,
                          incomingUnnamedWikiLink = 0,
                        ),
                    ),
                    OriginExplorationRequest(
                      originNoteId = origin2.note.id,
                      allowedJourneyDepths =
                        JourneyDepths(
                          hierarchyUpForOrigins = 0,
                          hierarchyDown = 0,
                          unnamedWikiLink = 2, // Depth 2 for Origin2
                          embed = 0,
                          incomingEmbed = 0,
                          incomingNamedWikiLink = 0,
                          incomingUnnamedWikiLink = 0,
                        ),
                    ),
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performPerOriginDepthTraversal()

        it("should have expected number of nodes") {
          // Should include: Origin1 (1) + Origin2 (1) + A1 (1) + B1 (1) + B1_1 (1) = 5 total
          // A1_1 should NOT be included due to Origin1's depth=1 limit
          result.nodes shouldHaveSize 5
        }

        it("should include all expected nodes") {
          result.nodes.map { it.note.id }.shouldContain(origin1.note.id)
          result.nodes.map { it.note.id }.shouldContain(origin2.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeA1.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeB1.note.id)
          result.nodes.map { it.note.id }.shouldContain(nodeB1_1.note.id)
        }

        it("should exclude A1_1 due to Origin1's depth=1 limit") {
          result.nodes.find { it.note.id == nodeA1_1.note.id } shouldBe null
        }

        describe("Origin1 depth=1 behavior") {
          it("Origin1 should reach A1 but not A1_1") {
            result.nodes.map { it.note.id }.shouldContain(nodeA1.note.id)
            result.nodes.find { it.note.id == nodeA1_1.note.id } shouldBe null
          }

          it("A1 should have arrival path from Origin1") {
            val nodeA1Result = result.nodes.find { it.note.id == nodeA1.note.id }
            nodeA1Result shouldNotBe null

            // A1 should have arrival path from Origin1
            val pathFromOrigin1 =
              nodeA1Result!!.arrivalPaths.find { path ->
                path.steps.isNotEmpty() && path.steps[0].fromNoteId == origin1.note.id
              }
            pathFromOrigin1 shouldNotBe null

            assertArrivalPathLinkTypes(
              listOf(pathFromOrigin1!!),
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )
          }
        }

        describe("Origin2 depth=2 behavior") {
          it("Origin2 should reach both B1 and B1_1") {
            result.nodes.map { it.note.id }.shouldContain(nodeB1.note.id)
            result.nodes.map { it.note.id }.shouldContain(nodeB1_1.note.id)
          }

          it("B1_1 should have arrival path from Origin2 via B1") {
            val nodeB1_1Result = result.nodes.find { it.note.id == nodeB1_1.note.id }
            nodeB1_1Result shouldNotBe null

            assertArrivalPathLinkTypes(
              nodeB1_1Result!!.arrivalPaths,
              listOf(
                listOf(GraphLinkType.UNNAMED_WIKI_LINK, GraphLinkType.UNNAMED_WIKI_LINK),
              ),
            )

            // Verify the path: Origin2 -> B1 -> B1_1
            val arrivalPath = nodeB1_1Result.arrivalPaths[0]
            arrivalPath.steps[0].fromNoteId shouldBe origin2.note.id
            arrivalPath.steps[0].toNoteId shouldBe nodeB1.note.id
            arrivalPath.steps[1].fromNoteId shouldBe nodeB1.note.id
            arrivalPath.steps[1].toNoteId shouldBe nodeB1_1.note.id
          }
        }
      }

      /** [stub-as-parent](thorg://notes/yqfjojzdf2so72iqz80ys0k) */
      @AnchorPoint("anchor_point.yqfjojzdf2so72iqz80ys0k")
      describe("[Test case: stub-as-parent](thorg://notes/yqfjojzdf2so72iqz80ys0k)") {
        // Setup hierarchical structure: Ancestor -> StubParent -> Origin
        // Where StubParent doesn't exist as a real note (only as a stub)
        val ancestor =
          kernel.testNoteFactory.createTestNote(
            "StubAsParent-Ancestor",
            "Ancestor content",
          )

        // Create origin note directly without creating the intermediate parent
        // This will cause StubParent to be created as a stub
        val origin =
          kernel.testNoteFactory.createTestNote(
            "StubAsParent-Ancestor.StubParent.Origin",
            "Origin node content",
          )

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        suspend fun performStubParentTraversal(originNoteId: NoteId) =
          run {
            val request =
              GraphNeighborhoodRequest(
                originNoteIds = listOf(originNoteId),
                allowedJourneyDepths =
                  JourneyDepths(
                    hierarchyUpForOrigins = Int.MAX_VALUE, // Include all ancestors
                    hierarchyDown = 0, // No children needed for this test
                    unnamedWikiLink = 0,
                    embed = 0,
                  ),
              )
            kernel.workspace().traverser().traverse(request)
          }

        val result = performStubParentTraversal(origin.note.id)

        it("should have expected number of nodes") {
          // Should include: Origin (1) + Ancestor (1) + StubParent (1) = 3 total
          result.nodes shouldHaveSize 3
        }

        it("should include origin node") {
          result.nodes.map { it.note.id }.shouldContain(origin.note.id)
        }

        it("should include ancestor node") {
          result.nodes.map { it.note.id }.shouldContain(ancestor.note.id)
        }

        it("should include stub parent in the result") {
          val stubParent =
            result.nodes.find {
              it.note.noteNameOriginalCase.contains("stubparent") && it.note.isStub
            }
          stubParent shouldNotBe null
        }

        describe("Stub parent node validation") {
          val stubParentNode =
            result.nodes.find {
              it.note.noteNameOriginalCase.contains("stubparent") && it.note.isStub
            }

          it("Stub parent should be marked as stub") {
            stubParentNode shouldNotBe null
            stubParentNode!!.note.isStub shouldBe true
          }

          it("Stub parent should have correct arrival path from origin") {
            stubParentNode shouldNotBe null
            stubParentNode!!.arrivalPaths shouldHaveSize 1

            assertArrivalPathLinkTypes(
              stubParentNode.arrivalPaths,
              listOf(
                listOf(GraphLinkType.HIERARCHY_UP),
              ),
            )
          }

          it("Stub parent should be reachable from origin via hierarchy up") {
            stubParentNode shouldNotBe null
            val arrivalPath = stubParentNode!!.arrivalPaths[0]
            arrivalPath.steps[0].fromNoteId shouldBe origin.note.id
            arrivalPath.steps[0].linkType shouldBe GraphLinkType.HIERARCHY_UP
          }
        }

        describe("Ancestor node validation") {
          val ancestorNode = result.nodes.find { it.note.id == ancestor.note.id }

          it("Ancestor should be present in result") {
            ancestorNode shouldNotBe null
          }

          it("Ancestor should not be a stub") {
            ancestorNode!!.note.isStub shouldBe false
          }

          it("Ancestor should have correct arrival path via stub parent") {
            ancestorNode!!.arrivalPaths shouldHaveSize 1

            assertArrivalPathLinkTypes(
              ancestorNode.arrivalPaths,
              listOf(
                listOf(GraphLinkType.HIERARCHY_UP, GraphLinkType.HIERARCHY_UP),
              ),
            )
          }
        }

        describe("Origin node validation") {
          val originNode = result.nodes.find { it.note.id == origin.note.id }

          it("Origin should be present in result") {
            originNode shouldNotBe null
          }

          it("Origin should not be a stub") {
            originNode!!.note.isStub shouldBe false
          }

          it("Origin should have empty arrival path (as origin)") {
            originNode!!.arrivalPaths shouldHaveSize 1
            originNode.arrivalPaths[0].steps shouldHaveSize 0
          }
        }
      }
    }
  }, ThorgKernelDescribeSpecConfig.forIntegTest())

private fun GraphTraversalNode.assertLastStep(lastStepArrival: LastStepArrival) {
  this.arrivalPaths.forEach { arrivalPath ->
    arrivalPath.steps.last() shouldNotBe null

    arrivalPath.steps.last().linkType shouldBe lastStepArrival.linkType
    arrivalPath.steps.last().fromNoteId shouldBe lastStepArrival.fromNode
  }
}

private fun GraphTraversalNode.assertArrivalPathLinkTypes(expectedLinkTypesOfArrivalPaths: List<List<GraphLinkType>>) {
  assertArrivalPathLinkTypes(
    this.arrivalPaths,
    expectedLinkTypesOfArrivalPaths,
  )
}

private data class ArrivalAssertionStep(
  val fromNameContains: String,
  val graphLinkType: GraphLinkType,
  val toNameContains: String,
)

private data class ArrivalAssertionPath(
  val steps: List<ArrivalAssertionStep>,
)

private suspend fun GraphTraversalNode.assertArrivalPathSteps(
  expectedPaths: List<ArrivalAssertionPath>,
  thorgKernel: ThorgKernelForTests,
) {
  withClue(
    "The size of arrival paths did not match the expected size. " +
      "Expected: [${expectedPaths.size}], Actual: [${this.arrivalPaths.size}]. Actual paths: ${this.arrivalPaths}",
  ) {
    this.arrivalPaths.size shouldBe expectedPaths.size
  }

  val sortedExpected = expectedPaths.sortedBy { it.steps.map { step -> step.graphLinkType }.toString() }

  this.arrivalPaths
    .sortedBy { it.steps.map { step -> step.linkType }.toString() }
    .zip(sortedExpected)
    .forEachIndexed { index, (actualPath, expectedPath) ->
      withClue("Arrival path at index $index did not match") {
        actualPath.steps.size shouldBe expectedPath.steps.size

        actualPath.steps.zip(expectedPath.steps).forEachIndexed { stepIndex, (actualStep, expectedStep) ->
          withClue("Step at index $stepIndex did not match in path $index") {
            val actualFromNote = thorgKernel.getByIdOrThrow(actualStep.fromNoteId)
            actualFromNote.noteNameOriginalCase.contains(expectedStep.fromNameContains) ||
              throw AssertionError(
                "Expected FROM-NOTE name in step to contain '${expectedStep.fromNameContains}', but was '${
                  actualFromNote.noteNameOriginalCase
                }'",
              )

            actualStep.linkType shouldBe expectedStep.graphLinkType

            val actualStepToNote = thorgKernel.getByIdOrThrow(actualStep.toNoteId)
            actualStepToNote.noteNameOriginalCase.contains(expectedStep.toNameContains) ||
              throw AssertionError(
                "Expected TO-NOTE name in step to contain '${expectedStep.toNameContains}', but was '${actualStepToNote.noteNameOriginalCase}'",
              )
          }
        }
      }
    }
}

private fun assertArrivalPathLinkTypes(
  actualArrivalPaths: List<ArrivalPath>,
  expectedLinkTypesOfArrivalPaths: List<List<GraphLinkType>>,
) {
  val actualStepsLinkTypes: List<List<GraphLinkType>> =
    actualArrivalPaths.map { it.steps.map { step -> step.linkType } }

  val sortedActual = actualStepsLinkTypes.sortedBy { it.toString() }
  val sortedExpected = expectedLinkTypesOfArrivalPaths.sortedBy { it.toString() }

  withClue("The number of arrival paths did not match") {
    sortedActual shouldHaveSize sortedExpected.size
  }

  sortedActual.zip(sortedExpected).forEachIndexed { index, (actual, expected) ->
    withClue("Arrival path at index $index did not match") {
      actual shouldBe expected
    }
  }
}

private fun assertEitherPathAcceptable(
  actualArrivalPaths: List<ArrivalPath>,
  acceptablePathOptions: List<List<GraphLinkType>>,
) {
  withClue("Expected there to be exactly one arrival path, but found ${actualArrivalPaths.size}") {
    actualArrivalPaths shouldHaveSize 1
  }

  val actualStepsLinkTypes: List<List<GraphLinkType>> =
    actualArrivalPaths.map { it.steps.map { step -> step.linkType } }

  actualStepsLinkTypes.forEach { actualPath ->
    withClue("Arrival path $actualPath should be one of the acceptable options: $acceptablePathOptions") {
      acceptablePathOptions.shouldContain(actualPath)
    }
  }
}

data class LastStepArrival(
  val linkType: GraphLinkType,
  val fromNode: NoteId,
)
