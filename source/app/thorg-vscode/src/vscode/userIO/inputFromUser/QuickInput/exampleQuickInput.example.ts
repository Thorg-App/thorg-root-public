import * as vscode from 'vscode';
import { AsgardQuickInputExecutor, AsgardValidationResult, OutFactory } from '@thorg/core-shared';
import { AsgardInputValidator } from '@thorg/core-shared';
import { VSCodeQuickInputExecutor } from './VSCodeQuickInputExecutor';

/**
 * Example validator that requires non-empty input
 */
class RequiredInputValidator implements AsgardInputValidator {
  async validate(value: string): Promise<AsgardValidationResult> {
    if (!value.trim()) {
      return {
        value,
        isValid: false,
        message: 'Input cannot be empty',
      };
    }
    return { value, isValid: true };
  }
}

/**
 * Example validator for email format
 */
class EmailValidator implements AsgardInputValidator {
  async validate(value: string): Promise<AsgardValidationResult> {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(value)) {
      return {
        value,
        isValid: false,
        message: 'Please enter a valid email address',
      };
    }
    return { value, isValid: true };
  }
}

/**
 * Example of how VSCode extension uses the quick input abstraction
 */
export async function exampleQuickInputMain(outFactory: OutFactory): Promise<void> {
  // Create the appropriate executor for VSCode
  const executor = new VSCodeQuickInputExecutor(outFactory);

  try {
    // Example 1: Simple input without validation
    const nameResult = await getNameFromUser(executor);
    if (!nameResult.cancelled && nameResult.value) {
      vscode.window.showInformationMessage(`Hello, ${nameResult.value}!`);
    }

    // Example 2: Input with validation
    const emailResult = await getEmailFromUser(executor);
    if (!emailResult.cancelled && emailResult.value) {
      vscode.window.showInformationMessage(`Email saved: ${emailResult.value}`);
    }

    // Example 3: Input with number validation
    const numberResult = await getNumberFromUser(executor);
    if (!numberResult.cancelled && numberResult.value !== undefined) {
      const num = parseInt(numberResult.value, 10);
      vscode.window.showInformationMessage(`Number doubled: ${num * 2}`);
    }
  } catch (error) {
    vscode.window.showErrorMessage(`Input failed: ${error}`);
  }
}

/**
 * Example library function that gets user name
 * This function has no VSCode dependencies
 */
async function getNameFromUser(inputExecutor: AsgardQuickInputExecutor) {
  return inputExecutor.execute({
    title: 'User Information',
    prompt: 'Enter your name',
    placeholder: 'e.g. John Doe',
    validator: new RequiredInputValidator(),
  });
}

/**
 * Example library function that gets email with validation
 */
async function getEmailFromUser(inputExecutor: AsgardQuickInputExecutor) {
  return inputExecutor.execute({
    title: 'Email Setup',
    prompt: 'Enter your email address',
    placeholder: 'user@example.com',
    validator: new EmailValidator(),
  });
}

/**
 * Example library function that gets number with validation
 */
async function getNumberFromUser(inputExecutor: AsgardQuickInputExecutor) {
  return inputExecutor.execute({
    title: 'Number Input',
    prompt: 'Enter a number',
    placeholder: '42',
    validator: {
      async validate(value: string): Promise<AsgardValidationResult> {
        const num = parseInt(value, 10);
        if (isNaN(num)) {
          return {
            value,
            isValid: false,
            message: 'Please enter a valid number',
          };
        }
        return { value, isValid: true };
      },
    },
  });
}
