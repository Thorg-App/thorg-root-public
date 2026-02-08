/**
 * Development entry point for thorg-react-flow.
 *
 * This file is used for local development with `npm run dev`.
 * POC and demo components will be rendered here in Phase 4.
 */
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'

// eslint-disable-next-line react-refresh/only-export-components
function App() {
  return (
    <div>
      <h1>thorg-react-flow</h1>
      <p>Development environment - POC components will be added in Phase 4</p>
    </div>
  )
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
