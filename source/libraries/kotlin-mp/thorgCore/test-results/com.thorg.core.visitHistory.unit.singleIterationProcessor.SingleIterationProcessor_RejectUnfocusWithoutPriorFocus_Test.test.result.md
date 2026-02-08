---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_RejectUnfocusWithoutPriorFocus_Test"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- Reject UNFOCUS when buffer is empty (no prior FOCUS)
  - GIVEN UNFOCUS arrives, then FOCUS arrives (valid sequence after rejection)
    - [PASS] SHOULD reject first UNFOCUS
    - [PASS] SHOULD write only the valid FOCUS+UNFOCUS pair (not the rejected UNFOCUS)
  - GIVEN UNFOCUS for same note as rejected UNFOCUS
    - [PASS] SHOULD only write the valid pair (rejected UNFOCUS should not affect later events)
  - GIVEN buffer with complete FOCUS+UNFOCUS pair that gets processed
    - [PASS] SHOULD NOT write the rejected UNFOCUS
    - [PASS] SHOULD reject new UNFOCUS when buffer is empty
    - [PASS] SHOULD write the pair and empty the buffer
  - GIVEN empty buffer
    - [PASS] SHOULD NOT write any pairs (UNFOCUS was rejected)
    - [PASS] SHOULD be empty initially
    - [PASS] SHOULD reject UNFOCUS and keep buffer empty
  - GIVEN multiple UNFOCUS events arrive when buffer is empty
    - [PASS] SHOULD NOT write any of the rejected UNFOCUS events
    - [PASS] SHOULD reject all UNFOCUS events and keep buffer empty
