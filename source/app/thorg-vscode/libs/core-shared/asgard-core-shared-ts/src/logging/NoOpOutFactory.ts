import { Out, OutFactory } from './Out';
import { NoOpOut } from './NoOpOut';

/** This should NOT be used in production. This is mainly for wiring up tests. */
export class NoOpOutFactory implements OutFactory {
  static readonly INSTANCE: NoOpOutFactory = new NoOpOutFactory();
  getOutForClass(className: string): Out {
    return new NoOpOut();
  }
}
