import { describe, it, expect } from 'vitest';
import { MultiStepInputRunnerImpl } from './MultiStepInputRunnerImpl';
import { ValidationResult } from '@thorg/core';

interface TestState {
  name: string;
  email: string;
  useFeature: boolean;
}

describe('MultiStepInputRunnerImpl', () => {
  it('should build a multi-step input with all step types', () => {
    const builder = new MultiStepInputRunnerImpl<TestState>()
      .addInputStep('name', {
        title: 'Enter Name',
        prompt: 'Enter your name',
        validate: async (value: string): Promise<ValidationResult> => ({
          isValid: value.length > 0,
          message: value.length === 0 ? 'Name is required' : undefined,
        }),
      })
      .addInputStep('email', {
        title: 'Enter Email',
        prompt: 'Enter your email',
        defaultValue: (state) => (state.name ? `${state.name}@example.com` : ''),
      })
      .addQuickPickStep(
        'useFeature',
        {
          title: 'Use Feature',
          placeholder: 'Would you like to use this feature?',
          items: [
            { label: 'Yes', description: 'Enable feature' },
            { label: 'No', description: 'Disable feature' },
          ],
        },
        (pick) => pick.label === 'Yes'
      );

    expect(builder).toBeInstanceOf(MultiStepInputRunnerImpl);
  });

  it('should handle type-safe state management', () => {
    const builder = new MultiStepInputRunnerImpl<TestState>()
      .addInputStep('name', {
        title: 'Name',
        prompt: 'Enter name',
      })
      .addInputStep('email', {
        title: 'Email',
        prompt: 'Enter email',
        defaultValue: (state) => {
          // This should be type-safe - state has Partial<TestState>
          return state.name ? `${state.name}@test.com` : '';
        },
      });

    expect(builder).toBeInstanceOf(MultiStepInputRunnerImpl);
  });
});
