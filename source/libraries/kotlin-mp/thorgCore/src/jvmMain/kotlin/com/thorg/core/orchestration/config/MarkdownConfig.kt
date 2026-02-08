package com.thorg.core.orchestration.config

import com.thorg.core.markdown.parse.data.WikiLinkStyle
import kotlinx.serialization.Serializable

@Serializable
data class MarkdownConfig(
  val wikiLinkStyle: WikiLinkStyle = WikiLinkStyle.ALIAS_FIRST_DENDRON,
)
