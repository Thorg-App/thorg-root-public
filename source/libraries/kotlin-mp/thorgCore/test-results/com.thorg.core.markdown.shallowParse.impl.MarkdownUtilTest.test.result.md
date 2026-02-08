---
spec: "com.thorg.core.markdown.shallowParse.impl.MarkdownUtilTest"
status: PASSED
total: 14
passed: 14
failed: 0
skipped: 0
---

- GIVEN content with no leading newline after separator
  - WHEN split
    - [PASS] THEN content is returned as-is without newline stripping
- GIVEN frontmatter and content
  - WHEN rejoin
    - [PASS] THEN produces valid markdown with separators and content
- GIVEN markdown with CRLF after separator
  - WHEN split
    - [PASS] THEN content has CRLF newline stripped from start
    - [PASS] THEN frontmatter has CRLF newline stripped from start
- GIVEN markdown with LF after separator
  - WHEN split
    - [PASS] THEN content has LF newline stripped from start
    - [PASS] THEN frontmatter has LF newline stripped from start
- GIVEN markdown with empty frontmatter section
  - WHEN split
    - [PASS] THEN content is returned correctly
    - [PASS] THEN frontmatter is empty string
- GIVEN markdown with only one separator
  - WHEN split
    - [PASS] THEN throws MissingFrontmatterException
- GIVEN markdown without frontmatter
  - WHEN split
    - [PASS] THEN throws MissingFrontmatterException
- GIVEN valid markdown - round trip
  - WHEN rejoin then split
    - [PASS] THEN content round-trips with trailing newline from appendLine
    - [PASS] THEN frontmatter round-trips with trailing newline from appendLine
- GIVEN valid markdown with frontmatter
  - WHEN split
    - [PASS] THEN frontmatter contains the YAML fields
    - [PASS] THEN markdownRaw contains the content after frontmatter
