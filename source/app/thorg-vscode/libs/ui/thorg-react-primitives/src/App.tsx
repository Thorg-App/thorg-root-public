import './App.css'
import { Button } from './components/Button'
import { PapersOverlaidOnEachOtherHasNumber } from './internal/icon'
import { WikiLinkHasMultipleTargetNotesIcon } from './external/icon'

/**
 * Development app for showcasing and testing React primitives.
 *
 * This app displays all available primitives with different variants
 * and states for visual testing and development.
 */
function App() {
  return (
    <div className="app-container">
      <header className="app-header">
        <h1>thorg-react-primitives</h1>
        <p>Component library for Thorg UI primitives</p>
      </header>

      <main className="components-showcase">
        <section className="component-section">
          <h2>Button</h2>
          <p className="component-description">
            A versatile button component with multiple variants.
          </p>

          <div className="variant-group">
            <h3>Variants</h3>
            <div className="button-row">
              <Button variant="primary">Primary</Button>
              <Button variant="secondary">Secondary</Button>
              <Button variant="ghost">Ghost</Button>
            </div>
          </div>

          <div className="variant-group">
            <h3>Disabled State</h3>
            <div className="button-row">
              <Button variant="primary" disabled>Primary Disabled</Button>
              <Button variant="secondary" disabled>Secondary Disabled</Button>
              <Button variant="ghost" disabled>Ghost Disabled</Button>
            </div>
          </div>

          <div className="variant-group">
            <h3>With Click Handler</h3>
            <div className="button-row">
              <Button
                variant="primary"
                onClick={() => alert('Button clicked!')}
              >
                Click Me
              </Button>
            </div>
          </div>
        </section>

        <section className="component-section">
          <h2>Icons</h2>
          <p className="component-description">
            Icon components with dynamic count badges. Internal icons are named by visual appearance;
            external icons are named by semantic meaning.
          </p>

          <div className="variant-group">
            <h3>Internal: PapersOverlaidOnEachOtherHasNumber</h3>
            <p className="icon-description">
              Visual icon showing overlapping papers with a count badge. Accepts any count;
              displays "0" for &lt;=0, "9+" for &gt;9.
            </p>
            <div className="icon-row">
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={0} />
                <span className="icon-label">count=0</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={1} />
                <span className="icon-label">count=1</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={2} />
                <span className="icon-label">count=2</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={5} />
                <span className="icon-label">count=5</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={9} />
                <span className="icon-label">count=9</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={10} />
                <span className="icon-label">count=10</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={99} />
                <span className="icon-label">count=99</span>
              </div>
            </div>
          </div>

          <div className="variant-group">
            <h3>External: WikiLinkHasMultipleTargetNotesIcon</h3>
            <p className="icon-description">
              Semantic icon for wiki links with multiple target notes. Requires targetCount &gt;=2;
              logs warning for invalid values.
            </p>
            <div className="icon-row">
              <div className="icon-item icon-item--warning">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={0} />
                <span className="icon-label">targetCount=0 (invalid)</span>
              </div>
              <div className="icon-item icon-item--warning">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={1} />
                <span className="icon-label">targetCount=1 (invalid)</span>
              </div>
              <div className="icon-item">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={2} />
                <span className="icon-label">targetCount=2</span>
              </div>
              <div className="icon-item">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={5} />
                <span className="icon-label">targetCount=5</span>
              </div>
              <div className="icon-item">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={9} />
                <span className="icon-label">targetCount=9</span>
              </div>
              <div className="icon-item">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={10} />
                <span className="icon-label">targetCount=10</span>
              </div>
              <div className="icon-item">
                <WikiLinkHasMultipleTargetNotesIcon targetCount={99} />
                <span className="icon-label">targetCount=99</span>
              </div>
            </div>
          </div>

          <div className="variant-group">
            <h3>Size Variants</h3>
            <p className="icon-description">
              Icons can be sized using the size prop (default: 24px).
            </p>
            <div className="icon-row icon-row--align-bottom">
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={5} size={16} />
                <span className="icon-label">16px</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={5} size={24} />
                <span className="icon-label">24px (default)</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={5} size={32} />
                <span className="icon-label">32px</span>
              </div>
              <div className="icon-item">
                <PapersOverlaidOnEachOtherHasNumber count={5} size={48} />
                <span className="icon-label">48px</span>
              </div>
            </div>
          </div>
        </section>
      </main>
    </div>
  )
}

export default App
