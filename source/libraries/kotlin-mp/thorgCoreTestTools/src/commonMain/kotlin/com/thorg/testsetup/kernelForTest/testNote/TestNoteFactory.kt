package com.thorg.testsetup.kernelForTest.testNote

import com.thorg.core.data.core.Vault

interface TestNoteFactory {
  suspend fun createTestNote(
    name: String,
    markdownRawContent: String = "",
    vault: Vault? = null,
  ): TestNote

  /**
   * @param childSuffixName suffix of the name (not entire name), example if you already
   * have a note 'h1.h2' and want to add a child 'h3', childSuffixName would just be 'h3'
   *
   * @return child created note */
  suspend fun createChildNote(
    parent: TestNote,
    childSuffixName: String,
    markdownRawContent: String = "",
  ): TestNote
}
