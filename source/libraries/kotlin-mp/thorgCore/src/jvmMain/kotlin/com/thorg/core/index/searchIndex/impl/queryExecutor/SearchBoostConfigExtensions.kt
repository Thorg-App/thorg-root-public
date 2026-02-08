package com.thorg.core.index.searchIndex.impl.queryExecutor

import com.thorg.core.index.searchIndex.impl.data.IndexDocumentFieldName
import com.thorg.core.orchestration.config.SearchBoostConfig

/**
 * Extension function to get boost value for a specific field from config.
 *
 * Uses exhaustive when to ensure all enum values are mapped at compile-time.
 * This creates knowledge duplication between enum and config properties,
 * but provides compile-time safety when new fields are added to the enum.
 */
fun SearchBoostConfig.getBoostFor(fieldName: IndexDocumentFieldName): Float =
  when (fieldName) {
    IndexDocumentFieldName.NOTE_ID -> noteIdBoost
    IndexDocumentFieldName.TITLE -> titleBoost
    IndexDocumentFieldName.TITLE_EXACT -> titleExactBoost
    IndexDocumentFieldName.TITLE_WITH_ANCESTORS -> titleWithAncestorsBoost
    IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT -> titleWithAncestorsExactBoost
    IndexDocumentFieldName.CONTENT -> contentBoost
    IndexDocumentFieldName.CONTENT_EXACT -> contentExactBoost
    IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_SEARCH -> noteNameForSearchBoost
    IndexDocumentFieldName.NOTE_NAME_LOWERCASE_FOR_LOOKUP -> noteNameForLookupBoost
    IndexDocumentFieldName.VAULT_NAME_LOWERCASE -> vaultNameForSearchBoost
    IndexDocumentFieldName.DESCRIPTION -> descriptionBoost
    IndexDocumentFieldName.DESCRIPTION_EXACT -> descriptionExactBoost
    IndexDocumentFieldName.UPDATED_MILLIS -> updatedMillisBoost
    IndexDocumentFieldName.VISITED_MILLIS -> visitedMillisBoost
    IndexDocumentFieldName.OS_UPDATED_MILLIS -> osUpdatedMillisBoost
  }
