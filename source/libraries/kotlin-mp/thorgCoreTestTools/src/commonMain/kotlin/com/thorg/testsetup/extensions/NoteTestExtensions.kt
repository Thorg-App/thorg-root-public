package com.thorg.testsetup.extensions

import com.thorg.core.data.core.Note

infix fun Note.shouldHaveSameIdNameContent(other: Note) {
  if (this.id != other.id) {
    throw AssertionError(
      "Note id [${this.id}] is not the same as expected id [${other.id}]." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN) +
        other.formatMarkdownForException(OriginOrTarget.TARGET),
    )
  }

  if (this.noteNameOriginalCase != other.noteNameOriginalCase) {
    throw AssertionError(
      "Note name [${this.noteNameOriginalCase}] is not the same as expected name [${other.noteNameOriginalCase}]." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN) +
        other.formatMarkdownForException(OriginOrTarget.TARGET),
    )
  }

  if (this.markdownContentRaw() != other.markdownContentRaw()) {
    throw AssertionError(
      "Note content is not the same as expected content." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN) +
        other.formatMarkdownForException(OriginOrTarget.TARGET),
    )
  }
}

suspend fun Note.shouldNotHaveIncomingLinks() {
  if (this.anyBacklinks()) {
    throw AssertionError(
      "Note [${this.id}] has an incoming link, but it was expected to not have any." +
        this.formatMarkdownForException(OriginOrTarget.TARGET) +
        ". Incoming backlinks are coming from origin note ids: " +
        this
          .incomingBacklinks()
          .links
          .map { it.originId },
    )
  }
}

private suspend fun Note.anyBacklinks(): Boolean = this.incomingBacklinks().links.isNotEmpty()

suspend fun Note.shouldNotHaveIncomingLinksFrom(originNote: Note) {
  if (anyBacklinksFrom(originNote)) {
    throw AssertionError(
      "Note [${this.id}] has an incoming link from [${originNote.id}], but it was expected to not have any." +
        this.formatMarkdownForException(OriginOrTarget.TARGET) +
        originNote.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

suspend fun Note.shouldNotHaveResolvedLinks() {
  if (this.outgoingLinks().resolved.isNotEmpty()) {
    throw AssertionError(
      "Note [${this.id}] has resolved links, but it was expected to not have any." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

suspend fun Note.shouldHaveUnresolvedLinks() {
  if (this.outgoingLinks().unresolved.isEmpty()) {
    throw AssertionError(
      "Note [${this.id}] does not have any unresolved links, but it was expected to have some." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

suspend fun Note.shouldNotHaveUnresolvedLinks() {
  if (this.outgoingLinks().unresolved.isNotEmpty()) {
    throw AssertionError(
      "Note [${this.id}] has unresolved links, but it was expected to not have any." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

suspend fun Note.shouldHaveIncomingLinkFrom(originNote: Note) {
  if (!anyBacklinksFrom(originNote)) {
    throw AssertionError(
      "Note [${this.id}] does not have an incoming link from [${originNote.id}], but it was expected to have one." +
        this.formatMarkdownForException(OriginOrTarget.TARGET) +
        originNote.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

private suspend fun Note.anyBacklinksFrom(originNote: Note) =
  this.incomingBacklinks().links.any {
    it.originId == originNote.id
  }

suspend fun Note.assertNoOutgoingLinksTo(otherNote: Note) {
  val foundMatch = hasOutgoingTargetTo(otherNote)

  if (foundMatch) {
    throw AssertionError(
      "Note [${this.id}] has an outgoing link to [${otherNote.id}], but it was expected to not have any." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

suspend fun Note.shouldHaveSingleOutgoingLinkToSingleTarget(otherNote: Note) {
  val foundMatch = hasOutgoingTargetTo(otherNote)

  if (!foundMatch) {
    throw AssertionError(
      "Note [${this.id}] does not have an outgoing link to [${otherNote.id}], but it was expected to have one." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }

  if (this.outgoingLinks().size != 1) {
    throw AssertionError(
      "Note [${this.id}] has more than one outgoing link, but it was expected to have only one." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }

  if (this
      .outgoingLinks()
      .first()
      .directTargets
      .size() != 1
  ) {
    throw AssertionError(
      "Note [${this.id}] has more than one outgoing link to the same target, but it was expected to have only one." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

suspend fun Note.shouldHaveOutgoingLinkTo(otherNote: Note) {
  val foundMatch = hasOutgoingTargetTo(otherNote)

  if (!foundMatch) {
    throw AssertionError(
      "Note [${this.id}] does not have an outgoing link to [${otherNote.id}], but it was expected to have one." +
        this.formatMarkdownForException(OriginOrTarget.ORIGIN),
    )
  }
}

private fun Note.formatMarkdownForException(noteOriginOrTarget: OriginOrTarget) =
  "\n$noteOriginOrTarget content: ($file)\n" +
    "---------------------------------------------------------------------------------\n" +
    "${this.file.readText()}\n" +
    "---------------------------------------------------------------------------------"

private suspend fun Note.hasOutgoingTargetTo(otherNote: Note) =
  this.outgoingLinks().resolved.any {
    it.directTargets.containsId(
      otherNote.id,
    )
  }

private enum class OriginOrTarget {
  ORIGIN,
  TARGET,
}
