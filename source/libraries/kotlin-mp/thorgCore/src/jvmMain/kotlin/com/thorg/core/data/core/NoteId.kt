package com.thorg.core.data.core

/**
 * [id in frontmatter](thorg://notes/5wq691vs7bkjf59xd629c3l)
 *
 * For now, it is a type alias which doesn't add safety guardrails,
 * just makes the code look a bit more explicit.
 *
 * We can consider making this 'value type' which would enforce the type safety,
 * and in most cases should not affect performance. However, 'value class' appears
 * to cause potential boxing when using in generics.*/
typealias NoteId = String

/** Note id in the context of link, where the link is pointing to (target note id) */
typealias TargetNoteId = NoteId

/** Note id in the context of link, from where the link is coming from (origin note id) */
typealias OriginNoteId = NoteId
