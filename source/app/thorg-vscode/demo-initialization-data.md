# Webview Initialization Data Demo

This document demonstrates how the webview initialization data system works.

## Implementation Summary

### 1. **Shared Types** (`thorg-vscode-shared-ts/src/initialization/`)
- `WebviewInitializationData` - Base interface with timestamp and version
- `ThorgTabInitializationData` - Tab-specific data (noteId, workspace)
- `ThorgPanelInitializationData` - Panel-specific data (panelConfig)
- `WebviewInitializationDataExtractor` - Webview-side utility for safe data extraction
  - `extract()` - Returns result object with success/error information
  - `extractOrThrow()` - Throws error on failure for explicit error handling
  - `extractWithFallback()` - Returns fallback value on failure
  - `hasInitializationData()` - Checks if data is available

### 2. **Extension Side** (`src/vscode/webview/`)
- **WebviewUtils**: Enhanced `getHtmlForWebview()` with optional `initializationData` parameter
- **ThorgTabView**: Provides tab-specific initialization data (workspace, noteId placeholder)
- **ThorgPanelView**: Provides panel-specific initialization data (theme config)

### 3. **Webview Side** (`webview/thorg/context/`)
- **FocusNoteContext**: Extracts initialization data on mount and provides it via React Context

## How It Works

### Extension → Webview Data Flow

1. **Data Creation**: Extension creates initialization data using `createInitializationData()`
2. **HTML Embedding**: Data is embedded as JSON in `<script type="application/json" id="thorg-init-data">`
3. **Webview Extraction**: React app extracts data using `WebviewInitializationDataExtractor.extract()`
4. **Context Provision**: Data is made available through React Context

### Example HTML Output

```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <!-- CSP headers, styles, etc. -->
</head>
<body>
  <div id="root"></div>
  <script type="application/json" id="thorg-init-data">
    {
      "timestamp": 1732000000000,
      "version": "1.0.0",
      "noteId": null,
      "workspace": "my-workspace"
    }
  </script>
  <script nonce="..." src="thorg-bundle.js"></script>
</body>
</html>
```

### Example Usage in React

```tsx
import { useFocusNote } from './context/FocusNoteContext';
import { WebviewInitializationDataExtractor, ThorgTabInitializationData } from 'thorg-vscode-shared-ts';

// Option 1: Use React Context (handles errors gracefully)
function MyComponent() {
  const { initializationData } = useFocusNote();
  
  if (initializationData) {
    console.log('Workspace:', initializationData.workspace);
    console.log('Timestamp:', initializationData.timestamp);
  }
  
  return <div>Component content</div>;
}

// Option 2: Extract data directly with explicit error handling
function ComponentRequiringInitData() {
  try {
    const initData = WebviewInitializationDataExtractor.extractOrThrow<ThorgTabInitializationData>();
    return <div>Workspace: {initData.workspace}</div>;
  } catch (error) {
    return <div>Error: Initialization data required but not available</div>;
  }
}

// Option 3: Extract data with fallback
function ComponentWithFallback() {
  const fallbackData: ThorgTabInitializationData = {
    timestamp: Date.now(),
    version: '1.0.0',
    noteId: null,
    workspace: 'unknown'
  };
  
  const initData = WebviewInitializationDataExtractor.extractWithFallback(fallbackData);
  return <div>Workspace: {initData.workspace}</div>;
}
```

## Extensibility

To add new initialization data types:

1. **Define interface** in `thorg-vscode-shared-ts/src/initialization/types.ts`
2. **Update union type** `AnyWebviewInitializationData`
3. **Create data** in webview classes using `createInitializationData()`
4. **Extract data** in webview using `WebviewInitializationDataExtractor`

## Security

- JSON data is properly escaped to prevent XSS attacks
- Data is embedded in a `<script type="application/json">` element (not executable)
- CSP headers protect against script injection

## Benefits

- ✅ **No timing issues** - Data available immediately when webview loads
- ✅ **Type safe** - Full TypeScript support across extension and webview
- ✅ **Extensible** - Easy to add new data types in the future
- ✅ **Secure** - Proper JSON escaping and CSP protection
- ✅ **Backward compatible** - Webviews work without initialization data
- ✅ **Performance** - No additional network requests or messaging overhead