import { VSCodeConfigurationDefinition } from '../schemaTypes/VSCodeConfigurationDefinition';
import { VSCodeConfigurationSectionMaker } from './impl/VSCodeConfigurationSectionMaker';
import { ThorgCoreConstants } from '../../../ThorgCoreConstants';

/**
 * Complete VSCode configuration for the Thorg extension.
 *
 * This configuration mirrors the structure defined in package.json but provides:
 * - Type safety through TypeScript interfaces
 * - Single source of truth for validation rules
 * - Ability to generate JSON programmatically
 *
 * The configuration is organized into sections matching the current package.json structure.
 */
export class ThorgVSCodeConfiguration {
  /**
   * Complete configuration definition for the Thorg VSCode extension.
   *
   * This definition can be converted to JSON format compatible with package.json
   * using the VSCodeConfigurationJsonGenerator.
   */
  get definition(): VSCodeConfigurationDefinition {
    const maker: VSCodeConfigurationSectionMaker = new VSCodeConfigurationSectionMaker();
    const sections = ThorgCoreConstants.VSCode.ConfigV2.Sections;

    return {
      sections: [
        maker.makeSection(sections.StartupSetup),
        maker.makeSection(sections.VisitHistory),
        maker.makeSection(sections.VisualPreferences),
        maker.makeSection(sections.AdvancedConfig),
        maker.makeSection(sections.ThorgDeveloper),
      ],
    } satisfies VSCodeConfigurationDefinition;
  }
}
