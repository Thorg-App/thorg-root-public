export interface PingResponse {
  status: String;
  workspacePath: String;
  achievedStates: string[];
  /** Is ready for visual studio code plugin. */
  isReadyForVSC: boolean;
  isReachable: boolean;
  serverVersion: string;
  /** Server process ID */
  pid: number;
}
