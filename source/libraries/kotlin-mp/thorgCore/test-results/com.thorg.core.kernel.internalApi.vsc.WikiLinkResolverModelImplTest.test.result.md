---
spec: "com.thorg.core.kernel.internalApi.vsc.WikiLinkResolverModelImplTest"
status: PASSED
total: 20
passed: 20
failed: 0
skipped: 0
---

- getMetadataForWikiLink
  - GIVEN a single note matching the target name
    - WHEN getMetadataForWikiLink is called
      - [PASS] THEN id matches the note id
      - [PASS] THEN path matches the note full file path
      - [PASS] THEN returns a single-element list
      - [PASS] THEN title matches the note title
      - [PASS] THEN vaultName matches the note vault name
  - GIVEN multiple notes across vaults matching the target name
    - WHEN getMetadataForWikiLink is called
      - [PASS] THEN first entry has vault-a
      - [PASS] THEN returns one entry per matching note
      - [PASS] THEN second entry has vault-b
  - GIVEN multiple notes match AND selectedNoteId is provided
    - WHEN getMetadataForWikiLink is called with selectedNoteId matching noteB
      - [PASS] THEN returns only the note matching that ID
      - [PASS] THEN the returned note has the matching vault
  - GIVEN no notes match the target name
    - WHEN getMetadataForWikiLink is called
      - [PASS] THEN returns an empty list
  - GIVEN selectedNoteId is provided but no note has that ID
    - WHEN getMetadataForWikiLink is called with non-matching selectedNoteId
      - [PASS] THEN returns an empty list
  - GIVEN target name has mixed case
    - WHEN getMetadataForWikiLink is called with MiXeD CaSe
      - [PASS] THEN lookup uses lowercase (finds the note)
- getTransclusionContent
  - GIVEN a note matching the target
    - WHEN getTransclusionContent is called
      - [PASS] THEN id matches the note id
      - [PASS] THEN path matches the note full file path
      - [PASS] THEN returns a single-element list
      - [PASS] THEN returns rawMarkdownWithoutFrontmatter from markdownContentRaw
      - [PASS] THEN title matches the note title
      - [PASS] THEN vaultName matches the note vault name
  - GIVEN a stub note with empty markdown content
    - WHEN getTransclusionContent is called
      - [PASS] THEN returns entry with empty rawMarkdownWithoutFrontmatter
