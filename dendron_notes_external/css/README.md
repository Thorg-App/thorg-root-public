# SASS CSS Project

This project converts a traditional CSS file to use modern SASS features including:
- Variables for consistent values
- Mixins for reusable style patterns
- Nesting for better organization
- Inheritance with @extend
- Partials for modular organization
- Modern module system with @use

## Setup

1. Install dependencies:
```
npm install
```

2. Compile SASS to CSS:
```
npm run sass
```

3. Watch for changes and automatically compile:
```
npm run sass:watch
```

4. Build for production (compressed CSS):
```
npm run build
```

## Structure

- `custom.scss` - Main SASS file that imports partials
- `_variables.scss` - All variable definitions
- `_mixins.scss` - Reusable mixins
- `custom.css` - Compiled CSS file (generated from SASS)

## SASS Features Used

- **Variables**: All common values like colors, margins, padding, etc. are defined as variables in `_variables.scss`
- **Mixins**: Common patterns like bordered elements are defined as reusable mixins in `_mixins.scss`
- **Nesting**: Selectors are nested for better readability (e.g., details & details[open])
- **Inheritance**: Using @extend to share styles between similar elements
- **Placeholder Selectors**: Using %placeholders for shared styles without generating additional CSS
- **Partials**: Breaking code into modular files prefixed with underscore
- **Modern Module System**: Using the new `@use` rule instead of the deprecated `@import`
  - Namespace support with `@use 'file' as namespace`
  - Proper encapsulation of variables and mixins

## Adding New Styles

1. If you're adding new variables, add them to `_variables.scss`
2. If you're creating reusable patterns, add them to `_mixins.scss`
3. For new component styles, consider creating additional partials (e.g., `_buttons.scss`)
4. Import any new partials in `custom.scss` using `@use 'partial-name' as namespace`

## Accessing Variables and Mixins

With the modern module system, you access variables and mixins through their namespace:

```scss
// In a file that uses variables:
@use 'variables' as v;

.my-element {
  color: v.$my-color-variable;
}

// In a file that uses mixins:
@use 'mixins' as m;

.my-element {
  @include m.my-mixin();
}
``` 