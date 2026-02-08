/**
 * Unit tests for hover zone detection logic.
 *
 * The activation zone is a 32px band centered on each edge:
 * - 16px inside the table edge
 * - 16px outside the table edge
 *
 * GIVEN/WHEN/THEN BDD pattern for clarity.
 */
import { describe, it, expect } from 'vitest';
import { detectHoverZone, EDGE_THRESHOLD } from './hoverZoneDetection';

// Helper to create a table rect for testing
function createTableRect(
  left: number,
  top: number,
  width: number,
  height: number
): DOMRect {
  return {
    left,
    top,
    right: left + width,
    bottom: top + height,
    width,
    height,
    x: left,
    y: top,
    toJSON: () => ({}),
  };
}

describe('detectHoverZone', () => {
  // Standard table rect for most tests: 100x80 at position (50, 50)
  const tableRect = createTableRect(50, 50, 100, 80);
  // Table bounds: left=50, right=150, top=50, bottom=130

  describe('GIVEN edge threshold constant', () => {
    it('THEN threshold is 16 pixels (32px total activation band)', () => {
      expect(EDGE_THRESHOLD).toBe(16);
    });
  });

  describe('GIVEN mouse inside table but not near edges', () => {
    it('WHEN in center THEN returns "none"', () => {
      // Center point: (100, 90)
      const result = detectHoverZone(100, 90, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN near top edge but not bottom/right THEN returns "none"', () => {
      // Near top: y=55 (within threshold from top, but we don't detect top)
      const result = detectHoverZone(100, 55, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN near left edge but not bottom/right THEN returns "none"', () => {
      // Near left: x=55 (within threshold from left, but we don't detect left)
      const result = detectHoverZone(55, 90, tableRect);
      expect(result).toBe('none');
    });
  });

  describe('GIVEN mouse near bottom edge (16px inside OR outside)', () => {
    it('WHEN 10px inside bottom edge THEN returns "bottom"', () => {
      // bottom=130, 10px inside = y=120
      const result = detectHoverZone(100, 120, tableRect);
      expect(result).toBe('bottom');
    });

    it('WHEN exactly at bottom boundary THEN returns "bottom"', () => {
      const result = detectHoverZone(100, 130, tableRect);
      expect(result).toBe('bottom');
    });

    it('WHEN 10px outside bottom edge THEN returns "bottom"', () => {
      // bottom=130, 10px outside = y=140
      const result = detectHoverZone(100, 140, tableRect);
      expect(result).toBe('bottom');
    });

    it('WHEN exactly at threshold inside bottom THEN returns "bottom"', () => {
      // bottom=130, threshold=16, so y=114 is exactly at threshold inside
      const result = detectHoverZone(100, 130 - EDGE_THRESHOLD, tableRect);
      expect(result).toBe('bottom');
    });

    it('WHEN exactly at threshold outside bottom THEN returns "bottom"', () => {
      // bottom=130, threshold=16, so y=146 is exactly at threshold outside
      const result = detectHoverZone(100, 130 + EDGE_THRESHOLD, tableRect);
      expect(result).toBe('bottom');
    });

    it('WHEN just outside threshold inside THEN returns "none"', () => {
      // y=113 is 17px inside from bottom, outside the 16px threshold
      const result = detectHoverZone(100, 130 - EDGE_THRESHOLD - 1, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN just outside threshold outside THEN returns "none"', () => {
      // y=147 is 17px outside from bottom, outside the 16px threshold
      const result = detectHoverZone(100, 130 + EDGE_THRESHOLD + 1, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN near bottom but outside left boundary THEN returns "none"', () => {
      // x=45 is to the left of table (left=50)
      const result = detectHoverZone(45, 120, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN near bottom and outside table on right (within extended bounds) THEN returns "both"', () => {
      // x=160 is within 16px of right edge, y=130 is at bottom edge
      // Both edges are within threshold, so this returns "both"
      const result = detectHoverZone(160, 130, tableRect);
      expect(result).toBe('both');
    });
  });

  describe('GIVEN mouse near right edge (16px inside OR outside)', () => {
    it('WHEN 10px inside right edge THEN returns "right"', () => {
      // right=150, 10px inside = x=140
      const result = detectHoverZone(140, 90, tableRect);
      expect(result).toBe('right');
    });

    it('WHEN exactly at right boundary THEN returns "right"', () => {
      const result = detectHoverZone(150, 90, tableRect);
      expect(result).toBe('right');
    });

    it('WHEN 10px outside right edge THEN returns "right"', () => {
      // right=150, 10px outside = x=160
      const result = detectHoverZone(160, 90, tableRect);
      expect(result).toBe('right');
    });

    it('WHEN exactly at threshold inside right THEN returns "right"', () => {
      // right=150, threshold=16, so x=134 is exactly at threshold inside
      const result = detectHoverZone(150 - EDGE_THRESHOLD, 90, tableRect);
      expect(result).toBe('right');
    });

    it('WHEN exactly at threshold outside right THEN returns "right"', () => {
      // right=150, threshold=16, so x=166 is exactly at threshold outside
      const result = detectHoverZone(150 + EDGE_THRESHOLD, 90, tableRect);
      expect(result).toBe('right');
    });

    it('WHEN just outside threshold inside THEN returns "none"', () => {
      // x=133 is 17px inside from right, outside the 16px threshold
      const result = detectHoverZone(150 - EDGE_THRESHOLD - 1, 90, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN just outside threshold outside THEN returns "none"', () => {
      // x=167 is 17px outside from right, outside the 16px threshold
      const result = detectHoverZone(150 + EDGE_THRESHOLD + 1, 90, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN near right but above table THEN returns "none"', () => {
      // y=45 is above table (top=50)
      const result = detectHoverZone(140, 45, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN near right and below table (within extended bounds) THEN returns "both"', () => {
      // x=150 is at right edge, y=140 is within 16px of bottom edge
      // Both edges are within threshold, so this returns "both"
      const result = detectHoverZone(150, 140, tableRect);
      expect(result).toBe('both');
    });
  });

  describe('GIVEN mouse at bottom-right corner', () => {
    it('WHEN inside table corner area THEN returns "both"', () => {
      // Both within 16px inside: x=140, y=120
      const result = detectHoverZone(140, 120, tableRect);
      expect(result).toBe('both');
    });

    it('WHEN exactly at bottom-right corner THEN returns "both"', () => {
      const result = detectHoverZone(150, 130, tableRect);
      expect(result).toBe('both');
    });

    it('WHEN outside table at corner area THEN returns "both"', () => {
      // Outside but within threshold: x=160, y=140
      const result = detectHoverZone(160, 140, tableRect);
      expect(result).toBe('both');
    });

    it('WHEN at threshold boundaries for both edges THEN returns "both"', () => {
      // x=134 (threshold inside from right), y=114 (threshold inside from bottom)
      const result = detectHoverZone(150 - EDGE_THRESHOLD, 130 - EDGE_THRESHOLD, tableRect);
      expect(result).toBe('both');
    });
  });

  describe('GIVEN mouse completely outside activation zones', () => {
    it('WHEN above table THEN returns "none"', () => {
      const result = detectHoverZone(100, 40, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN far below table THEN returns "none"', () => {
      // y=150 is 20px below bottom (130), outside 16px threshold
      const result = detectHoverZone(100, 150, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN left of table THEN returns "none"', () => {
      const result = detectHoverZone(40, 90, tableRect);
      expect(result).toBe('none');
    });

    it('WHEN far right of table THEN returns "none"', () => {
      // x=170 is 20px to the right of edge (150), outside 16px threshold
      const result = detectHoverZone(170, 90, tableRect);
      expect(result).toBe('none');
    });
  });
});
