// [Prettier](thorg://notes/fd70mnuw0ad4a5qvjwe1bm7)
//
// .prettierrc.js
// @AnchorPoint("anchor_point.umuSZjFU6rZX9yMz6hUXgRvi")
module.exports = {
  // Always use semicolons - prevents ASI bugs and matches our ESLint config
  semi: true,

  // Single quotes are cleaner and easier to type (no Shift key needed)
  //
  // Note: JSX attributes will still use double quotes
  singleQuote: true,

  // 2 spaces for indentation - JS/TS standard, prevents deep nesting in React
  tabWidth: 2,

  // Trailing commas in objects/arrays only (ES5 compatible)
  // Makes cleaner git diffs when adding new items
  trailingComma: 'es5',

  // 115 chars should still work reasonably well on laptop screens, if it doesn't let's adjust.
  printWidth: 115,

  // Spaces inside object brackets: { foo: bar } not {foo: bar}
  bracketSpacing: true,

  // Always use parens for arrow functions: (x) => x, not x => x
  // More consistent and easier to add parameters later
  arrowParens: 'always',

  // Use Linux/Mac line endings for cross-platform consistency
  endOfLine: 'lf',
};
