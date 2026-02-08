/**
 *  Provides extension run info that is scoped to this machine.
 *
 *  VSCode works this way of scoping the run info to the machine
 *  (if you installed it on new machine you get welcome screens).
 *  So we are going to scope it to machine as well for now as it's
 *  much easier to implement it this way following VSCode APIs
 *  and users very well could have expectation of such behavior
 *  already. This is somewhat advantages to us as if users expect
 *  this sort of behavior it allows us to have another chance of showing
 *  users walkthrough screen after install.
 *
 *  ### Related
 *  - [Walkthrough for Basic Functionality](thorg://notes/2vkf8ktm8i6r77tz2e4w45q)
 *  */
export interface ExtensionRunInfo {
  /** True if this is the first time the extension has run (on this machine). */
  isFirstRun: boolean;

  /** True if the extension version has changed since last run (on this machine). */
  isUpdated: boolean;

  /** First run version (on this machine). */
  firstRunVersion: string | undefined;

  /** Previous run version (on this machine). */
  previousVersion: string | undefined;

  /** Current version (on this machine). */
  currentVersion: string;
}

/** Manager for getting {@link ExtensionRunInfo} main use case is to know
 *  whether the user has already, ran the extension before or not. */
export interface ExtensionRunManager {
  getInfo(): Promise<ExtensionRunInfo>;

  markAsRun(): Promise<void>;

  reset(): Promise<void>;
}
