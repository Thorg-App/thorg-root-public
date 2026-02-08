import { describe, it, expect, beforeEach } from 'vitest';
import { NoteIdGenerator } from './NoteIdGenerator';

describe('NoteIdGenerator', () => {
  let generator: NoteIdGenerator;

  beforeEach(() => {
    generator = new NoteIdGenerator();
  });

  describe('generate', () => {
    describe('GIVEN a NoteIdGenerator instance', () => {
      describe('WHEN generating an ID', () => {
        it('THEN the ID has correct length (25 characters)', () => {
          const id = generator.generate();
          expect(id.length).toBe(25);
        });

        it('THEN the ID contains only valid characters (a-z, 0-9)', () => {
          const id = generator.generate();
          const validPattern = /^[a-z0-9]+$/;
          expect(id).toMatch(validPattern);
        });
      });

      describe('WHEN generating multiple IDs', () => {
        it('THEN each ID has the correct length', () => {
          for (let i = 0; i < 100; i++) {
            const id = generator.generate();
            expect(id.length).toBe(25);
          }
        });

        it('THEN each ID contains only valid characters', () => {
          const validPattern = /^[a-z0-9]+$/;
          for (let i = 0; i < 100; i++) {
            const id = generator.generate();
            expect(id).toMatch(validPattern);
          }
        });

        it('THEN different IDs are produced', () => {
          const ids = new Set<string>();
          const numGenerations = 100;

          for (let i = 0; i < numGenerations; i++) {
            ids.add(generator.generate());
          }

          // All 100 IDs should be unique (collision probability is negligible)
          expect(ids.size).toBe(numGenerations);
        });
      });
    });
  });
});
