export type SystemNameConfigItem = {
  /** Regex pattern, of what is allowed. */
  pattern: string;
  /**
   * ALMOST ready to be used within regex but DOES NOT have the brackets "[]" around
   * the chars so that this can be used in inverse of regex. */
  allowedChars: string;
  minLength: number;
  maxLength: number;
};

export type SystemNameConfigType = {
  'Machine Name': SystemNameConfigItem;
  'Thorg Username': SystemNameConfigItem;
};

const defaultAllowedChars = 'a-z0-9-_';
/**
 * Regex pattern for system names (machine names and thorg usernames).
 * Must start with lowercase letter, followed by lowercase letters,
 * numbers, hyphens, or underscores.
 */
const defaultSystemNamePattern = `^[a-z][${defaultAllowedChars}]*$`;

/**
 * Use {@link SystemNameType} to get key of this configuration.
 *
 * This holds input configuration for:
 * - [Machine Name](thorg://notes/nd98vzou6xt7pyzv07ejnu5)
 * - [Thorg Username](thorg://notes/dd4urkuda2k0u9y4g2shz0u)
 *
 * NOTE: if you modify these make sure the changes align with messaging within
 * {@link SystemNameConfigValidator}, there is some spread of knowledge between
 * these two.
 * */
export const SYSTEM_NAME_CONFIG_CONSTANTS = {
  /** [Machine Name](thorg://notes/e2utao7fadssxpunp5tqy7m) */
  'Machine Name': {
    pattern: defaultSystemNamePattern,
    allowedChars: defaultAllowedChars,
    minLength: 3,
    /**
     *
     * Max length for machine names, 20 seems reasonable, given the following examples
     *
     * Examples:
     * [popos-desktop] is 13 chars.
     * [macos-laptop] is 13 chars.
     * [windows-desktop-12] is 18 chars.
     * */
    maxLength: 20,
  },
  /** [Thorg Username](thorg://notes/oymhwzewnffkk0stcymyssy) */
  'Thorg Username': {
    pattern: defaultSystemNamePattern,
    allowedChars: defaultAllowedChars,
    minLength: 3,
    /**
     *
     *  Number that we estimated to limit the length of the username.
     *
     *  Related doc [User Identifier](thorg://notes/dd4urkuda2k0u9y4g2shz0u)
     *
     *  ### Notes regarding truncation
     *  The default maximum path length on Windows is 260 characters.
     *
     *  The home folder on linux is stored at following location
     *  C:\Users\[username]
     *
     *  Our folder structure for a visit log file would look as follows:
     *  C:\Users\[username]\.thorg\qc\h\vh2\vaultid_cuirr8n62al4f5a2syhhk69\[username]\mid_hy82q28k3n\21clqftxwf27i9dgod82x7s.note_visit_log
     *
     *  Without the username we use up 112 letters. We are going to have 2 usernames in the path.
     *  Hence, we have 260 - 112 = 148 characters left. Typical usernames length are around
     *  10-20 characters. While higher lengths are supposedly about 30-39 characters.
     *
     *  By limiting the username to 40 characters, we accommodate the majority of the users,
     *  without truncation of their usernames. While retaining some buffer for file system
     *  path length in case we want to extend our folder structure in future.
     *  */
    maxLength: 40,
  },
} satisfies SystemNameConfigType;

export type SystemNameType = keyof typeof SYSTEM_NAME_CONFIG_CONSTANTS;
