package com.thorg.core.markdown.parse.data

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.util.verifyInNonRelease
import com.asgard.core.util.verifyInNonReleaseIsLowercase
import com.thorg.core.data.core.Note
import kotlin.jvm.JvmInline

/**
 * This could be [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq) for a simple link
 * or [Fully Qualified Note Name](thorg://notes/bciwunu0tizpfjz7y661o1l) for a link that
 * has a vault.
 *
 * This does NOT have an anchor.
 *
 * ### Examples:
 * [[LINK-1]] -> link-1
 * [[link-1#header-1]] -> link-1
 * [[vault-1/path/some-note#anchor]] -> vault-1/path/some-note
 * [[dendron://vault-1/note.name]] -> vault-1/note.name
 * #MyTag -> tags.mytag
 * #some-tag -> tags.some-tag
 *
 * Implemented as [value type](https://kotlinlang.org/docs/inline-classes.html#inline-classes-vs-type-aliases)
 * to limit the overhead.
 * */
@JvmInline
value class PointsToAnchorlessLowercase(
  val value: String,
) {
  init {
    verifyInNonReleaseIsLowercase(value)
  }

  fun vaultName(): String? {
    val pathParts = this.value.split("/")

    return if (pathParts.size > 1) pathParts[0] else null
  }

  fun noteName(): String {
    val pathParts = this.value.split("/")

    // Return everything after the vault name (if it exists)
    val notePath =
      if (pathParts.size > 1) {
        pathParts.drop(1).joinToString("/")
      } else {
        this.value
      }

    // Remove any anchor fragments (anything after "#")
    return notePath
  }

  fun doesPointToNote(previouslyUnresolvedNote: Note): Boolean {
    val byName = this.value == previouslyUnresolvedNote.noteNameLowercase
    val byFullyQualifiedName = this.value == previouslyUnresolvedNote.fullyQualifiedNameLowercase

    return byName || byFullyQualifiedName
  }

  fun doesVaultLesslyPointsTo(targetNote: Note): Boolean {
    verifyInNonRelease(
      {
        vaultName() == null
      },
      {
        MessageWithValues(
          "This method should only be called when the link does not have a vault. vault name found",
          Val(vaultName(), ValType.VAULT_NAME),
        )
      },
    )

    return this.value == targetNote.noteNameLowercase
  }

  fun isEmpty(): Boolean = value.isEmpty()

  companion object
}
