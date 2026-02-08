/**
 * VSCode configuration management for Thorg extension.
 *
 * This module provides type-safe configuration definitions that can be
 * used to generate the JSON structure required by VSCode's package.json
 * configuration section.
 */
export * from './schemaTypes/VSCodeConfigurationDefinition';
export * from './schemaValues/ThorgVSCodeConfiguration';
export * from './generation/VSCodeConfigurationJsonGenerator';
export { SectionKeyMaker } from './schemaValues/impl/SectionKeyMaker';
export * from './schemaTypes';
