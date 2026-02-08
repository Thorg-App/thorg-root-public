package com.thorg.core.graph.traverserL1.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.graph.traverserL1.data.JourneyDepths
import io.kotest.matchers.shouldBe

class GraphWalkerTest :
  AsgardDescribeSpec({

    describe("createForOrigin") {
      val originNoteId = "origin-note-1"
      val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 3 }
      val walker = GraphWalker.createForOrigin(originNoteId, depthBudget)

      it("GIVEN origin walker THEN currentNoteId matches originNoteId") {
        walker.currentNoteId shouldBe originNoteId
      }

      it("GIVEN origin walker THEN originNoteId is set") {
        walker.originNoteId shouldBe originNoteId
      }

      it("GIVEN origin walker THEN remainingDepthForExploration is MAX_VALUE") {
        walker.remainingDepthForExploration shouldBe Int.MAX_VALUE
      }

      it("GIVEN origin walker THEN journey has no steps") {
        walker.journey.steps shouldBe emptyList()
      }
    }

    describe("walkTowards") {
      val originNoteId = "origin-note-1"
      val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 3 }
      val originWalker = GraphWalker.createForOrigin(originNoteId, depthBudget)

      val targetNoteId = "target-note-2"
      val walkedWalker = originWalker.walkTowards(targetNoteId, GraphLinkType.EMBED, null)

      it("GIVEN walker at origin WHEN walkTowards target THEN new walker has correct currentNoteId") {
        walkedWalker.currentNoteId shouldBe targetNoteId
      }

      it("GIVEN walker at origin WHEN walkTowards target THEN originNoteId is preserved") {
        walkedWalker.originNoteId shouldBe originNoteId
      }

      it("GIVEN walker at origin WHEN walkTowards THEN depth is decremented for link type") {
        walkedWalker.depthBudget.embed shouldBe 2
      }

      it("GIVEN walker at origin WHEN walkTowards THEN remainingDepthForExploration reflects new depth") {
        walkedWalker.remainingDepthForExploration shouldBe 2
      }

      it("GIVEN walker at origin WHEN walkTowards THEN journey has exactly one step") {
        walkedWalker.journey.steps.size shouldBe 1
      }

      describe("AND inspecting the journey step") {
        val step = walkedWalker.journey.steps.first()

        it("THEN step has correct fromNoteId") {
          step.fromNoteId shouldBe originNoteId
        }

        it("THEN step has correct toNoteId") {
          step.toNoteId shouldBe targetNoteId
        }

        it("THEN step has correct linkType") {
          step.linkType shouldBe GraphLinkType.EMBED
        }
      }
    }

    describe("walkTowards - accumulates journey steps") {
      val originNoteId = "origin-note-1"
      val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 5 }
      val originWalker = GraphWalker.createForOrigin(originNoteId, depthBudget)

      val firstTarget = "note-a"
      val secondTarget = "note-b"

      val afterFirstWalk = originWalker.walkTowards(firstTarget, GraphLinkType.EMBED, null)
      val afterSecondWalk = afterFirstWalk.walkTowards(secondTarget, GraphLinkType.EMBED, null)

      it("GIVEN two walkTowards calls THEN journey has two steps") {
        afterSecondWalk.journey.steps.size shouldBe 2
      }

      describe("AND inspecting the first step") {
        val firstStep = afterSecondWalk.journey.steps[0]

        it("THEN fromNoteId is the origin") {
          firstStep.fromNoteId shouldBe originNoteId
        }

        it("THEN toNoteId is the first target") {
          firstStep.toNoteId shouldBe firstTarget
        }
      }

      describe("AND inspecting the second step") {
        val secondStep = afterSecondWalk.journey.steps[1]

        it("THEN fromNoteId is the first target") {
          secondStep.fromNoteId shouldBe firstTarget
        }

        it("THEN toNoteId is the second target") {
          secondStep.toNoteId shouldBe secondTarget
        }
      }
    }

    describe("isAllowedToExplore") {
      val originNoteId = "origin-note-1"

      describe("GIVEN walker with depth 0") {
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 1 }
        val originWalker = GraphWalker.createForOrigin(originNoteId, depthBudget)
        // Walk once: embed depth goes from 1 to 0, then walk again to a node with 0 remaining
        val walkerAtTarget = originWalker.walkTowards("target-1", GraphLinkType.EMBED, null)
        // walkerAtTarget has remainingDepthForExploration = 0

        it("WHEN isAllowedToExplore THEN returns false") {
          val tracker = VisitationTracker()
          walkerAtTarget.isAllowedToExplore(tracker, listOf(originNoteId)) shouldBe false
        }
      }

      describe("GIVEN walker hitting another origin node") {
        val otherOriginNoteId = "other-origin-2"
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 5 }
        val originWalker = GraphWalker.createForOrigin(originNoteId, depthBudget)
        val walkerAtOtherOrigin = originWalker.walkTowards(otherOriginNoteId, GraphLinkType.EMBED, null)

        it("WHEN isAllowedToExplore with other origin in list THEN returns false") {
          val tracker = VisitationTracker()
          walkerAtOtherOrigin.isAllowedToExplore(
            tracker,
            listOf(originNoteId, otherOriginNoteId),
          ) shouldBe false
        }
      }

      describe("GIVEN walker at origin itself") {
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 5 }
        val originWalker = GraphWalker.createForOrigin(originNoteId, depthBudget)

        it("WHEN isAllowedToExplore THEN returns true because it is the starting origin") {
          val tracker = VisitationTracker()
          originWalker.isAllowedToExplore(tracker, listOf(originNoteId)) shouldBe true
        }
      }

      describe("GIVEN walker with higher depth than previous visit") {
        val targetNoteId = "target-3"
        val lowDepthBudget = JourneyDepths.buildFromZeroedOut { embed = 2 }
        val highDepthBudget = JourneyDepths.buildFromZeroedOut { embed = 5 }

        val lowWalker = GraphWalker.createForOrigin(originNoteId, lowDepthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        val highWalker = GraphWalker.createForOrigin(originNoteId, highDepthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)

        it("WHEN isAllowedToExplore with lower depth previously recorded THEN returns true") {
          val tracker = VisitationTracker()
          tracker.recordVisit(lowWalker)
          highWalker.isAllowedToExplore(tracker, listOf(originNoteId)) shouldBe true
        }
      }

      describe("GIVEN walker with lower depth than previous visit") {
        val targetNoteId = "target-4"
        val lowDepthBudget = JourneyDepths.buildFromZeroedOut { embed = 2 }
        val highDepthBudget = JourneyDepths.buildFromZeroedOut { embed = 5 }

        val lowWalker = GraphWalker.createForOrigin(originNoteId, lowDepthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        val highWalker = GraphWalker.createForOrigin(originNoteId, highDepthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)

        it("WHEN isAllowedToExplore with higher depth previously recorded THEN returns false") {
          val tracker = VisitationTracker()
          tracker.recordVisit(highWalker)
          lowWalker.isAllowedToExplore(tracker, listOf(originNoteId)) shouldBe false
        }
      }

      describe("GIVEN walker with equal depth as previous visit") {
        val targetNoteId = "target-5"
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 3 }

        val walker1 = GraphWalker.createForOrigin(originNoteId, depthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        val walker2 = GraphWalker.createForOrigin(originNoteId, depthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)

        it("WHEN isAllowedToExplore with equal depth previously recorded THEN returns false") {
          val tracker = VisitationTracker()
          tracker.recordVisit(walker1)
          walker2.isAllowedToExplore(tracker, listOf(originNoteId)) shouldBe false
        }
      }
    }

    describe("hasDepthBudgetFor") {
      it("GIVEN budget with embed depth > 0 WHEN hasDepthBudgetFor EMBED THEN returns true") {
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 3 }
        val walker = GraphWalker.createForOrigin("origin", depthBudget)
        walker.hasDepthBudgetFor(GraphLinkType.EMBED) shouldBe true
      }

      it("GIVEN budget with embed depth 0 WHEN hasDepthBudgetFor EMBED THEN returns false") {
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 0 }
        val walker = GraphWalker.createForOrigin("origin", depthBudget)
        walker.hasDepthBudgetFor(GraphLinkType.EMBED) shouldBe false
      }

      it("GIVEN budget with namedWikiLink depth > 0 WHEN hasDepthBudgetFor NAMED_WIKI_LINK THEN returns true") {
        val depthBudget = JourneyDepths.buildFromZeroedOut { namedWikiLink = 2 }
        val walker = GraphWalker.createForOrigin("origin", depthBudget)
        walker.hasDepthBudgetFor(GraphLinkType.NAMED_WIKI_LINK) shouldBe true
      }

      it("GIVEN budget with namedWikiLink depth 0 WHEN hasDepthBudgetFor NAMED_WIKI_LINK THEN returns false") {
        val depthBudget = JourneyDepths.buildFromZeroedOut {}
        val walker = GraphWalker.createForOrigin("origin", depthBudget)
        walker.hasDepthBudgetFor(GraphLinkType.NAMED_WIKI_LINK) shouldBe false
      }
    }

    describe("VisitationTracker behavior through GraphWalker") {
      val originNoteId = "origin-note-1"
      val targetNoteId = "target-note-1"

      describe("GIVEN empty tracker") {
        val tracker = VisitationTracker()

        it("WHEN getPreviousMaxJourneyDepth THEN returns null") {
          tracker.getPreviousMaxJourneyDepth(targetNoteId) shouldBe null
        }
      }

      describe("GIVEN tracker with recorded visit") {
        val tracker = VisitationTracker()
        val depthBudget = JourneyDepths.buildFromZeroedOut { embed = 5 }
        val walker = GraphWalker.createForOrigin(originNoteId, depthBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)

        tracker.recordVisit(walker)

        it("WHEN getPreviousMaxJourneyDepth THEN returns the recorded depth") {
          tracker.getPreviousMaxJourneyDepth(targetNoteId) shouldBe 4
        }
      }

      describe("GIVEN tracker recording higher depth after lower depth") {
        val tracker = VisitationTracker()

        val lowBudget = JourneyDepths.buildFromZeroedOut { embed = 3 }
        val lowWalker = GraphWalker.createForOrigin(originNoteId, lowBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        tracker.recordVisit(lowWalker) // records depth 2

        val highBudget = JourneyDepths.buildFromZeroedOut { embed = 10 }
        val highWalker = GraphWalker.createForOrigin(originNoteId, highBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        tracker.recordVisit(highWalker) // records depth 9

        it("THEN updates to the higher depth") {
          tracker.getPreviousMaxJourneyDepth(targetNoteId) shouldBe 9
        }
      }

      describe("GIVEN tracker recording lower depth after higher depth") {
        val tracker = VisitationTracker()

        val highBudget = JourneyDepths.buildFromZeroedOut { embed = 10 }
        val highWalker = GraphWalker.createForOrigin(originNoteId, highBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        tracker.recordVisit(highWalker) // records depth 9

        val lowBudget = JourneyDepths.buildFromZeroedOut { embed = 3 }
        val lowWalker = GraphWalker.createForOrigin(originNoteId, lowBudget)
          .walkTowards(targetNoteId, GraphLinkType.EMBED, null)
        tracker.recordVisit(lowWalker) // records depth 2

        it("THEN keeps the higher depth") {
          tracker.getPreviousMaxJourneyDepth(targetNoteId) shouldBe 9
        }
      }
    }
  })
