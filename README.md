Mono-repo repository containing the source code of [thorg.app](https://thorg.app) ([Thorg on VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode))

Thorg is a VSCode plugin for knowledge management using hierarchical Markdown files with frontmatter metadata, called notes. Local-first and built for scale with a multithreaded Kotlin server handling core logic.

Source is available under Source Available license [Thorg Core License (ThorgCL-1.0)](./LICENSE.md) with specific protections for our commercial business. See [LICENSE_EXPLAINED.md](./LICENSE_EXPLAINED.md) for a plain language summary of the license.

### Where is the source in this repo?
- The VSCode extension layer is under [thorg-vscode](./source/app/thorg-vscode)
- The core logic is in kotlin under [kotlin-mp](./source/libraries/kotlin-mp)
