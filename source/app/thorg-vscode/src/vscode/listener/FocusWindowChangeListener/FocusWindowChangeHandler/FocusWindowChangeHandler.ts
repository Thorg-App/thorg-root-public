export interface FocusWindowChangeHandler {
  handleWindowFocusChange(notePath: string | null, isFocused: boolean): void;
}
