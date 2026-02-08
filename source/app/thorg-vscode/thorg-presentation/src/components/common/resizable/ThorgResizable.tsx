import React from 'react';
import { PanelGroup, Panel, PanelResizeHandle } from 'react-resizable-panels';
import {
  ThorgResizableGroupProps,
  ThorgResizablePanelProps,
  ThorgResizableHandleProps,
  ThorgResizableComponents,
} from './ThorgResizable.types';
import styles from './ThorgResizable.module.css';

/**
 * Container component for resizable panel layouts.
 * Wraps react-resizable-panels PanelGroup with Thorg theming and persistence.
 *
 * Theme colors are provided by centralized CSS variables (--thorg-*) set by useApplyThemeVariables.
 *
 * @example
 * ```tsx
 * <ThorgResizable.Group direction="horizontal" autoSaveId="my-layout">
 *   <ThorgResizable.Panel initialSizePercent={60}>
 *     <ContentA />
 *   </ThorgResizable.Panel>
 *   <ThorgResizable.Handle />
 *   <ThorgResizable.Panel initialSizePercent={40}>
 *     <ContentB />
 *   </ThorgResizable.Panel>
 * </ThorgResizable.Group>
 * ```
 */
const ThorgResizableGroup: React.FC<ThorgResizableGroupProps> = ({
  children,
  direction,
  autoSaveId,
  className,
  style,
}) => {
  return (
    <PanelGroup
      direction={direction}
      className={`${styles.thorgResizableGroup} ${className || ''}`}
      autoSaveId={autoSaveId}
      style={style}
    >
      {children}
    </PanelGroup>
  );
};

/**
 * Individual resizable panel within a ThorgResizableGroup.
 * Wraps react-resizable-panels Panel with Thorg styling.
 *
 * @param initialSizePercent - Initial size as percentage (0-100)
 * @param minSizePercent - Minimum size as percentage (0-100)
 * @param maxSizePercent - Maximum size as percentage (0-100)
 * @param collapsible - Whether panel can be collapsed
 *
 * @example
 * ```tsx
 * <ThorgResizable.Panel
 *   initialSizePercent={60}
 *   minSizePercent={10}
 *   collapsible
 * >
 *   <MyContent />
 * </ThorgResizable.Panel>
 * ```
 */
const ThorgResizablePanel: React.FC<ThorgResizablePanelProps> = ({
  children,
  initialSizePercent,
  minSizePercent,
  maxSizePercent,
  collapsible,
  className,
}) => {
  return (
    <Panel
      defaultSize={initialSizePercent}
      minSize={minSizePercent}
      maxSize={maxSizePercent}
      collapsible={collapsible}
      className={`${styles.thorgResizablePanel} ${className || ''}`}
    >
      {children}
    </Panel>
  );
};

/**
 * Resize handle between panels for dragging to resize.
 * Wraps react-resizable-panels PanelResizeHandle with Thorg theming.
 *
 * Features:
 * - Visual feedback on hover and drag states
 * - Keyboard support for accessibility
 * - Themed via centralized CSS variables (--thorg-*)
 *
 * @example
 * ```tsx
 * <ThorgResizable.Group direction="horizontal">
 *   <ThorgResizable.Panel>Content A</ThorgResizable.Panel>
 *   <ThorgResizable.Handle />
 *   <ThorgResizable.Panel>Content B</ThorgResizable.Panel>
 * </ThorgResizable.Group>
 * ```
 */
const ThorgResizableHandle: React.FC<ThorgResizableHandleProps> = ({ className, disabled }) => {
  return <PanelResizeHandle disabled={disabled} className={`${styles.thorgResizableHandle} ${className || ''}`} />;
};

/**
 * Extensible wrapper around react-resizable-panels for creating resizable layouts.
 * Provides themed resizable panels with automatic layout persistence.
 * Uses centralized CSS variables (--thorg-*) for theming.
 *
 * Components:
 * - `Group` - Container for panels, defines layout direction
 *  - Groups can be nested within other elements (Example: nesting a group within a panel)
 * - `Panel` - Individual resizable content areas
 * - `Handle` - Draggable dividers between panels
 *
 * @example
 * ```tsx
 * <ThorgResizable.Group direction="horizontal" autoSaveId="main-layout">
 *   <ThorgResizable.Panel initialSizePercent={70} minSizePercent={15}>
 *     <MainContent />
 *   </ThorgResizable.Panel>
 *   <ThorgResizable.Handle />
 *   <ThorgResizable.Panel initialSizePercent={30} minSizePercent={15}>
 *     <Sidebar />
 *   </ThorgResizable.Panel>
 * </ThorgResizable.Group>
 * ```
 */
const ThorgResizable: ThorgResizableComponents = {
  Group: ThorgResizableGroup,
  Panel: ThorgResizablePanel,
  Handle: ThorgResizableHandle,
};

export default ThorgResizable;
export { ThorgResizableGroup, ThorgResizablePanel, ThorgResizableHandle };
export type { ThorgResizableGroupProps, ThorgResizablePanelProps, ThorgResizableHandleProps };
