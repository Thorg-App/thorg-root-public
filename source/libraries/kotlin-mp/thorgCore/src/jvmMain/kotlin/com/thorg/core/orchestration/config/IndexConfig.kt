package com.thorg.core.orchestration.config

import kotlinx.serialization.Serializable

@Serializable
data class DocumentStorageConfig(
  // TODO: looking at this I wonder whether this should be hardcoded instead of supposed
  // wire up for configuration, I am struggling to find a use case where this would make
  // sense to tweak as configuration. While exposing possibility of shooting the user
  // in the foot.
  /**
   * FALSE -> Field.Store.NO (DEFAULT)
   *
   * TRUE -> Field.Store.YES
   *
   * The Field.Store.YES parameter indicates that the field's original value
   * should be stored in the index, making it retrievable when you fetch the
   * document. In the context of Lucene's TextField, this is useful when you
   * not only want to perform search queries on the "title" field but also
   * retrieve the original "title" value when you fetch the document from
   * the index.
   *
   * Thinking that we will want to get the Note object after finding the matches
   * in the index:
   * - so that we have the most up-to-date data.
   * - avoid storing extra data in the index (presuming faster indexing)
   *
   * Hence, setting the flag to default to `Field.Store.NO` for a typical text field.
   * */
  val textFieldShouldStoreOriginalTextValueDefault: Boolean = false,
)

@Serializable
data class IndexConfig(
  val documentStorageConfig: DocumentStorageConfig = DocumentStorageConfig(),
  val searchBoostConfig: SearchBoostConfig = SearchBoostConfig.legacy(),
)
