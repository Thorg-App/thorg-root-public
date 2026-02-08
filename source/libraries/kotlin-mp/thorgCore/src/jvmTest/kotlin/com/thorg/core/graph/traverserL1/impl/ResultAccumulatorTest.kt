package com.thorg.core.graph.traverserL1.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.ArrivalPath
import com.thorg.core.graph.traverserL1.data.ArrivalStep
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class ResultAccumulatorTest :
  AsgardDescribeSpec({

    fun fakeNote(noteId: NoteId): Note =
      mockk(relaxed = true) {
        every { id } returns noteId
        every { noteNameOriginalCase } returns "note-$noteId"
      }

    val fakeNoteResolver: suspend (NoteId) -> Note = { noteId -> fakeNote(noteId) }

    describe("GIVEN accumulator with single arrival") {
      val originNoteId = "origin-1"
      val targetNoteId = "target-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      val arrivalPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 4,
            evaluatedNoteLink = null,
          ),
        ),
      )
      accumulator.addArrival(targetNoteId, arrivalPath)

      describe("WHEN buildResult") {
        it("THEN result has one node") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          result.nodes.size shouldBe 1
        }
      }
    }

    describe("GIVEN accumulator with origin note arrival") {
      val originNoteId = "origin-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      val originArrivalPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = emptyList(),
      )
      accumulator.addArrival(originNoteId, originArrivalPath)

      describe("WHEN buildResult") {
        it("THEN origin node has isOriginNote = true") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          result.nodes.first().isOriginNote shouldBe true
        }
      }
    }

    describe("GIVEN accumulator with non-origin note") {
      val originNoteId = "origin-1"
      val targetNoteId = "target-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      val arrivalPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 4,
            evaluatedNoteLink = null,
          ),
        ),
      )
      accumulator.addArrival(targetNoteId, arrivalPath)

      describe("WHEN buildResult") {
        it("THEN non-origin node has isOriginNote = false") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          result.nodes.first().isOriginNote shouldBe false
        }
      }
    }

    describe("GIVEN accumulator with duplicate final steps of different path lengths") {
      val originNoteId = "origin-1"
      val intermediateNoteId = "intermediate-1"
      val targetNoteId = "target-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      // Shorter path: origin -> target (1 step)
      val shortPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 4,
            evaluatedNoteLink = null,
          ),
        ),
      )

      // Longer path: origin -> intermediate -> target (2 steps), but same final step identity
      val longPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = intermediateNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 4,
            evaluatedNoteLink = null,
          ),
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 3,
            evaluatedNoteLink = null,
          ),
        ),
      )

      accumulator.addArrival(targetNoteId, shortPath)
      accumulator.addArrival(targetNoteId, longPath)

      describe("WHEN buildResult") {
        it("THEN deduplication keeps exactly one path") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          val targetNode = result.nodes.first()
          targetNode.arrivalPaths.size shouldBe 1
        }

        it("THEN the kept path is the shortest (1 step)") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          val targetNode = result.nodes.first()
          targetNode.arrivalPaths.first().steps.size shouldBe 1
        }
      }
    }

    describe("GIVEN accumulator with single path to node") {
      val originNoteId = "origin-1"
      val targetNoteId = "target-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      val singlePath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 4,
            evaluatedNoteLink = null,
          ),
        ),
      )
      accumulator.addArrival(targetNoteId, singlePath)

      describe("WHEN buildResult") {
        it("THEN no deduplication occurs and path is preserved") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          val targetNode = result.nodes.first()
          targetNode.arrivalPaths.size shouldBe 1
        }
      }
    }

    describe("GIVEN accumulator with paths having different final step identities") {
      val originNoteId = "origin-1"
      val targetNoteId = "target-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      // Path via EMBED
      val embedPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.EMBED,
            remainingDepthAtThisStep = 4,
            evaluatedNoteLink = null,
          ),
        ),
      )

      // Path via NAMED_WIKI_LINK (different final step identity)
      val wikiLinkPath = ArrivalPath(
        originNoteId = originNoteId,
        steps = listOf(
          ArrivalStep(
            fromNoteId = originNoteId,
            toNoteId = targetNoteId,
            linkType = GraphLinkType.NAMED_WIKI_LINK,
            remainingDepthAtThisStep = 0,
            evaluatedNoteLink = null,
          ),
        ),
      )

      accumulator.addArrival(targetNoteId, embedPath)
      accumulator.addArrival(targetNoteId, wikiLinkPath)

      describe("WHEN buildResult") {
        it("THEN both paths are preserved because they have different final step identities") {
          val result = accumulator.buildResult(fakeNoteResolver, 0L)
          val targetNode = result.nodes.first()
          targetNode.arrivalPaths.size shouldBe 2
        }
      }
    }

    describe("GIVEN accumulator with traversal time") {
      val originNoteId = "origin-1"
      val accumulator = ResultAccumulator(listOf(originNoteId))

      val arrivalPath = ArrivalPath(originNoteId = originNoteId, steps = emptyList())
      accumulator.addArrival(originNoteId, arrivalPath)

      describe("WHEN buildResult with traversalTimeMs = 42") {
        it("THEN metadata has correct traversalTimeMs") {
          val result = accumulator.buildResult(fakeNoteResolver, 42L)
          result.metadata.traversalTimeMs shouldBe 42L
        }

        it("THEN metadata has correct totalNodesDiscovered") {
          val result = accumulator.buildResult(fakeNoteResolver, 42L)
          result.metadata.totalNodesDiscovered shouldBe 1
        }
      }
    }
  })
