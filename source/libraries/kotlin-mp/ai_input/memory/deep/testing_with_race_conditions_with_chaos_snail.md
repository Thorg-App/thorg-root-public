---
desc: "When there is a need to test race conditions use ChaosSnail to control order"
---

`ChaosSnail.kt` interface and its implementations including:
- BlockAllowsReReleaseSnail
- BlockOnCertainNoteIdsSnail

Allow us to set up blockers in key areas of code that we want to test against race conditions. Allowing us to have control of the code flow and make it easier to expose race conditions. 

Other more specific chaos snail implementation are allowed to be created and passed during testing.