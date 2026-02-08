/**
 * HTML parsing utilities for extracting attributes from inline HTML elements.
 *
 * Uses regex-based parsing for targeted attribute extraction.
 * NOT a full HTML parser - only supports implemented elements.
 */

/**
 * Parsed attributes from an img tag.
 */
export interface ImgAttributes {
  /** The image source URL (required for valid img) */
  src: string;
  /** Alternative text for accessibility */
  alt?: string;
  /** Title for tooltip */
  title?: string;
  /** Width in pixels */
  width?: number;
  /** Height in pixels */
  height?: number;
}

/**
 * Regex pattern for matching img tags.
 * Matches both self-closing (<img />) and void (<img>) forms.
 * Case-insensitive.
 */
const IMG_TAG_PATTERN = /^<img\s+[^>]*?\/?>$/i;

/**
 * Check if an HTML string is an img tag.
 *
 * @param html - The HTML string to check
 * @returns True if the string is an img tag
 */
export function isImgTag(html: string): boolean {
  const trimmed = html.trim();
  return IMG_TAG_PATTERN.test(trimmed);
}

/**
 * Extract an attribute value from an HTML string.
 * Handles both single and double quotes, and unquoted values.
 *
 * @param html - The HTML string to parse
 * @param attrName - The attribute name to extract
 * @returns The attribute value or undefined if not found
 */
function extractAttribute(html: string, attrName: string): string | undefined {
  // Pattern matches: attr="value", attr='value', or attr=value (no quotes)
  // Uses lookbehind to ensure we're matching the exact attribute name,
  // not a suffix (e.g., "data-src" when looking for "src").
  // Lookbehind requires either start of tag, whitespace, or quotes before attribute name.
  const pattern = new RegExp(
    `(?<=<|\\s)${attrName}\\s*=\\s*(?:"([^"]*)"|'([^']*)'|([^\\s>]+))`,
    'i'
  );
  const match = html.match(pattern);
  if (!match) return undefined;

  // Return first matched group (double-quoted, single-quoted, or unquoted)
  return match[1] ?? match[2] ?? match[3];
}

/**
 * Parse an img tag and extract its attributes.
 *
 * @param html - The HTML string containing the img tag
 * @returns Parsed attributes or null if not a valid img tag
 */
export function parseImgTag(html: string): ImgAttributes | null {
  const trimmed = html.trim();

  if (!isImgTag(trimmed)) {
    return null;
  }

  const src = extractAttribute(trimmed, 'src');

  // src is required for a valid img tag
  if (!src) {
    return null;
  }

  const alt = extractAttribute(trimmed, 'alt');
  const title = extractAttribute(trimmed, 'title');
  const widthStr = extractAttribute(trimmed, 'width');
  const heightStr = extractAttribute(trimmed, 'height');

  // Parse dimensions as integers, ignore invalid values
  const width = widthStr ? parseInt(widthStr, 10) : undefined;
  const height = heightStr ? parseInt(heightStr, 10) : undefined;

  return {
    src,
    alt: alt ?? undefined,
    title: title ?? undefined,
    width: isNaN(width as number) ? undefined : width,
    height: isNaN(height as number) ? undefined : height,
  };
}
