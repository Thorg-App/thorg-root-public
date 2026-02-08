## React & Component Standards

### React 19 Hooks
- **`useEffectEvent`** (19.2): For stable callbacks in effects - avoids manual `useRef` + sync pattern
- **`use()`**: Read promises/context in render with Suspense - cleaner than useEffect for data
- **`useOptimistic`**: Show optimistic state during async operations - useful for sync layer

### State & Refs
- **Memoization**: Use `useMemo`/`useCallback` only with measurable performance benefit
- **Callback refs**: For stable callbacks in Milkdown listeners, use `useRef` + sync pattern (or `useEffectEvent`)
- **Flag refs**: Use `useRef` for synchronization flags (e.g., `isProgrammaticUpdate`)

### Milkdown Integration Patterns

**Editor lifecycle:**
```typescript
const [loading, getEditor] = useInstance();
useEffect(() => {
  if (loading) return;
  const editor = getEditor();
  // Safe to use editor here
}, [loading, getEditor]);
```

**Distinguishing user vs programmatic edits:**
```typescript
const isProgrammaticUpdate = useRef(false);
// In listener: if (isProgrammaticUpdate.current) return;
// Before replaceAll: isProgrammaticUpdate.current = true;
// After: queueMicrotask(() => { isProgrammaticUpdate.current = false; });
```

**Stable callback for listeners:**
```typescript
const callbackRef = useRef(onCallback);
useEffect(() => { callbackRef.current = onCallback; }, [onCallback]);
// In listener: callbackRef.current(data);
```
