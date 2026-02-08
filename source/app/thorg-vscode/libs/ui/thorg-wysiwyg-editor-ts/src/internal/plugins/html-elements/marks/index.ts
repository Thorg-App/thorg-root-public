/**
 * HTML Marks plugin components.
 *
 * Provides support for HTML mark elements: <ins>, <u>, <mark>, <kbd>, <sub>, <sup>
 *
 * Remark plugin transforms HTML tags in MDAST to custom mark nodes.
 * Mark schemas render them in ProseMirror and handle serialization.
 */

// Remark plugin (MDAST transformation)
export { remarkHtmlMarks, HTML_MARK_TAGS } from './remarkHtmlMarks';
export type { MarkMdastNode } from './remarkHtmlMarks';

// Mark schemas
export { insertMark } from './insertMark';
export { highlightMark } from './highlightMark';
export { kbdMark } from './kbdMark';
export { subMark } from './subMark';
export { supMark } from './supMark';
