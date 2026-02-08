import {
  VSCodeConfigurationDefinition,
  VSCodeConfigurationProperty,
  VSCodeConfigurationSection,
} from '../schemaTypes/VSCodeConfigurationDefinition';

/**
 * Generates JSON configuration compatible with VSCode's package.json format.
 *
 * Converts strongly-typed TypeScript configuration definitions into the JSON
 * structure expected by VSCode extensions in their package.json files.
 */
export class VSCodeConfigurationJsonGenerator {
  /**
   * Generates VSCode-compatible JSON configuration array.
   *
   * @param definition The TypeScript configuration definition
   * @returns JSON array suitable for package.json "configuration" field
   */
  static generateJson(definition: VSCodeConfigurationDefinition): unknown[] {
    return definition.sections.map((section) => VSCodeConfigurationJsonGenerator.sectionToJson(section));
  }

  /**
   * Converts a configuration section to JSON format.
   *
   * @param section The configuration section to convert
   * @returns JSON object representing the section
   */
  private static sectionToJson(section: VSCodeConfigurationSection): unknown {
    return {
      title: section.title,
      properties: VSCodeConfigurationJsonGenerator.propertiesToJson(section.properties),
    };
  }

  /**
   * Converts configuration properties to JSON format.
   *
   * @param properties Map of property names to their definitions
   * @returns JSON object with property definitions
   */
  private static propertiesToJson(
    properties: Record<string, VSCodeConfigurationProperty>
  ): Record<string, unknown> {
    const result: Record<string, unknown> = {};

    for (const [key, property] of Object.entries(properties)) {
      result[key] = VSCodeConfigurationJsonGenerator.propertyToJson(property);
    }

    return result;
  }

  /**
   * Converts a single configuration property to JSON format.
   *
   * Filters out undefined values to produce clean JSON that matches
   * the expected VSCode package.json format.
   *
   * @param property The configuration property to convert
   * @returns JSON object representing the property
   */
  private static propertyToJson(property: VSCodeConfigurationProperty): unknown {
    const result: Record<string, unknown> = {
      type: property.type,
      default: property.default,
      markdownDescription: property.markdownDescription,
      scope: property.scope,
    };

    // Add optional properties only if they are defined
    if (property.pattern !== undefined) {
      result.pattern = property.pattern;
    }
    if (property.minLength !== undefined) {
      result.minLength = property.minLength;
    }
    if (property.maxLength !== undefined) {
      result.maxLength = property.maxLength;
    }
    if (property.minimum !== undefined) {
      result.minimum = property.minimum;
    }
    if (property.maximum !== undefined) {
      result.maximum = property.maximum;
    }
    if (property.items !== undefined) {
      result.items = VSCodeConfigurationJsonGenerator.propertyToJson(property.items);
    }
    if (property.properties !== undefined) {
      result.properties = VSCodeConfigurationJsonGenerator.propertiesToJson(property.properties);
    }
    if (property.enum !== undefined) {
      result.enum = [...property.enum];
    }
    if (property.enumDescriptions !== undefined) {
      result.enumDescriptions = [...property.enumDescriptions];
    }
    if (property.deprecationMessage !== undefined) {
      result.deprecationMessage = property.deprecationMessage;
    }
    if (property.markdownDeprecationMessage !== undefined) {
      result.markdownDeprecationMessage = property.markdownDeprecationMessage;
    }

    return result;
  }
}
