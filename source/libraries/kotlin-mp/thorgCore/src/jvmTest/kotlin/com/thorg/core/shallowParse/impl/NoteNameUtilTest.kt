package com.thorg.core.shallowParse.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.noteName.NoteNameUtil
import io.kotest.matchers.shouldBe

class NoteNameUtilTest :
  AsgardDescribeSpec({

    describe("extractLastPartOfNoteName() tests") {
      it("should return the last part of a note name") {
        val noteName = "this.is.a.note.name"
        val lastPart = NoteNameUtil.extractLastPartOfNoteName(noteName)
        lastPart shouldBe "name"
      }

      it("should return the last part of a note name when there is no parent note") {
        val noteName = "name"
        val lastPart = NoteNameUtil.extractLastPartOfNoteName(noteName)
        lastPart shouldBe "name"
      }
    }

    describe("extractParentNoteName") {
      it("should return null if there is no . in the name") {
        NoteNameUtil.generateParentNoteName("test-name-without-dot") shouldBe null
      }

      it("should return last part of note name if lowercase") {
        NoteNameUtil.generateParentNoteName("test-name.with.dot") shouldBe "test-name.with"
      }
    }

    describe("searchStringToNoteName") {

      it("should replace spaces with dashes") {
        NoteNameUtil.searchStringToNoteName("hi world there") shouldBe "hi-world-there"
      }

      it("should not change already-dashed input") {
        NoteNameUtil.searchStringToNoteName("already-dashed") shouldBe "already-dashed"
      }

      it("should return single word unchanged") {
        NoteNameUtil.searchStringToNoteName("single") shouldBe "single"
      }

      it("should return empty string for empty input") {
        NoteNameUtil.searchStringToNoteName("") shouldBe ""
      }

      it("should trim leading and trailing spaces before replacing") {
        NoteNameUtil.searchStringToNoteName("  leading trailing  ") shouldBe "leading-trailing"
      }

      it("should produce multiple dashes for multiple consecutive spaces") {
        NoteNameUtil.searchStringToNoteName("a  b") shouldBe "a--b"
      }
    }

    describe("extractDefaultTitle") {
      it("should return the default title for a single-word note name") {
        val noteName = "this.is.a.note.name"
        val title = NoteNameUtil.extractDefaultTitle(noteName)
        title shouldBe "Name"
      }

      it("should return the default title for a multi-word note name") {
        val noteName = "this.is.a.note.Name-with-multiple-Words"
        val title = NoteNameUtil.extractDefaultTitle(noteName)
        title shouldBe "Name With Multiple Words"
      }
    }
  })
