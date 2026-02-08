import { Val } from './data';

export interface OutFactory {
  getOutForClass(className: string): Out;
}

export interface Out {
  debugNoWaiting(message: string, ...values: Val[]): void;
  infoNoWaiting(message: string, ...values: Val[]): void;
  infoHighlightNoWaiting(message: string, ...values: Val[]): void;
  dataErrorNoWaiting(message: string, ...values: Val[]): void;
  warnNoWaiting(message: string, ...values: Val[]): void;
  errorNoWaiting(message: string, ...values: Val[]): void;
}
