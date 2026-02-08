import { VisualPreferencesConfigDataReader } from '../startup';

export class ConfigManagerL1 {
  constructor(private readonly visualPreferencesConfigDataReader: VisualPreferencesConfigDataReader) {}

  async getMaxLengthForQuickPickLabel(): Promise<number> {
    return (await this.visualPreferencesConfigDataReader.readUnchecked()).vscQuickPickMaxLabelLength;
  }
}
