## Core Principles

### DRY (Don't Repeat Yourself) - HIGH IMPORTANCE
- Avoid knowledge duplication by abstracting common logic into clearly named functions and classes
- Every piece of knowledge must have a **SINGLE** representation within the system
- Abstract common patterns rather than copying code

### Single Responsibility Principle (SRP) - HIGH IMPORTANCE
- **Classes/Components**: Should have ONE reason to change (one responsibility)
- **Functions/Hooks**: Should do ONE thing, and do it well
- Makes code easier to understand and maintain

### Be Explicit
- Obvious code is good code
- Clear naming over clever code
- Explicit is better than implicit
- Create descriptive types/interfaces instead of using generic ones

### KISS (Keep It Simple)
- Simple is GOOD, complex is BAD
- Does NOT mean HACKS - **NEVER HACK**
- Do NOT over-engineer
- Unused code is NOT good
- Scoped down and focused is good

### NO Unsupervised Hacks
- Hacks are BAD
- **IF** you ever find yourself doing something that feels hacky you are NOT allowed to do it without **Explicit Human Approval**

### Pareto's Principle (80/20 Rule)
- **80% of value comes from 20% of effort** - focus on the high-impact work first
- Identify the critical 20% of features/code that delivers 80% of user value
- Don't over-engineer edge cases that rarely occur
- Perfect is the enemy of good - ship the valuable core, iterate on the rest


## Code Organization Principles

### Keep Cognitive Load Down
- Critical priority: minimize cognitive load
- Extract/abstract OR inline/simplify as appropriate
- Decide case-by-case for maximum clarity
- Balance abstraction vs simplicity

### Composition Over Inheritance
- USE **COMPOSITION** over **INHERITANCE** everywhere (including test code)
- Avoid inheritance hierarchies

### Favor Immutability
- Use immutable data structures by default
- Pass values as parameters, return new values
- Prevents race conditions, ensures pure functions

### Resource Management
- Proper cleanup in `useEffect` hooks
- No memory leaks from subscriptions or event listeners
- Clean up editor instances when components unmount

### Library Usage
- Use established libraries over custom implementations
- For editor functionality, prefer Milkdown/ProseMirror plugins over custom solutions
- In test code, be liberal with library usage for utilities and mocking

### Security Guidelines
- **Never roll your own security implementations**: Use battle-tested libraries
- **Sanitize inputs**: Always validate and sanitize user inputs
- **No sensitive data in logs**: Be mindful of what gets logged

### Clean Changes: Avoid @Deprecated
Refactor directly rather than marking code as `@Deprecated`. When deprecation is unavoidable, execute it as a multi-step process for safety, committing as you go.