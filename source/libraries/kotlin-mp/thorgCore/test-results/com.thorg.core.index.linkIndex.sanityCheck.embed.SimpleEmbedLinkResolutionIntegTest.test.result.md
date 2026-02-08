---
spec: "com.thorg.core.index.linkIndex.sanityCheck.embed.SimpleEmbedLinkResolutionIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- SimpleEmbedLinkResolutionIntegTest: Unresolved embed link `![[target]]` becoming resolved
  - [PASS] Origin note should initially have one unresolved embed link
  - [PASS] UnresolvedLinksIndex should contain the unresolved embed link from origin
  - WHEN the target note for the embed link ('TargetEmbedNote.md') is created
    - [PASS] THEN the UnresolvedLinksIndex should be empty (or the specific entry removed)
    - [PASS] THEN the embed link in the origin note should become resolved
    - [PASS] THEN the target note ('TargetEmbedNote') should have an incoming embed backlink from the origin note
