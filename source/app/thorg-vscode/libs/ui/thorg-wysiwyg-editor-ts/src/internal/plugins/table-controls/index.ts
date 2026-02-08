/**
 * Table Controls Plugin for Milkdown.
 *
 * Provides hover-triggered visual controls for adding rows and columns to GFM tables.
 *
 * Features:
 * - Blue horizontal bar with "+" at bottom edge to add rows
 * - Blue vertical bar with "+" at right edge to add columns
 * - Controls appear when hovering within 20px of table edge
 * - Both controls visible at bottom-right corner
 *
 * Usage:
 *   import { tableControlsPlugin } from '../internal/plugins/table-controls';
 *   Editor.make()
 *     .use(gfm)  // Required - provides table commands
 *     .use(tableControlsPlugin)
 */

// Import CSS
import './tableControls.css';

// Export plugin
export { tableControlsPlugin, tableControlsPluginKey } from './tableControlsPlugin';

// Export hover zone detection for testing
export { detectHoverZone, EDGE_THRESHOLD, type HoverZone } from './hoverZoneDetection';
