---
desc: "Same Big-O, simpler wins—don't trade robustness for constant factors."
---

## Prefer Robustness Over Micro-Optimizations

When implementing algorithms, favor straightforward, robust approaches over clever optimizations
that sacrifice code clarity or correctness guarantees—especially when both approaches share the
same Big-O complexity.

**Guideline**: If a simpler approach (e.g., building a hash map, using standard library collections)
achieves the same asymptotic performance as a "clever" approach that relies on implicit invariants
(e.g., index alignment, ordering assumptions), choose the simpler one.

**When optimization is acceptable**:
- Profiling shows this is an actual bottleneck
- The optimization is well-documented with its assumptions
- There are tests that verify the invariants being relied upon

**Red flags**:
- Code comments explaining why indexes "line up"
- Relying on iteration order matching between unrelated data structures
- Skipping intermediate data structures to save constant factors