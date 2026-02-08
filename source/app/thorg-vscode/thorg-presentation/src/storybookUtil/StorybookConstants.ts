export class StorybookConstants {
  /** Looking at logs its sub 10 millis for regular get note calls so settings it to 25
   *  for UI to feel responsive even if it takes longer for some of the calls. */
  static readonly SIMULATED_DELAY_ON_THORG_SERVER_API_CALL_MILLIS = 25;
}
