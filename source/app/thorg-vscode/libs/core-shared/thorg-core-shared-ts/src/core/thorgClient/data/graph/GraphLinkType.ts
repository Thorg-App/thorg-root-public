/**
 * TypeScript mirror of server-side GraphLinkType enum.
 * Represents different types of links between notes in the graph.
 *
 * Maps to: com.thorg.core.graph.traverserL1.data.GraphLinkType
 */
export enum GraphLinkType {
  EMBED = 'EMBED',
  HIERARCHY_DOWN = 'HIERARCHY_DOWN',
  NAMED_WIKI_LINK = 'NAMED_WIKI_LINK',
  UNNAMED_WIKI_LINK = 'UNNAMED_WIKI_LINK',
  EMBED_INCOMING = 'EMBED_INCOMING',
  NAMED_WIKI_LINK_INCOMING = 'NAMED_WIKI_LINK_INCOMING',
  UNNAMED_WIKI_LINK_INCOMING = 'UNNAMED_WIKI_LINK_INCOMING',

  /**
   * When we traverse the graph we don't want to display ancestors of every node that we
   * have linked to. Hence, HIERARCHY_UP requires special processing. In initial
   * iteration this special processing consists of going up the hierarchy only
   * for origin nodes.
   */
  HIERARCHY_UP = 'HIERARCHY_UP',
}
