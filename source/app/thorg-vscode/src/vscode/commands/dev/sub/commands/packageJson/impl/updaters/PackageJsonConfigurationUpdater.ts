import { ThorgVSCodeConfiguration, VSCodeConfigurationJsonGenerator } from '@thorg/core';

/**
 * Updates package.json configuration section from TypeScript definitions.
 *
 * Extracts configuration generation logic from UpdatePackageJsonConfigurationCommand.
 */
export class PackageJsonConfigurationUpdater {
  /**
   * Updates the configuration section of the given package.json object.
   *
   * @param packageJson The package.json object to update
   * @returns true if changes were made, false otherwise
   */
  updateConfiguration(packageJson: any): boolean {
    const thorgVSCodeConfiguration = new ThorgVSCodeConfiguration();
    const generatedConfiguration = VSCodeConfigurationJsonGenerator.generateJson(
      thorgVSCodeConfiguration.definition
    );

    if (!packageJson.contributes) {
      packageJson.contributes = {};
    }

    const currentConfig = packageJson.contributes.configuration || [];
    const configChanged = JSON.stringify(currentConfig) !== JSON.stringify(generatedConfiguration);

    if (configChanged) {
      packageJson.contributes.configuration = generatedConfiguration;
    }

    return configChanged;
  }
}
