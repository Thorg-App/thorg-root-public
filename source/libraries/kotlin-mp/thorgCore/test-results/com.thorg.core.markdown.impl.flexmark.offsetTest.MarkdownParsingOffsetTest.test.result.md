---
spec: "com.thorg.core.markdown.impl.flexmark.offsetTest.MarkdownParsingOffsetTest"
status: PASSED
total: 19
passed: 19
failed: 0
skipped: 0
---

- MarkdownLinkOffsetExtractionTest - Focusing on Dendron Style Offsets
  - [PASS] should correctly identify offsets for: Adjacent links, tags, embeds - markdown: "[[link1]]:[[link2]] #tag1 ![[embed1]]"
  - [PASS] should correctly identify offsets for: Embed at the very beginning - markdown: "![[veryStartEmbed]] then text"
  - [PASS] should correctly identify offsets for: Embed link - markdown: "Embed: ![[embedded-resource]]."
  - [PASS] should correctly identify offsets for: Embed link with alias (Dendron style: alias|link) - markdown: "Embed with alias: ![[alt text|resource-name]]."
  - [PASS] should correctly identify offsets for: Link with alias - markdown: "Obsidian: [[alias|link]]."
  - [PASS] should correctly identify offsets for: Link with special characters in alias or link (Dendron: alias|link) - markdown: "Test: [[alias with spaces|link-with-hyphens]]. More text."
  - [PASS] should correctly identify offsets for: Links and tags mixed with CJK characters - markdown: "文本 [[链接1]] 和 #标签1 然后 ![[嵌入2]]。"
  - [PASS] should correctly identify offsets for: Multiple links and tags - markdown: "[[link1]] and #tag1 then ![[embed2]]."
  - [PASS] should correctly identify offsets for: No links - markdown: "Just plain text here."
  - [PASS] should correctly identify offsets for: Simple tag within text (space after tag) - markdown: "This has a #tag and some text."
  - [PASS] should correctly identify offsets for: Simple wiki link - markdown: "This is a [[simple-link]]."
  - [PASS] should correctly identify offsets for: Simple wiki link on new line - markdown: "This is a [[simple-link]]."
  - [PASS] should correctly identify offsets for: Tag at end of string - markdown: "Ends with #endtag"
  - [PASS] should correctly identify offsets for: Tag at the very beginning - markdown: "#startTag then text"
  - [PASS] should correctly identify offsets for: Tag with comma at the end - markdown: "This has a #tag, some words."
  - [PASS] should correctly identify offsets for: Tag with dot at the end - markdown: "This has a #tag. Some sentence."
  - [PASS] should correctly identify offsets for: Tag with forward slash at the end - markdown: "Another #tag/some/path here."
  - [PASS] should correctly identify offsets for: Wiki link with alias (Dendron style: alias|link) - markdown: "A [[cool alias|actual-link]]."
  - [PASS] should correctly identify offsets for: WikiLink at the very beginning - markdown: "[[veryStartLink]] then text"
