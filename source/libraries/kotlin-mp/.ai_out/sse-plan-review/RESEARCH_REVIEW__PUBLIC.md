# Research Review

## Overall Assessment

[x] APPROVE - Research is sound, proceed to next phase
[ ] NEEDS_REVISION - Critical issues identified
[ ] MAJOR_GAPS - Significant omissions require more research

---

## Strengths

1. **Validated critical technical decision**: Confirmed Kotlin Flow issues (#11138, #8768) are still open, making Reactor Flux the correct choice. This is the most important finding.

2. **Identified the real ambiguity**: The buffer vs best-effort tension (D2 vs Section 7.2/12) is a genuine clarification needed in the plan. Good catch.

3. **Right-sized analysis**: Research applied 80/20 principle - focused on decision-relevant questions, didn't over-engineer suggestions, and correctly marked implementation details as low priority.

---

## Critical Issues

None. The research is complete for its purpose.

---

## Suggestions

**[SUGGESTION]** Consolidate "Gaps" into priority tiers

- Issue: Gaps 2-4 are implementation details, not architectural concerns. Mixing them with Gap 1 (buffer strategy) slightly dilutes the focus.
- Impact: Minor - research already marks priorities correctly.
- Recommendation: Non-blocking. The current presentation is acceptable.

**[SUGGESTION]** Clarify that buffer and sink are complementary, not contradictory

- Issue: The tension identified is a presentation issue in the plan, not a technical conflict. `directBestEffort()` handles sink-to-subscriber delivery; the EventBuffer handles reconnection replay. They work together.
- Impact: Q1 may be interpreted as "choose one", when the answer is likely "both, for different purposes".
- Recommendation: Consider rewording Q1 to make clear the question is about **priority**, not **which approach**.

---

## Questions Feedback

### Q1: Last-Event-ID Replay Priority
**Assessment**: Well-formulated. This is the key question.

**Minor improvement**: Clarify that the buffer supplements directBestEffort (for replay), rather than replacing it. Current wording might suggest they're alternatives.

### Q2: Initial View Set
**Assessment**: Good practical question. Recommending starting with 1-2 views aligns with 80/20.

### Q3: Event ID Wire Format
**Assessment**: Valid question, though low impact. Recommendation (Option A - expose for localhost) is correct.

### Q4: Metrics Beyond Logging
**Assessment**: Good question. Recommendation (start with logging) is correct for initial implementation.

**Overall**: All 4 questions are necessary and well-formulated. No missing questions for this phase.

---

## Missing Perspectives

None significant. The research covered:
- Technical validation (Reactor Flux choice)
- Architecture validation (one endpoint per view)
- Alternative analysis (SSE vs WebSocket, sink strategies)
- Practical questions for human input

For a first-pass analysis of the plan, this is sufficient depth.

---

## Verdict

**APPROVE**

The research successfully:
1. Validated the plan's critical technical decisions with evidence
2. Identified the one genuine ambiguity (buffer strategy) that needs clarification
3. Formulated practical questions for human input
4. Avoided over-engineering - suggestions are appropriately scoped

Proceed to human review with the 4 questions. The plan is sound; only the buffer/best-effort clarification needs resolution before implementation.
