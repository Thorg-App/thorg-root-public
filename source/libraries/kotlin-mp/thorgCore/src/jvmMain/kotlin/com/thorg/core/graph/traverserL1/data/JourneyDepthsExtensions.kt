package com.thorg.core.graph.traverserL1.data

fun JourneyDepths.getDepthFor(linkType: GraphLinkType): Int =
  when (linkType) {
    GraphLinkType.EMBED -> embed
    GraphLinkType.HIERARCHY_DOWN -> hierarchyDown
    GraphLinkType.NAMED_WIKI_LINK -> namedWikiLink
    GraphLinkType.UNNAMED_WIKI_LINK -> unnamedWikiLink
    GraphLinkType.EMBED_INCOMING -> incomingEmbed
    GraphLinkType.NAMED_WIKI_LINK_INCOMING -> incomingNamedWikiLink
    GraphLinkType.UNNAMED_WIKI_LINK_INCOMING -> incomingUnnamedWikiLink
    GraphLinkType.HIERARCHY_UP -> error("HIERARCHY_UP not used in normal traversal")
  }

fun JourneyDepths.decrementFor(linkType: GraphLinkType): JourneyDepths =
  when (linkType) {
    GraphLinkType.EMBED -> copy(embed = embed - 1)
    GraphLinkType.HIERARCHY_DOWN -> copy(hierarchyDown = hierarchyDown - 1)
    GraphLinkType.NAMED_WIKI_LINK -> copy(namedWikiLink = namedWikiLink - 1)
    GraphLinkType.UNNAMED_WIKI_LINK -> copy(unnamedWikiLink = unnamedWikiLink - 1)
    GraphLinkType.EMBED_INCOMING -> copy(incomingEmbed = incomingEmbed - 1)
    GraphLinkType.NAMED_WIKI_LINK_INCOMING -> copy(incomingNamedWikiLink = incomingNamedWikiLink - 1)
    GraphLinkType.UNNAMED_WIKI_LINK_INCOMING -> copy(incomingUnnamedWikiLink = incomingUnnamedWikiLink - 1)
    GraphLinkType.HIERARCHY_UP -> error("HIERARCHY_UP not used in normal traversal")
  }
