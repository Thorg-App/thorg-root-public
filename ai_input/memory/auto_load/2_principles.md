## Common Principles
### DRY (Don't Repeat Yourself) - HIGH IMPORTANCE
- Avoid knowledge duplication by abstracting common logic into clearly named functions and classes
- Every piece of knowledge must have a **SINGLE** representation within a system
- Abstract common patterns rather than copying code

### Follow SOLID Principles
- Follow all SOLID principles in design decisions
- Emphasize composition and clear interfaces

#### Especially: Single Responsibility Principle (SRP) - HIGH IMPORTANCE
- **Classes**: Should have ONE reason to change (one responsibility)
- **Functions/Methods**: Should do ONE thing, and do it well
- Makes code easier to understand and maintain

### Be Explicit
- Obvious code is good code
- Don't use `Pair`, `Triple` - create descriptive `data class` instead
- Clear naming over clever code
- Explicit is better than implicit

### KISS (Keep It Simple)
- Simple is GOOD, complex is BAD
    - Simple means straightforward.
    - Does NOT mean HACKS, **NEVER HACK**.
- Do NOT over-engineer
- Unused code is NOT good
- Apply **Pareto's Principle** (80/20)
- Scoped down and focused is good

### NO-Unsupervised Hacks
- Hacks are BAD
- **IF** you ever find yourself doing something that feels hacky you are NOT allowed to do it without **Explicit Human Approval**

## Code Organization
### Keep Cognitive Load Down
- Critical priority: minimize cognitive load
- Extract/abstract OR inline/simplify as appropriate
- Decide case-by-case for maximum clarity
- Balance abstraction vs simplicity

### Composition Over Inheritance
- USE **COMPOSITION** over **INHERITANCE** everywhere (including test code)
- Avoid inheritance hierarchies

### Anchor Points
- Use `@AnchorPoint("anchor_point.ID")` to mark important code locations
- **Keep exact same ID** when moving/modifying code
- Only delete when code is fully removed

### Manual Dependency Injection
- Constructor injection only.
- No singleton pattern.
- Instead of Singletons: Single instances via top-level wire-up.

### Favor Immutability
- Use immutable data structures by default
- Pass values as parameters, return new values
- Prevents race conditions, ensures pure functions

### Resource Management
- Proper resource disposal (files, sockets, connections, etc..).
- No resource leaks.
- No memory leaks.

## Tests and User Behavior are King
- As part of testing write tests to capture User Behavior (not just mock unit tests)
- Do not remove pre-existing or adjust user behavior tests WITHOUT explicit approval from a human.

## Documentation and Comments
- Code explains **WHAT** & **HOW**; comments explain **WHY**.
  - **Exception**: WHAT comments are expected for cryptic/non-intuitive APIs.
```bash
    # [git add --intent-to-add]: records untracked files in the index with empty content,
    # making them visible to `git diff` without staging their contents.
    git add --intent-to-add .
```
- **KDoc/TSDoc**: succinct and clear, not verbose.
- Keep related docs up-to-date: `CLAUDE.md`, deep memories, `thorg://notes/XXX`.
  - Make sure you follow the pattern of proper CLAUDE.md (generated from auto_load, or written directly).
- Preserve `anchor_points.XXX` identifiers as you modify code.