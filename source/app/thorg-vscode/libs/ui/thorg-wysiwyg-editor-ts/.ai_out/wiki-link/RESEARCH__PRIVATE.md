# Wiki Link Research - Private State

## Research Session: 2026-01-21

### Sources Consulted

1. Milkdown official docs (milkdown.dev)
   - Utils API
   - Example marker plugin
   - Example slash plugin
   - Plugin-slash API

2. ProseMirror autocomplete libraries
   - prosemirror-autocomplete (Curvenote)
   - prosemirror-suggest (Remirror)
   - prosemirror-suggestions (Quartzy)

3. Remark/micromark wiki-link plugins
   - @portaljs/remark-wiki-link
   - micromark-extension-wiki-link
   - remark-wiki-link-plus

4. Existing Milkdown plugins
   - zgrybus/milkdown-mentions-plugin
   - Milkdown Crepe block-edit feature

5. ProseMirror forums
   - Async NodeView rendering discussions
   - Placeholder patterns

### Key Findings Summary

- Milkdown v7 uses composable plugins ($remark, $node, $inputRule, $view)
- SlashProvider supports custom triggers including [[
- Existing remark plugins handle wiki-link parsing robustly
- Async data in NodeViews uses placeholder->fetch->update pattern
- Transclusion typically done as block-level atomic nodes

### Decisions Made in Research

1. Recommended full Milkdown plugin approach over adapting external libraries
2. Recommended SlashProvider over prosemirror-autocomplete
3. Recommended static transclusion over embedded editor (80/20)
4. Defined interface shape for async resolution

### Open Items for Implementation Phase

- [ ] Micromark vs pure remark evaluation for edge cases
- [ ] Exact autocomplete data source interface
- [ ] Transclusion update propagation strategy
- [ ] Circular transclusion handling depth

### Notes

- Project uses individual Milkdown packages, NOT @milkdown/kit
- Current ThorgMarkdownEditor already handles listener, replaceAll, getMarkdown
- Bracket escaping already customized in remarkStringifyOptionsCtx
- Need to ensure wiki-link serialization doesn't get escaped
