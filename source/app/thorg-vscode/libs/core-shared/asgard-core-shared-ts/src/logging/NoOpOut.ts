import { Val } from './data/index';
import { Out } from './Out';
import { LogLevel } from './data/LogLevel';

export class NoOpOut implements Out {
  dataErrorNoWaiting(message: string, ...values: Val[]): void {
  }

  warnNoWaiting(message: string, ...values: Val[]): void {}

  infoNoWaiting(message: string, ...values: Val[]): void {}

  debugNoWaiting(message: string, ...values: Val[]): void {}

  errorNoWaiting(message: string, ...values: Val[]): void {}

  async dataError(message: string, ...values: Val[]): Promise<void> {}

  async debug(message: string, ...values: Val[]): Promise<void> {}

  async error(message: string, ...values: Val[]): Promise<void> {}

  async info(message: string, ...values: Val[]): Promise<void> {}



  async warn(message: string, ...values: Val[]): Promise<void> {}

  async log(logLevel: LogLevel, message: string, ...values: Val[]): Promise<void> {}

  infoHighlightNoWaiting(message: string, ...values: Val[]): void {}
}
