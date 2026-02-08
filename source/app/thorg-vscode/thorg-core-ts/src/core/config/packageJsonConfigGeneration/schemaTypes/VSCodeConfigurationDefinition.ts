/**
 * TypeScript interfaces for VSCode configuration definitions.
 *
 * These interfaces provide strong typing for VSCode extension configurations,
 * enabling type-safe configuration definitions that can be converted to JSON
 * format compatible with package.json.
 */

import { FullyResolvedConfigurationKey } from '@thorg/core-shared';

/**
 * VSCode configuration scope defines where the configuration is stored.
 *
 * @see https://code.visualstudio.com/api/references/contribution-points#configuration
 *      look for 'scope'
 */
export type VSCodeConfigurationScope =
  | 'application' // User settings, synced across machines
  | 'machine' // Machine-specific settings, not synced
  | 'window' // Window-specific settings
  | 'resource'; // Resource/folder-specific settings

/**
 * VSCode configuration property types supported by the extension API.
 */
export type VSCodeConfigurationType = 'string' | 'number' | 'integer' | 'boolean' | 'array' | 'object' | 'null';

export type ConfigDefaultValue = string | number | boolean;

/**
 * Definition for a single VSCode configuration property.
 *
 * Maps to the structure expected by VSCode's configuration contribution point.
 *
 * We will NOT be defining this value directly, instead we will be generating
 * this value from pre-property values {@link VSCodeConfigurationPreProperty}
 * that way we will have an easier time adjusting formatting etc.
 */
export interface VSCodeConfigurationProperty {
  readonly type: VSCodeConfigurationType;
  readonly default: unknown;
  readonly scope: VSCodeConfigurationScope;
  readonly pattern?: string;
  readonly minLength?: number;
  readonly maxLength?: number;
  readonly minimum?: number;
  readonly maximum?: number;
  readonly items?: VSCodeConfigurationProperty;
  readonly properties?: Record<string, VSCodeConfigurationProperty>;
  readonly enum?: readonly unknown[];
  readonly enumDescriptions?: readonly string[];
  readonly markdownDescription: string;
  readonly deprecationMessage?: string;
  readonly markdownDeprecationMessage?: string;
}

/**
 * A group of related configuration properties with a title.
 *
 * Maps to individual objects in the configuration array in package.json.
 */
export interface VSCodeConfigurationSection {
  readonly title: string;
  readonly properties: Record<FullyResolvedConfigurationKey, VSCodeConfigurationProperty>;
}

/**
 * Complete VSCode configuration definition.
 *
 * Maps to the "configuration" array in package.json.
 */
export interface VSCodeConfigurationDefinition {
  readonly sections: readonly VSCodeConfigurationSection[];
}
