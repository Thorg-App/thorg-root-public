import * as vscode from 'vscode';
import { DevSubCommand } from '../DevSubCommand';
import { AsgardQuickPickFactoryVSC } from '../../../../userIO/inputFromUser/AsgardQuickPickVSC';
import { AsgardQuickPick, AsgardQuickPickChoice } from '@thorg/core-shared';

/**
 * Represents a fruit with a name and color.
 * Used as example data for demonstrating AsgardQuickPick.
 */
class Fruit {
  constructor(
    public readonly name: string,
    public readonly color: string,
  ) {
  }

  toString(): string {
    return `${this.name} (${this.color})`;
  }
}

/**
 * Example DevSubCommand demonstrating AsgardQuickPick usage.
 *
 * Shows how to use AsgardQuickPick with custom data types (Fruit).
 * This example is referenced in AsgardQuickPick documentation.
 *
 * Usage:
 * 1. Run command: "Thorg: Run Dev SubCommand"
 * 2. Select "AsgardQuickPick Example"
 * 3. Choose a fruit from the list
 * 4. See the selected fruit's details
 */
export class AsgardQuickPickExampleDSC implements DevSubCommand {
  get uniqueName(): string {
    return 'AsgardQuickPick Example';
  }

  get description(): string {
    return 'Demonstrates AsgardQuickPick with fruit selection example';
  }

  async func(): Promise<void> {
    // Create picker instance
    const factory = new AsgardQuickPickFactoryVSC();
    const picker: AsgardQuickPick<Fruit> = factory.create<Fruit>({
      title: 'Select Your Favorite Fruit',
      placeholder: 'Choose a fruit to see its details...',
    });

    const choices = this.getChoices();

    try {
      // Show the picker and get user selection
      const result = await picker.show(choices);

      if (result) {
        // User made a selection
        const selectedFruit = result.data;

        vscode.window.showInformationMessage(
          `You selected: ${selectedFruit.toString()}`,
        );
      } else {
        // User cancelled the selection
        vscode.window.showInformationMessage('No fruit selected');
      }
    } finally {
      // Always dispose to clean up resources
      picker.dispose();
    }
  }

  private getChoices() {
    // Create sample fruits
    const apple = new Fruit('Apple', 'Red');
    const banana = new Fruit('Banana', 'Yellow');
    const cherry = new Fruit('Cherry', 'Dark Red');
    // Create choices with Fruit data
    const choices: Array<AsgardQuickPickChoice<Fruit>> = [
      {
        label: 'Apple',
        description: 'A red fruit',
        detail: 'Crisp and sweet, perfect for snacking',
        data: apple,
      },
      {
        label: 'Banana',
        description: 'A yellow fruit',
        detail: 'Soft and creamy, high in potassium',
        data: banana,
      },
      {
        label: 'Cherry',
        description: 'A dark red fruit',
        detail: 'Small and tart, great for desserts',
        data: cherry,
      },
    ];
    return choices;
  }
}
