---
spec: "com.thorg.core.index.linkIndex.deletion.DeletionOneToManyTyozkaCaseIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- We start out with origin note pointing to 500
  - First let's just sanity check that we have setup test case to point to all expected notes
    - [PASS] Verify incoming links are as expected
    - [PASS] Verify outgoing links are as expected
  - NOW when we delete [498] out of [500] targets from the same link.
    - [PASS] Sanity check that the deletion happened
    - [PASS] We should have [2] targets outgoing from origin link
  - [PASS] Sanity check link indexes are empty at the start
