### Styling Technology & Organization:
* **What CSS styling approach should be used?**
    *   **[CSS modules](https://github.com/css-modules)**
* **How should the CSS/styles for the new components be organized within the `thorg-presentation` directory?**
    *   **Colocate CSS Module files with their respective components.** For example:
        *   `thorg-presentation/src/components/SearchView/ThorgSearchView.tsx`
        *   `thorg-presentation/src/components/SearchView/ThorgSearchView.module.css`
        *   `thorg-presentation/src/components/SearchView/MatchRow/MatchRow.tsx`
        *   `thorg-presentation/src/components/SearchView/MatchRow/MatchRow.module.css`
    *   Create a `styling` or `theme` sub-directory for global theme definitions and types:
        *   `thorg-presentation/src/styling/theme.types.ts`
        *   `thorg-presentation/src/styling/defaultThemes.ts`
        *   `thorg-presentation/src/styling/global.css` (if any truly global, non-component-specific base styles are needed, though try to minimize this).

### Reference note: 
- [CSS Modules](thorg://notes/3m6mlhjlrty7pptw6iny4gt)
