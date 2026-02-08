package com.thorg.core.testExtensions

import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.util.uuidFactory
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.mutate.NoteMutator

suspend fun ThorgKernel.createNewNote(
  noteName: String = "testNote_${uuidFactory().randomUUID()}",
  noteContent: String = "$noteName-content",
  frontMatter: FrontMatter = FrontMatter(InternalYamlMap(emptyMap())),
  vault: Vault? = null,
  eventStrategy: NoteMutator.EventStrategy = NoteMutator.DEFAULT_EVENT_STRATEGY_TRIGGER,
): Note {
  val resolvedVault = vault ?: this.workspace().getVaults().first()
  return this.workspace().noteMutator.createNewNote(
    noteName,
    noteContent,
    frontMatter,
    resolvedVault,
    eventStrategy,
  )
}
