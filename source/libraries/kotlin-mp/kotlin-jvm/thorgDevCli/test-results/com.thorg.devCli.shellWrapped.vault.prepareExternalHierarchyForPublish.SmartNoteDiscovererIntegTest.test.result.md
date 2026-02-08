---
spec: "com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.SmartNoteDiscovererIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- SmartNoteDiscoverer
  - discoverNotesToCopy
    - [PASS] SHOULD NOT discover arbitrary linked notes (only rel and tag notes)
    - [PASS] SHOULD NOT transitively discover rel notes linked from other rel notes
    - [PASS] SHOULD deduplicate notes appearing in both initial and discovered sets
    - [PASS] SHOULD deduplicate when multiple initial notes link to same rel note
    - [PASS] SHOULD discover linked relationship notes from externalized notes
    - [PASS] SHOULD discover linked tag notes from externalized notes
    - [PASS] SHOULD handle note with no outgoing links
    - [PASS] SHOULD ignore unresolved links (broken links)
