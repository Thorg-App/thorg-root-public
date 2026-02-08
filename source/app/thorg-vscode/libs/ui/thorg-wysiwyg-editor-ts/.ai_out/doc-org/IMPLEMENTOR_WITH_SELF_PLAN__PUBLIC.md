# IMPLEMENTOR Public Output - doc-org (React Component Standards Review)

## Completed: Review and Update React Component Standards

### What was done

1. **Reviewed current `2_react_component_standards.md`** - Found it contained generic React advice that was either duplicated in `1_core_principles.md` or too basic for LLM context.

2. **Researched React 19 best practices** - Verified current patterns via web search:
   - React 19 includes `use()`, `useOptimistic`, `useActionState`
   - React 19.2 added `useEffectEvent` - directly relevant to this codebase's manual stable callback pattern

3. **Analyzed actual project components** to identify project-specific patterns:
   - `ThorgMarkdownEditor.tsx` uses `useRef` + `useEffect` for stable callbacks (the pattern `useEffectEvent` replaces)
   - Uses `isProgrammaticUpdate` ref pattern for distinguishing user vs programmatic edits
   - Uses `queueMicrotask` for timing flag resets

4. **Updated the documentation** to:
   - Remove generic advice already in `1_core_principles.md` (SRP, composition, etc.)
   - Add React 19 specific hooks relevant to this project
   - Add Milkdown integration patterns extracted from actual codebase

### Files modified

- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/ai_input/memory/auto_load/2_react_component_standards.md` - Rewritten with project-specific content
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts/CLAUDE.md` - Regenerated to include updated React standards

### Key Changes in `2_react_component_standards.md`

**Before (18 lines):** Generic React advice
- "Functional components only"
- "Single responsibility"
- "Props interface"
- "Composition over inheritance" (duplicate of 1_core_principles.md)
- Basic state management advice

**After (39 lines):** Project-specific patterns
- React 19 hooks: `useEffectEvent`, `use()`, `useOptimistic`
- State & refs patterns for Milkdown integration
- Code snippets for:
  - Editor lifecycle with `useInstance`
  - Distinguishing user vs programmatic edits
  - Stable callback pattern for listeners

### Notes

- The `useEffectEvent` hook (React 19.2) directly addresses the stable callback pattern currently implemented manually in `ThorgMarkdownEditor.tsx`. Future refactoring could simplify that code.
- Removed generic advice that was already covered in other docs or is universally known.
- Added actual code patterns from the project for immediate practical reference.

### Sources Consulted

- [React v19 Official Blog](https://react.dev/blog/2024/12/05/react-19)
- [React 19.2 Release](https://react.dev/blog/2025/10/01/react-19-2)
- [useEffectEvent Documentation](https://react.dev/reference/react/useEffectEvent)
- [React 19 Best Practices](https://dev.to/jay_sarvaiya_reactjs/react-19-best-practices-write-clean-modern-and-efficient-react-code-1beb)
