import * as crypto from 'crypto';

/**
 * Generates note IDs matching the Kotlin server format.
 *
 * Generated IDs are 25 characters long, using lowercase letters (a-z) and digits (0-9).
 *
 * Note on modulo bias: The algorithm uses `byte % 36` to map random bytes to characters.
 * Since 256 % 36 = 4, characters at indices 0-3 ('a', 'b', 'c', 'd') have a slightly higher
 * probability (~2.8% each) vs characters at indices 4-35 (~2.7% each), a ~14% relative bias.
 * This is acceptable for local-first PKM note IDs which are not security-critical.
 */
export class NoteIdGenerator {
  private static readonly NOTE_ID_LENGTH = 25;
  private static readonly NOTE_ID_CHARS = 'abcdefghijklmnopqrstuvwxyz0123456789'; // 36 chars

  /**
   * Generates a unique note ID.
   * @returns A 25-character string containing only lowercase letters and digits.
   */
  generate(): string {
    const bytes = crypto.randomBytes(NoteIdGenerator.NOTE_ID_LENGTH);
    let id = '';
    for (let i = 0; i < NoteIdGenerator.NOTE_ID_LENGTH; i++) {
      id += NoteIdGenerator.NOTE_ID_CHARS[bytes[i] % NoteIdGenerator.NOTE_ID_CHARS.length];
    }
    return id;
  }
}
