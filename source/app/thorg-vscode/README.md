# Thorg (Thought Organizer)

A VSCode extension for **Personal Knowledge Management** using hierarchical Markdown notes. Local-first and built for **scale** with a multi-threaded Kotlin server handling core logic.

## Key Features

### Powerful Search with Temporal Filtering
Search across all your notes, including content, titles, and metadata. Filter results by:
- **Visit History** - Find notes you've recently visited (1 hour, today, this week, etc.)
- **Update Time** - Find notes updated within a time range
- **Hierarchy** - Search within a subtree of your current note

### Hierarchical Organization
Organize notes using dot-delimited hierarchies that create logical parent-child relationships:

```
projects.web-app.frontend.components
projects.web-app.backend.api
documentation.api.endpoints.users
```

### Your Data, Your Control
- **Local-first**: All note data is stored locally. We do not have access to your notes.
- **Transparent Data Model**: Full access to 100% of raw data in open, human-readable formats.
- **No Vendor Lock-in**: Standard markdown files with YAML frontmatter.

### Dendron Compatible
Works with existing [Dendron](https://www.dendron.so/) notes and workspaces.

### Requirements
- A few hundred megabytes of RAM for the Thorg Server (JVM-based, default 1GB max heap, can be lowered)
- Successfully tested with 10,000 note workspace on 512MB heap

## Highlighted Commands

| Command                                         | Description                                                                                                                  |
|-------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------|
| `thorg.search.quick.all`                        | [Quick Search across all notes including their content](https://notes.thorg.app/notes/kotw7xkxu8lvessrz35p1pk)               |
| `thorg.search.quick.visited-since.*`            | **[Quick Search, filtered to notes that have been recently visited](https://notes.thorg.app/notes/bgw0e6g9z3v6nwqh1cikzhe)** |
| `thorg.search.quick.updated-since.*`            | [Quick Search, filtered to notes that have been recently updated](https://notes.thorg.app/notes/k2uxn31cnqkwf0jhfwydcyy)     |
| `thorg.search.quick.in-subtree.*`               | [Quick Search In Subtree of current note](https://notes.thorg.app/notes/204kbxavabzre3vkydtnapi)                             |
| `thorg.search.quick.in-subtree.visited-since.*` | [Quick Search, In Subtree, Visited Since](https://notes.thorg.app/notes/933leay521j520e24wvpxjd)                             |
| `thorg.search.quick.in-subtree.updated-since.*` | [Quick Search, In Subtree, Updated Since](https://notes.thorg.app/notes/bovvij01mya4nxbu3bmf5cl)                             |

## Documentation

Refer to [Thorg Documentation](https://notes.thorg.app) for complete documentation.

## Source Available
- [thorg-root (monorepo)](https://github.com/Thorg-App/thorg-root-public)

## Community & Support

- **Discord**: [Join the Thorg community](https://discord.gg/qHv4MsB6wg)
- **Issues**: [Report bugs or request features](https://github.com/Thorg-App/thorg-root-public/issues/new/choose)

## Pricing

All current functionality is **free**.
