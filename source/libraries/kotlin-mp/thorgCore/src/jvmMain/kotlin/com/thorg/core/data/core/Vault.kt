package com.thorg.core.data.core

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.ExternallyDocumented
import com.thorg.core.data.core.vault.VaultManager

/** Use [VaultManager] to get instances of this interface. */
interface Vault :
  ExternallyDocumented,
  AsgardSerializable {
  /** Directory where the actual notes are. */
  val directory: Directory

  /** root.md file */
  val rootNoteFile: File

  /** [Vault Name](thorg://notes/ldfcvon2mjj6o0q93asxh0m) */
  @AnchorPoint("anchor_point.7s8pC8qLDKKguJ15hJa7uUrG")
  val name: String

  val nameLowercase: String

  /** List of note markdown files within this vault. */
  fun noteCandidateFiles(): List<File>
}
