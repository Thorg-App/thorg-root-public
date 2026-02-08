import { useCallback, type ChangeEvent } from 'react';

export interface DevVSCEditorEmulatorProps {
  /** Current markdown content (source of truth) */
  markdown: string;

  /** Called when user edits in the textarea */
  onMarkdownChange: (newMarkdown: string) => void;
}

/**
 * Emulates VSCode's text editor using a raw textarea.
 * Displays raw markdown content and acts as the "source of truth".
 */
export function DevVSCEditorEmulator({
  markdown,
  onMarkdownChange,
}: DevVSCEditorEmulatorProps) {
  const handleChange = useCallback(
    (event: ChangeEvent<HTMLTextAreaElement>) => {
      onMarkdownChange(event.target.value);
    },
    [onMarkdownChange]
  );

  return (
    <div className="dev-vsc-editor">
      <div className="dev-vsc-editor__header">
        <span className="dev-vsc-editor__title">VSCode Emulator (Source of Truth)</span>
      </div>
      <textarea
        className="dev-vsc-editor__textarea"
        value={markdown}
        onChange={handleChange}
        placeholder="Enter markdown here..."
        spellCheck={false}
        aria-label="VSCode editor emulator"
      />
    </div>
  );
}
