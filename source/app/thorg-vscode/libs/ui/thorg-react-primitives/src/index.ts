/**
 * Top-level barrel for thorg-react-primitives.
 *
 * Re-exports the public API (components, types).
 * This is the entry point referenced by package.json exports.
 */

// Components
export { Button } from './components/Button';
export type { ButtonProps, ButtonVariant } from './components/Button';
export { StatusPanel } from './components/StatusPanel';
export type { StatusPanelProps, StatusPanelVariant } from './components/StatusPanel';

// Icons (external/semantic)
export { WikiLinkHasMultipleTargetNotesIcon } from './external/icon';
export type { WikiLinkHasMultipleTargetNotesIconProps } from './external/icon';

// Theme system
export { useApplyThemeVariables, PreSetThemes } from './theme';
