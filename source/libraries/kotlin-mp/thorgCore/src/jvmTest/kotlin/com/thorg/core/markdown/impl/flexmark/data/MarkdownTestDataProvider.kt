package com.thorg.core.markdown.impl.flexmark.data

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.international.ForeignWordDataProvider
import com.thorg.core.markdown.impl.flexmark.data.definition.ExpectedWikiLinkData
import com.thorg.core.markdown.impl.flexmark.data.definition.FileWithExpectedWikiLinkData
import com.thorg.core.markdown.impl.flexmark.data.definition.Markdown
import com.thorg.core.markdown.parse.data.Anchor
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiEmbed
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiLink
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiTag

/**
 * See [com.thorg.core.markdown.impl.flexmark.MarkdownParsingWithWikiLinkExtractionTest]
 * for usage of this test data.
 * */
object MarkdownTestDataProvider {
  fun testData(): Map<String, List<FileWithExpectedWikiLinkData>> =
    mapOf(
      Pair("Single Link", singleLinkCases()),
      Pair("Links with Special Characters", linksWithSpecialChars()),
      Pair("Links in Tables", linksInTables()),
      Pair("Links in Lists", linksInLists()),
      Pair("Links with Paths", linksWithPaths()),
      Pair("Unicode/International Wiki Link", unicodeWikiLinkCases()),
      Pair("Links with Dendron Prefix", linksWithDendronPrefix()),
      Pair("Alias", aliasTestCases()),
      Pair("Block Anchor Ref", blockAnchorRefCases()),
      Pair("Multiple Links", multipleLinksCases()),
      Pair("Should Ignore Link", shouldIgnoreLinkCases()),
      Pair("Malformed", malformedCases()),

      // Tag test cases
      // [Tag Parsing Regex](thorg://notes/myy11mxb6e2k9jh4yazpylg)
      // @AnchorPoint("anchor_point.DptLKep751Vth2JBFxzChhe3.E")
      Pair("Tag Link", tagLinkCases()),
      Pair("NOT a TAG (but has #)", notATagCases()),
      Pair("Unicode/International in Tag", unicodeTagCases()),
    )

  private fun notATagCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Tag inside code block (3 ticks)",
        inputMarkdown =
          Markdown(
            """
```
#tag-in-code
```
""",
          ),
        expectedLinks = emptyList(),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag inside code block (1 tick)",
        inputMarkdown = Markdown("`#tag-in-code`"),
        expectedLinks = emptyList(),
      ),
      FileWithExpectedWikiLinkData(
        description = "No tag if attached to word",
        inputMarkdown = Markdown("word#notatag"),
        expectedLinks = emptyList(),
      ),
      FileWithExpectedWikiLinkData(
        description = "# char by itself within the line (not a tag)",
        inputMarkdown = Markdown("before # after"),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "# starting line (heading, not a tag)",
        inputMarkdown =
          Markdown(
            """
# after
            """,
          ),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "## starting line (heading, not a tag)",
        inputMarkdown =
          Markdown(
            """
## after
            """,
          ),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "### starting line (heading, not a tag)",
        inputMarkdown =
          Markdown(
            """
### after
            """,
          ),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "# with just a dot (not a tag)",
        inputMarkdown = Markdown("before #. after"),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "# with just a comma , (not a tag)",
        inputMarkdown = Markdown("before #, after"),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "with a singe number #1 (not a tag)",
        inputMarkdown = Markdown("before #1 after"),
        expectedLinks = listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "with a single larget number #123456789 (not a tag)",
        inputMarkdown = Markdown("before #123456789 after"),
        expectedLinks = listOf(),
      ),
    )

  private fun unicodeWikiLinkCases(): List<FileWithExpectedWikiLinkData> =
    ForeignWordDataProvider.getExamplesList().map { fwe ->
      FileWithExpectedWikiLinkData(
        description = "[${fwe.languageCode}] International word [${fwe.word}] in link",
        inputMarkdown =
          Markdown(
            """
[[${fwe.word}]]
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = fwe.word, pageRef = fwe.word),
          ),
      )
    }

  private fun unicodeTagCases(): List<FileWithExpectedWikiLinkData> =
    ForeignWordDataProvider.getExamplesList().map { fwe ->
      FileWithExpectedWikiLinkData(
        description = "[${fwe.languageCode}] International word [${fwe.word}] in tag",
        inputMarkdown =
          Markdown(
            """
before #${fwe.word} after 
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData.tag(fwe.word),
          ),
      )
    }

  private fun linksInTables(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Simple wiki link in table cell",
        inputMarkdown =
          Markdown(
            """
| Header 1 | Header 2 |
|----------|----------|
| Cell 1   | [[link-1]] |
| Cell 3   | Cell 4   |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Multiple links in single table cell",
        inputMarkdown =
          Markdown(
            """
| Header 1 | Header 2 |
|----------|----------|
| Cell 1   | [[link-1]]![[embed-1]][[link-2]] |
| Cell 3 [[link-3]]   | Cell 4   |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(link = "embed-1", pageRef = "embed-1", nodeType = WikiEmbed::class),
            ExpectedWikiLinkData(link = "link-2", pageRef = "link-2"),
            ExpectedWikiLinkData(link = "link-3", pageRef = "link-3"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Alias wiki link in table cell (Dendron/Obsidian)",
        inputMarkdown =
          Markdown(
            dendron = """
| Header 1 | Header 2             |
|----------|----------------------|
| Cell 1   | [[Alias|link-alias]] |
      """,
            obsidian = """
| Header 1 | Header 2             |
|----------|----------------------|
| Cell 1   | [[link-alias|Alias]] |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-alias",
              pageRef = "link-alias",
              alias = "Alias",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded link in table cell",
        inputMarkdown =
          Markdown(
            """
| Header 1 | Header 2     |
|----------|--------------|
| Cell 1   | ![[embed-1]] |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiEmbed::class,
              link = "embed-1",
              pageRef = "embed-1",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag in table cell",
        inputMarkdown =
          Markdown(
            """
| Header 1 | Header 2 |
|----------|----------|
| Cell 1   | #tag-in-table |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData.tag("tag-in-table"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Multiple links and tags in various cells",
        inputMarkdown =
          Markdown(
            dendron = """
| Header [[link-header]] | Header 2             |
|------------------------|----------------------|
| #tag1 [[link-1]]       | Cell with ![[embed-1]] |
| [[Alias|link-alias]]   | #tag2                |
      """,
            obsidian = """
| Header [[link-header]] | Header 2             |
|------------------------|----------------------|
| #tag1 [[link-1]]       | Cell with ![[embed-1]] |
| [[link-alias|Alias]]   | #tag2                |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-header", pageRef = "link-header"),
            ExpectedWikiLinkData.tag("tag1"),
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(
              nodeType = WikiEmbed::class,
              link = "embed-1",
              pageRef = "embed-1",
            ),
            ExpectedWikiLinkData(link = "link-alias", pageRef = "link-alias", alias = "Alias"),
            ExpectedWikiLinkData.tag("tag2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Links with header and block refs in table cells",
        inputMarkdown =
          Markdown(
            dendron = """
| Col A                    | Col B                           |
|--------------------------|---------------------------------|
| [[link-1#header-1]]      | [[#^block-id-1]]                |
| ![[embed-1#^block-id-2]] | [[Alias|link-2#^block-id-3]]    |
      """,
            obsidian = """
| Col A                    | Col B                           |
|--------------------------|---------------------------------|
| [[link-1#header-1]]      | [[#^block-id-1]]                |
| ![[embed-1#^block-id-2]] | [[link-2#^block-id-3|Alias]]    |
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1#header-1", pageRef = "link-1", anchorRef = "header-1"),
            ExpectedWikiLinkData(
              link = "#^block-id-1",
              pageRef = "",
              anchorRef = "block-id-1",
              anchorType = Anchor.Type.BLOCK,
            ),
            ExpectedWikiLinkData(
              nodeType = WikiEmbed::class,
              link = "embed-1#^block-id-2",
              pageRef = "embed-1",
              anchorRef = "block-id-2",
              anchorType = Anchor.Type.BLOCK,
            ),
            ExpectedWikiLinkData(
              link = "link-2#^block-id-3",
              pageRef = "link-2",
              alias = "Alias",
              anchorRef = "block-id-3",
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
    )

  private fun linksWithSpecialChars(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Wiki link with underscore (dont strip underscore)",
        inputMarkdown =
          Markdown(
            """
[[_link-1_]]
[[__link-2__]]
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "_link-1_", pageRef = "_link-1_"),
            ExpectedWikiLinkData(link = "__link-2__", pageRef = "__link-2__"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Bolded Wiki link with stars outside",
        inputMarkdown =
          Markdown(
            """
**[[link-1]]**
*[[link-2]]*
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(link = "link-2", pageRef = "link-2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Bolded Wiki link with underscores outside",
        inputMarkdown =
          Markdown(
            """
__[[link-1]]__
_[[link-2]]_
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(link = "link-2", pageRef = "link-2"),
          ),
      ),
    )

  private fun malformedCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "malformed link with no closing brackets",
        inputMarkdown =
          Markdown(
            dendron = """
[[link-start-never-end  [[then-valid-link]]
[[valid-link-next-line]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "then-valid-link",
              pageRef = "then-valid-link",
            ),
            ExpectedWikiLinkData(
              link = "valid-link-next-line",
              pageRef = "valid-link-next-line",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "malformed link end on new line",
        inputMarkdown =
          Markdown(
            dendron = """
[[link-start-ends-on-new-line
ending]]
        """,
          ),
        expectedLinks =
          listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "malformed because its empty",
        inputMarkdown =
          Markdown(
            dendron = """
[[]]
        """,
          ),
        expectedLinks =
          listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "malformed link because it only has single space",
        inputMarkdown =
          Markdown(
            dendron = """
[[ ]]
        """,
          ),
        expectedLinks =
          listOf(),
      ),
      FileWithExpectedWikiLinkData(
        description = "malformed link because it only has multiple spaces",
        inputMarkdown =
          Markdown(
            dendron = """
[[   ]]
        """,
          ),
        expectedLinks =
          listOf(),
      ),
    )

  private fun linksWithDendronPrefix(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "With dendron prefix",
        inputMarkdown =
          Markdown(
            dendron = """
[[dendron://vault-1/note-1]]
[[alias-1|dendron://vault-1/note-2]]
![[dendron://vault-2/note-3]]

        """,
            obsidian =
              """
[[dendron://vault-1/note-1]]
[[dendron://vault-1/note-2|alias-1]]
![[dendron://vault-2/note-3]]
              """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "dendron://vault-1/note-1",
              pageRef = "vault-1/note-1",
            ),
            ExpectedWikiLinkData(
              link = "dendron://vault-1/note-2",
              pageRef = "vault-1/note-2",
              alias = "alias-1",
            ),
            ExpectedWikiLinkData(
              nodeType = WikiEmbed::class,
              link = "dendron://vault-2/note-3",
              pageRef = "vault-2/note-3",
            ),
          ),
      ),
    )

  private fun linksInLists(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Simple wiki link in unordered list",
        inputMarkdown =
          Markdown(
            """- Item 1
- Item with [[link-1]]
- Item 3
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Simple wiki link in ordered list",
        inputMarkdown =
          Markdown(
            """1. Item 1
2. Item with [[link-1]]
3. Item 3
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Alias wiki link in list item (Dendron/Obsidian)",
        inputMarkdown =
          Markdown(
            dendron = """- Item with [[Alias|link-alias]]""",
            obsidian = """- Item with [[link-alias|Alias]]""",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-alias",
              pageRef = "link-alias",
              alias = "Alias",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded link in list item",
        inputMarkdown =
          Markdown(
            """* Item with ![[embed-1]]""",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiEmbed::class,
              link = "embed-1",
              pageRef = "embed-1",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag in list item",
        inputMarkdown =
          Markdown(
            """- Item with #tag-in-list""",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData.tag("tag-in-list"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Multiple links and tags in one list item",
        inputMarkdown =
          Markdown(
            dendron = """- Item with [[link-1]], #tag1, ![[embed-1]], and [[Alias|link-alias]] #tag2""",
            obsidian = """- Item with [[link-1]], #tag1, ![[embed-1]], and [[link-alias|Alias]] #tag2""",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData.tag("tag1"),
            ExpectedWikiLinkData(nodeType = WikiEmbed::class, link = "embed-1", pageRef = "embed-1"),
            ExpectedWikiLinkData(link = "link-alias", pageRef = "link-alias", alias = "Alias"),
            ExpectedWikiLinkData.tag("tag2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Links and tags in nested lists",
        inputMarkdown =
          Markdown(
            """- Item 1 [[link-1]]
  - Nested item 1.1 #tag1
  - Nested item 1.2 with ![[embed-1]]
    - double nested item - 1
    - double nested item - 2 #tag2 
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData.tag("tag1"),
            ExpectedWikiLinkData(nodeType = WikiEmbed::class, link = "embed-1", pageRef = "embed-1"),
            ExpectedWikiLinkData.tag("tag2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Links with header and block refs in list items",
        inputMarkdown =
          Markdown(
            dendron = """- Item with [[link-1#header-1]]
- Item with [[#^block-id-1]]
- Item with ![[embed-1#^block-id-2]]
- Item with [[Alias|link-2#^block-id-3]]
      """,
            obsidian = """- Item with [[link-1#header-1]]
- Item with [[#^block-id-1]]
- Item with ![[embed-1#^block-id-2]]
- Item with [[link-2#^block-id-3|Alias]]
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1#header-1", pageRef = "link-1", anchorRef = "header-1"),
            ExpectedWikiLinkData(
              link = "#^block-id-1",
              pageRef = "",
              anchorRef = "block-id-1",
              anchorType = Anchor.Type.BLOCK,
            ),
            ExpectedWikiLinkData(
              nodeType = WikiEmbed::class,
              link = "embed-1#^block-id-2",
              pageRef = "embed-1",
              anchorRef = "block-id-2",
              anchorType = Anchor.Type.BLOCK,
            ),
            ExpectedWikiLinkData(
              link = "link-2#^block-id-3",
              pageRef = "link-2",
              alias = "Alias",
              anchorRef = "block-id-3",
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
    )

  private fun linksWithPaths(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "With path no extension",
        inputMarkdown =
          Markdown(
            dendron = """
[[sub-folder-1/sub-folder-2/note-1]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "sub-folder-1/sub-folder-2/note-1",
              pageRef = "sub-folder-1/sub-folder-2/note-1",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "With path with extension",
        inputMarkdown =
          Markdown(
            // The challenge here is that if we start treating something like '.js' as extension
            // during parsing step then we can mis-interpret a note like 'file-format.js' as javascript
            // file while it's a note about JS.
            dendron = """
[[sub-folder-1/sub-folder-2/note-1.md]]
[[sub-folder/notes-about-file-formats.js]]
[[sub-folder/notes-about-file-formats.txt]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "sub-folder-1/sub-folder-2/note-1.md",
              pageRef = "sub-folder-1/sub-folder-2/note-1.md",
            ),
            ExpectedWikiLinkData(
              link = "sub-folder/notes-about-file-formats.js",
              pageRef = "sub-folder/notes-about-file-formats.js",
            ),
            ExpectedWikiLinkData(
              link = "sub-folder/notes-about-file-formats.txt",
              pageRef = "sub-folder/notes-about-file-formats.txt",
            ),
          ),
      ),
    )

  private fun aliasTestCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "With alias, no heading ref",
        inputMarkdown =
          Markdown(
            dendron = "[[plain alias|destination]]",
            obsidian = "[[destination|plain alias]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "destination",
              pageRef = "destination",
              alias = "plain alias",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "With alias, with spaces, with heading ref",
        inputMarkdown =
          Markdown(
            dendron = "[[alias-1 with space|link with spaces#header-1]]",
            obsidian = "[[link with spaces#header-1|alias-1 with space]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link with spaces#header-1",
              pageRef = "link with spaces",
              anchorRef = "header-1",
              alias = "alias-1 with space",
            ),
          ),
      ),
    )

  private fun blockAnchorRefCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Wiki link with block anchor ref",
        inputMarkdown =
          Markdown(
            "[[link-1#^block-id-1]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-1#^block-id-1",
              pageRef = "link-1",
              anchorRef = "block-id-1",
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Wiki link with only block anchor ref (same document)",
        inputMarkdown =
          Markdown(
            "[[#^block-id-1]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "#^block-id-1",
              pageRef = "",
              anchorRef = "block-id-1",
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Wiki link with alias and block anchor ref",
        inputMarkdown =
          Markdown(
            dendron = "[[alias text|link-1#^block-id-1]]",
            obsidian = "[[link-1#^block-id-1|alias text]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-1#^block-id-1",
              pageRef = "link-1",
              anchorRef = "block-id-1",
              alias = "alias text",
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded link (transclusion) with block anchor ref",
        inputMarkdown =
          Markdown("![[embed-1#^block-id-1]]"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "embed-1#^block-id-1",
              pageRef = "embed-1",
              anchorRef = "block-id-1",
              nodeType = WikiEmbed::class,
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded link (transclusion) with block anchor ref and alias",
        inputMarkdown =
          Markdown(
            dendron = "![[alias text|embed-1#^block-id-1]]",
            obsidian = "![[embed-1#^block-id-1|alias text]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "embed-1#^block-id-1",
              pageRef = "embed-1",
              anchorRef = "block-id-1",
              alias = "alias text",
              nodeType = WikiEmbed::class,
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
    )

  private fun shouldIgnoreLinkCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Link in code block (triple backtick) is not picked up",
        inputMarkdown =
          Markdown(
            """
[[link-1]]

```
[[triple-tick-link-1]]
```

[[link-2]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(link = "link-2", pageRef = "link-2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Link in code block (single backtick) is not picked up",
        inputMarkdown =
          Markdown(
            "[[link-1]]`[[single-tick-link-1]]`[[link-2]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(link = "link-2", pageRef = "link-2"),
          ),
      ),
    )

  private fun singleLinkCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Single wiki link",
        inputMarkdown =
          Markdown(
            """line-1
[[link-1]]
line-3""",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
          ),
      ),
//      FileWithExpectedWikiLinkData(
//        description = "Single wiki link with markdown extension",
//        inputMarkdown =
//          Markdown(
//            """line-1
// [[link-1.md]]
// line-3""",
//          ),
//        expectedMarkdown =
//          Markdown(
//            """line-1
// [[link-1]]
// line-3""",
//          ),
//        expectedLinks =
//          listOf(
//            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
//          ),
//      ),
      FileWithExpectedWikiLinkData(
        description = "Wiki link with only heading ref (same document)",
        inputMarkdown =
          Markdown(
            """
[[#header-1]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "#header-1", pageRef = "", anchorRef = "header-1"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Single link test with heading ref",
        inputMarkdown =
          Markdown(
            """
line-1
[[link-1#header-1]]
line-3
      """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-1#header-1",
              pageRef = "link-1",
              anchorRef = "header-1",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "With numbers & special characters",
        inputMarkdown =
          Markdown(
            """
[[link-with-1234567890-numbers-and-!@$%&()-special-chars]]
[[link-with-(closing-parenthesis-at-end)]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-with-1234567890-numbers-and-!@\$%&()-special-chars",
              pageRef = "link-with-1234567890-numbers-and-!@\$%&()-special-chars",
            ),
            ExpectedWikiLinkData(
              link = "link-with-(closing-parenthesis-at-end)",
              pageRef = "link-with-(closing-parenthesis-at-end)",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded link (transclusion) with header",
        inputMarkdown =
          Markdown(
            """
![[embed-1#header-1]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "embed-1#header-1",
              pageRef = "embed-1",
              anchorRef = "header-1",
              nodeType = WikiEmbed::class,
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded link (transclusion) with header and alias",
        inputMarkdown =
          Markdown(
            dendron = "![[alias-1|embed-1#header-1]]",
            obsidian = "![[embed-1#header-1|alias-1]]",
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "embed-1#header-1",
              pageRef = "embed-1",
              anchorRef = "header-1",
              alias = "alias-1",
              nodeType = WikiEmbed::class,
            ),
          ),
      ),
    )

  private fun multipleLinksCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Back to back on the same line",
        inputMarkdown =
          Markdown(
            """
[[link-1]][[link-2]]
          """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1", pageRef = "link-1"),
            ExpectedWikiLinkData(link = "link-2", pageRef = "link-2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "With heading refs",
        inputMarkdown =
          Markdown(
            """
[[link-1#header-1]]
[[link-2#header-2]]
          """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "link-1#header-1", pageRef = "link-1", anchorRef = "header-1"),
            ExpectedWikiLinkData(link = "link-2#header-2", pageRef = "link-2", anchorRef = "header-2"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Embedded links (transclusion)",
        inputMarkdown =
          Markdown(
            """
![[embed-1]]text![[embed-2]]
![[embed-3]]
        """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(link = "embed-1", pageRef = "embed-1", nodeType = WikiEmbed::class),
            ExpectedWikiLinkData(link = "embed-2", pageRef = "embed-2", nodeType = WikiEmbed::class),
            ExpectedWikiLinkData(link = "embed-3", pageRef = "embed-3", nodeType = WikiEmbed::class),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "with mixed anchor types",
        inputMarkdown =
          Markdown(
            """
[[link-1#header-1]]
[[link-2#^block-id-2]]
          """,
          ),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "link-1#header-1",
              pageRef = "link-1",
              anchorRef = "header-1",
            ),
            ExpectedWikiLinkData(
              link = "link-2#^block-id-2",
              pageRef = "link-2",
              anchorRef = "block-id-2",
              anchorType = Anchor.Type.BLOCK,
            ),
          ),
      ),
    )

  private fun tagLinkCases(): List<FileWithExpectedWikiLinkData> =
    listOf(
      FileWithExpectedWikiLinkData(
        description = "Single simple tag",
        inputMarkdown = Markdown("#task"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#task",
              link = "tags.task",
              pageRef = "tags.task",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag ends with dot case",
        inputMarkdown = Markdown("some I really would like to do some #task1. And then "),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#task1",
              link = "tags.task1",
              pageRef = "tags.task1",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Hierarchical tag",
        inputMarkdown = Markdown("#project.meeting-notes"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#project.meeting-notes",
              link = "tags.project.meeting-notes",
              pageRef = "tags.project.meeting-notes",
            ),
          ),
      ),

      FileWithExpectedWikiLinkData(
        description = "Hierarchical tag ends with dot",
        inputMarkdown = Markdown("We want to take #project.meeting-notes. And then some text"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#project.meeting-notes",
              link = "tags.project.meeting-notes",
              pageRef = "tags.project.meeting-notes",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Hierarchical tag ends with comma",
        inputMarkdown = Markdown("We want to take #project.meeting-notes, And then some text"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#project.meeting-notes",
              link = "tags.project.meeting-notes",
              pageRef = "tags.project.meeting-notes",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Hierarchical tag ends with exclamation mark",
        inputMarkdown = Markdown("We want to take #project.meeting-notes! And then some text"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#project.meeting-notes",
              link = "tags.project.meeting-notes",
              pageRef = "tags.project.meeting-notes",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Hierarchical tag ends with question mark",
        inputMarkdown = Markdown("We want to take #project.meeting-notes? And then some text"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#project.meeting-notes",
              link = "tags.project.meeting-notes",
              pageRef = "tags.project.meeting-notes",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag with hyphens and numbers",
        inputMarkdown = Markdown("Some line #project-alpha-1 with tag"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              nodeType = WikiTag::class,
              alias = "#project-alpha-1",
              link = "tags.project-alpha-1",
              pageRef = "tags.project-alpha-1",
            ),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Multiple tags and wikilink",
        inputMarkdown = Markdown("Link [[regular-link]] then #tag1 and #tag-two"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData(
              link = "regular-link",
              pageRef = "regular-link",
              nodeType = WikiLink::class,
            ),
            ExpectedWikiLinkData.tag("tag1"),
            ExpectedWikiLinkData.tag("tag-two"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag with underscore",
        inputMarkdown = Markdown("some text #tag_1_2"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag_1_2")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag can start with number as long as its followed by letters and not just a number by itself",
        inputMarkdown = Markdown("#1tag"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("1tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag can start with -",
        inputMarkdown = Markdown("#-tag"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("-tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag can start with _",
        inputMarkdown = Markdown("#_tag"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("_tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by end of line",
        inputMarkdown = Markdown("This is the end #final-tag"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("final-tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by dot",
        inputMarkdown = Markdown("This is a #tag."),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by dot, follow by link",
        inputMarkdown = Markdown("This is a #tag.[[link-1]]"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData.tag("tag"),
            ExpectedWikiLinkData.wikiLink("link-1"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by link",
        inputMarkdown = Markdown("This is a #tag[[link-1]]"),
        expectedLinks =
          listOf(
            ExpectedWikiLinkData.tag("tag"),
            ExpectedWikiLinkData.wikiLink("link-1"),
          ),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by comma",
        inputMarkdown = Markdown("This is a #tag,"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by closing parenthesis",
        inputMarkdown = Markdown("This is a (in parenthesis #tag)"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by opening parenthesis",
        inputMarkdown = Markdown("This is a #tag("),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by question mark",
        inputMarkdown = Markdown("Is this a #tag?"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by ampersand",
        inputMarkdown = Markdown("Use #tag&"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Tag followed by exclamation mark",
        inputMarkdown = Markdown("Look, a #tag!"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Hierarchical tag followed by dot",
        inputMarkdown = Markdown("About #tag.with.dot."),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag.with.dot")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Valid hierarchical tag followed by space",
        inputMarkdown = Markdown("About #tag.with.dot then text"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag.with.dot")),
      ),
      FileWithExpectedWikiLinkData(
        description = "Valid tag at end of input",
        inputMarkdown = Markdown("End with #tag"),
        expectedLinks = listOf(ExpectedWikiLinkData.tag("tag")),
      ),
    )
}
