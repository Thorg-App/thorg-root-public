package com.thorg.core.data.core.vault.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.core.Vault
import com.thorg.core.extensions.isMarkdownExtension
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 *  Implementation of [[Vault]].
 *
 *  ### Why not private class?
 *  [[VaultImpl]] should be created by [[VaultFactory]]. The only reason why [[VaultImpl]] is
 *  not private is for now for [[com.thorg.serialization.JsonUtil]] to be able to register
 *  [[VaultImpl]] with [[Vault]] interface. */
@Serializable(VaultSerializer::class)
class VaultImpl(
  override val directory: Directory,
  outFactory: OutFactory,
) : Vault {
  private val out: Out = outFactory.getOutForClass(VaultImpl::class)

  /** Primary importance for getting [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm) */
  override val rootNoteFile: File
    get() = directory.resolve("root.md")

  override val name = directory.name
  override val nameLowercase: String = name.lowercase()

  override val docId: ThorgDocNoteId
    get() = ThorgDocNoteId.Vault

  override fun noteCandidateFiles(): List<File> =
    directory
      .listFiles()
      .filter { !it.isDirectory() }
      .filter { it.isMarkdownExtension() }

  override fun toJson(): String = Json.encodeToString(serializer(), this)

  override fun toString(): String = "VaultImpl(directory=$directory)"
}
