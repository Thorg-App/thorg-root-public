import { describe, it, expect, vi, beforeEach } from 'vitest';
import * as vscode from 'vscode';
import { AsgardQuickPickVSC } from './AsgardQuickPickVSC';
import { AsgardQuickPickFactoryVSC } from './AsgardQuickPickFactoryVSC';
import { AsgardQuickPickChoice, AsgardQuickPickConfig } from '@thorg/core-shared';

// Mock VSCode API
vi.mock('vscode', () => {
  const mockDisposable = {
    dispose: vi.fn(),
  };

  const mockQuickPick = {
    title: '',
    placeholder: '',
    ignoreFocusOut: false,
    canSelectMany: false,
    matchOnDescription: false,
    matchOnDetail: false,
    items: [],
    activeItems: [],
    selectedItems: [],
    show: vi.fn(),
    hide: vi.fn(),
    dispose: vi.fn(),
    onDidAccept: vi.fn(() => mockDisposable),
    onDidHide: vi.fn(() => mockDisposable),
    onDidChangeSelection: vi.fn(() => mockDisposable),
  };

  return {
    window: {
      createQuickPick: vi.fn(() => mockQuickPick),
    },
  };
});

describe('AsgardQuickPickVSC', () => {
  let mockQuickPick: any;

  beforeEach(() => {
    // Reset mock before each test
    mockQuickPick = (vscode.window.createQuickPick as any)();
    vi.clearAllMocks();
  });

  describe('Constructor and Configuration', () => {
    it('should apply configuration correctly', () => {
      // GIVEN
      const config: AsgardQuickPickConfig = {
        title: 'Test Title',
        placeholder: 'Test Placeholder',
        ignoreFocusOut: false,
      };

      // WHEN
      const picker = new AsgardQuickPickVSC<string>(config);

      // THEN
      expect(mockQuickPick.title).toBe('Test Title');
      expect(mockQuickPick.placeholder).toBe('Test Placeholder');
      expect(mockQuickPick.ignoreFocusOut).toBe(false);
    });

    it('should use default values when optional config not provided', () => {
      // GIVEN
      const config: AsgardQuickPickConfig = {
        title: 'Test',
      };

      // WHEN
      const picker = new AsgardQuickPickVSC<string>(config);

      // THEN
      expect(mockQuickPick.placeholder).toBe('');
      expect(mockQuickPick.ignoreFocusOut).toBe(true); // Default
    });

    it('should set VSCode-specific defaults', () => {
      // GIVEN
      const config: AsgardQuickPickConfig = {
        title: 'Test',
      };

      // WHEN
      const picker = new AsgardQuickPickVSC<string>(config);

      // THEN
      expect(mockQuickPick.canSelectMany).toBe(false);
      expect(mockQuickPick.matchOnDescription).toBe(true);
      expect(mockQuickPick.matchOnDetail).toBe(true);
      expect((mockQuickPick as any).sortByLabel).toBe(false);
    });
  });

  describe('show() - User Selection', () => {
    it('should return selected choice when user accepts', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices: AsgardQuickPickChoice<string>[] = [
        { label: 'Option 1', data: 'opt1' },
        { label: 'Option 2', data: 'opt2' },
      ];

      // Setup mock to simulate user selecting first item
      mockQuickPick.onDidAccept.mockImplementation((callback: () => void) => {
        // Simulate selection
        mockQuickPick.selectedItems = [
          {
            label: 'Option 1',
            choice: choices[0],
          },
        ];
        // Immediately trigger callback
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const resultPromise = picker.show(choices);

      // THEN
      const result = await resultPromise;
      expect(result).toEqual(choices[0]);
      expect(result?.data).toBe('opt1');
    });

    it('should return null when user dismisses', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices: AsgardQuickPickChoice<string>[] = [
        { label: 'Option 1', data: 'opt1' },
      ];

      // Setup mock to simulate dismissal
      // onDidAccept should not fire, only onDidHide
      mockQuickPick.onDidAccept.mockImplementation(() => {
        return { dispose: vi.fn() };
      });

      mockQuickPick.onDidHide.mockImplementation((callback: () => void) => {
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const resultPromise = picker.show(choices);

      // THEN
      const result = await resultPromise;
      expect(result).toBeNull();
    });

    it('should convert choices to VSCode QuickPickItems correctly', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices: AsgardQuickPickChoice<string>[] = [
        {
          label: 'Label',
          description: 'Description',
          detail: 'Detail',
          data: 'data1',
          picked: true,
        },
      ];

      // Setup mock to capture items
      mockQuickPick.onDidAccept.mockImplementation((callback: () => void) => {
        mockQuickPick.selectedItems = [mockQuickPick.items[0]];
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      await picker.show(choices);

      // THEN
      expect(mockQuickPick.items).toHaveLength(1);
      expect(mockQuickPick.items[0]).toMatchObject({
        label: 'Label',
        description: 'Description',
        detail: 'Detail',
        picked: true,
        alwaysShow: false,
      });
      expect(mockQuickPick.items[0].choice).toEqual(choices[0]);
    });

    it('should set active item when choice is picked', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices: AsgardQuickPickChoice<string>[] = [
        { label: 'Option 1', data: 'opt1' },
        { label: 'Option 2', data: 'opt2', picked: true },
      ];

      mockQuickPick.onDidAccept.mockImplementation(() => ({ dispose: vi.fn() }));

      // WHEN
      const showPromise = picker.show(choices);

      // THEN
      await new Promise((resolve) => setTimeout(resolve, 10));
      expect(mockQuickPick.activeItems).toHaveLength(1);
      expect(mockQuickPick.activeItems[0].choice.label).toBe('Option 2');
    });
  });

  describe('show() - Multiple Calls', () => {
    it('should support reusing instance for multiple show() calls', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices1: AsgardQuickPickChoice<string>[] = [
        { label: 'First Call', data: 'first' },
      ];

      const choices2: AsgardQuickPickChoice<string>[] = [
        { label: 'Second Call', data: 'second' },
      ];

      // First call
      mockQuickPick.onDidAccept.mockImplementationOnce((callback: () => void) => {
        mockQuickPick.selectedItems = [{ choice: choices1[0] }];
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const result1 = await picker.show(choices1);

      // THEN
      expect(result1?.data).toBe('first');

      // Second call
      mockQuickPick.onDidAccept.mockImplementationOnce((callback: () => void) => {
        mockQuickPick.selectedItems = [{ choice: choices2[0] }];
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const result2 = await picker.show(choices2);

      // THEN
      expect(result2?.data).toBe('second');
    });
  });

  describe('show() - Edge Cases', () => {
    it('should handle empty choices array', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      mockQuickPick.onDidHide.mockImplementation((callback: () => void) => {
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const result = await picker.show([]);

      // THEN
      expect(mockQuickPick.items).toHaveLength(0);
      expect(result).toBeNull();
    });

    it('should handle choice without optional fields', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices: AsgardQuickPickChoice<string>[] = [
        { label: 'Minimal', data: 'minimal' },
      ];

      mockQuickPick.onDidAccept.mockImplementation((callback: () => void) => {
        mockQuickPick.selectedItems = [mockQuickPick.items[0]];
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      await picker.show(choices);

      // THEN
      expect(mockQuickPick.items[0]).toMatchObject({
        label: 'Minimal',
        description: undefined,
        detail: undefined,
        picked: undefined,
      });
    });

    it('should return null when no item selected on accept', async () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      const choices: AsgardQuickPickChoice<string>[] = [
        { label: 'Option', data: 'opt' },
      ];

      mockQuickPick.onDidAccept.mockImplementation((callback: () => void) => {
        mockQuickPick.selectedItems = []; // No selection
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const result = await picker.show(choices);

      // THEN
      expect(result).toBeNull();
    });
  });

  describe('dispose()', () => {
    it('should dispose of VSCode QuickPick', () => {
      // GIVEN
      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<string>(config);

      // WHEN
      picker.dispose();

      // THEN
      expect(mockQuickPick.dispose).toHaveBeenCalled();
    });
  });

  describe('Type Safety', () => {
    it('should preserve type-safe data payload', async () => {
      // GIVEN
      interface CustomData {
        id: number;
        name: string;
      }

      const config: AsgardQuickPickConfig = { title: 'Test' };
      const picker = new AsgardQuickPickVSC<CustomData>(config);

      const choices: AsgardQuickPickChoice<CustomData>[] = [
        { label: 'Item', data: { id: 1, name: 'Test' } },
      ];

      mockQuickPick.onDidAccept.mockImplementation((callback: () => void) => {
        mockQuickPick.selectedItems = [mockQuickPick.items[0]];
        setTimeout(callback, 0);
        return { dispose: vi.fn() };
      });

      // WHEN
      const result = await picker.show(choices);

      // THEN
      expect(result).toBeDefined();
      expect(result?.data.id).toBe(1);
      expect(result?.data.name).toBe('Test');
    });
  });
});

describe('AsgardQuickPickFactoryVSC', () => {
  it('should create AsgardQuickPickVSC instances', () => {
    // GIVEN
    const factory = new AsgardQuickPickFactoryVSC();
    const config: AsgardQuickPickConfig = { title: 'Test' };

    // WHEN
    const picker = factory.create<string>(config);

    // THEN
    expect(picker).toBeInstanceOf(AsgardQuickPickVSC);
  });

  it('should create instances with different type parameters', () => {
    // GIVEN
    const factory = new AsgardQuickPickFactoryVSC();

    // WHEN
    const stringPicker = factory.create<string>({ title: 'String' });
    const numberPicker = factory.create<number>({ title: 'Number' });

    // THEN
    expect(stringPicker).toBeInstanceOf(AsgardQuickPickVSC);
    expect(numberPicker).toBeInstanceOf(AsgardQuickPickVSC);
  });
});
