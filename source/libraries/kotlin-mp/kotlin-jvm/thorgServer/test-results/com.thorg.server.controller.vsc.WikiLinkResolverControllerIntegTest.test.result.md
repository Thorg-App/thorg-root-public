---
spec: "com.thorg.server.controller.vsc.WikiLinkResolverControllerIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- WikiLinkResolverController
  - GIVEN URL constants are defined
    - [PASS] THEN METADATA suffix is /metadata
    - [PASS] THEN TRANSCLUSION_CONTENT suffix is /transclusion-content
    - [PASS] THEN full metadata endpoint path is correct
    - [PASS] THEN full transclusion endpoint path is correct
  - GIVEN controller is registered in Micronaut context
    - [PASS] THEN WikiLinkResolverController bean is present
  - GIVEN notes exist in test workspace
    - WHEN POST to metadata endpoint with matching target
      - [PASS] THEN returns successful response with items
    - WHEN POST to transclusion-content endpoint with matching target
      - [PASS] THEN returns successful response with items
  - GIVEN test notes in workspace have expected fields
    - [PASS] THEN metadata response contains expected fields when querying by test note name
