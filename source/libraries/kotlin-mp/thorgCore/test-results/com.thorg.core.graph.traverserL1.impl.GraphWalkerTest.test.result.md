---
spec: "com.thorg.core.graph.traverserL1.impl.GraphWalkerTest"
status: PASSED
total: 31
passed: 31
failed: 0
skipped: 0
---

- VisitationTracker behavior through GraphWalker
  - GIVEN empty tracker
    - [PASS] WHEN getPreviousMaxJourneyDepth THEN returns null
  - GIVEN tracker recording higher depth after lower depth
    - [PASS] THEN updates to the higher depth
  - GIVEN tracker recording lower depth after higher depth
    - [PASS] THEN keeps the higher depth
  - GIVEN tracker with recorded visit
    - [PASS] WHEN getPreviousMaxJourneyDepth THEN returns the recorded depth
- createForOrigin
  - [PASS] GIVEN origin walker THEN currentNoteId matches originNoteId
  - [PASS] GIVEN origin walker THEN journey has no steps
  - [PASS] GIVEN origin walker THEN originNoteId is set
  - [PASS] GIVEN origin walker THEN remainingDepthForExploration is MAX_VALUE
- hasDepthBudgetFor
  - [PASS] GIVEN budget with embed depth 0 WHEN hasDepthBudgetFor EMBED THEN returns false
  - [PASS] GIVEN budget with embed depth > 0 WHEN hasDepthBudgetFor EMBED THEN returns true
  - [PASS] GIVEN budget with namedWikiLink depth 0 WHEN hasDepthBudgetFor NAMED_WIKI_LINK THEN returns false
  - [PASS] GIVEN budget with namedWikiLink depth > 0 WHEN hasDepthBudgetFor NAMED_WIKI_LINK THEN returns true
- isAllowedToExplore
  - GIVEN walker at origin itself
    - [PASS] WHEN isAllowedToExplore THEN returns true because it is the starting origin
  - GIVEN walker hitting another origin node
    - [PASS] WHEN isAllowedToExplore with other origin in list THEN returns false
  - GIVEN walker with depth 0
    - [PASS] WHEN isAllowedToExplore THEN returns false
  - GIVEN walker with equal depth as previous visit
    - [PASS] WHEN isAllowedToExplore with equal depth previously recorded THEN returns false
  - GIVEN walker with higher depth than previous visit
    - [PASS] WHEN isAllowedToExplore with lower depth previously recorded THEN returns true
  - GIVEN walker with lower depth than previous visit
    - [PASS] WHEN isAllowedToExplore with higher depth previously recorded THEN returns false
- walkTowards
  - AND inspecting the journey step
    - [PASS] THEN step has correct fromNoteId
    - [PASS] THEN step has correct linkType
    - [PASS] THEN step has correct toNoteId
  - [PASS] GIVEN walker at origin WHEN walkTowards THEN depth is decremented for link type
  - [PASS] GIVEN walker at origin WHEN walkTowards THEN journey has exactly one step
  - [PASS] GIVEN walker at origin WHEN walkTowards THEN remainingDepthForExploration reflects new depth
  - [PASS] GIVEN walker at origin WHEN walkTowards target THEN new walker has correct currentNoteId
  - [PASS] GIVEN walker at origin WHEN walkTowards target THEN originNoteId is preserved
- walkTowards - accumulates journey steps
  - AND inspecting the first step
    - [PASS] THEN fromNoteId is the origin
    - [PASS] THEN toNoteId is the first target
  - AND inspecting the second step
    - [PASS] THEN fromNoteId is the first target
    - [PASS] THEN toNoteId is the second target
  - [PASS] GIVEN two walkTowards calls THEN journey has two steps
