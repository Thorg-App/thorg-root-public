Okay, here's a detailed plan to refactor the `ThorgServerLifecycleManager` code to meet the specified goals. This plan focuses on making `ShutdownServerState` capable of shutting down any server (managed or external) with an HTTP-first approach, and renaming `_stopManagedProcessLogic`.

**Core Goals:**

1.  **`ShutdownServerState` to allow shutting down even if the process was not started by us.**
    *   It should attempt HTTP shutdown first, even if it's not a managed process (provided a client connection exists).
    *   It should fallback to shutdown by process signal *only if it is a managed process* and the process is still running.
2.  **Rename `_stopManagedProcessLogic` to `_shutdownServer`** to reflect its broader role.

---

**Detailed Refactoring Plan:**

**Phase 1: Refactor Core Shutdown Logic and Rename Method**

1.  **File: `ThorgServerLifecycleManagerImpl.ts`**
    *   **Action:** Rename the private helper method `_stopManagedProcessLogic` to `_shutdownServer`.
        *   Old signature: `public async _stopManagedProcessLogic(context: string): Promise<void>`
        *   New signature: `public async _shutdownServer(shutdownContext: string): Promise<void>`
    *   **Action:** Modify the implementation of the newly renamed `_shutdownServer` method.
        *   This method will now encapsulate the full shutdown sequence: HTTP attempt first, then conditional process signal for managed processes.
        *   **Implementation Details for `_shutdownServer`:**
            ```typescript
            public async _shutdownServer(shutdownContext: string): Promise<void> {
              this.out.infoNoWaiting(`_shutdownServer: Initiating shutdown. Context: ${shutdownContext}`);
              let httpShutdownAttempted = false;
              let httpShutdownSuccessful = false;

              // Step 1: Attempt HTTP shutdown if a server client exists
              if (this._serverClient) {
                this.out.infoNoWaiting(`_shutdownServer: Attempting HTTP shutdown via client. Port: ${this._currentPort || 'unknown'}. Context: ${shutdownContext}`);
                httpShutdownAttempted = true;
                try {
                  await this._serverClient.shutdownServer();
                  this.out.infoNoWaiting(`_shutdownServer: HTTP shutdown signal sent successfully. Context: ${shutdownContext}`);
                  httpShutdownSuccessful = true;
                  // Give a brief moment for the server to process the HTTP shutdown
                  await delay(500); // Consider making this duration configurable
                } catch (e) {
                  this.out.warnNoWaiting(`_shutdownServer: HTTP shutdown signal failed. Context: ${shutdownContext}`, new ValError(e));
                  // Proceed to signal-based stop if managed, or just disconnect if external
                }
              } else {
                this.out.infoNoWaiting(`_shutdownServer: No server client available, skipping HTTP shutdown. Context: ${shutdownContext}`);
              }

              // Step 2: Handle managed process (if applicable)
              if (this.wasServerStartedByUs() && this._managedProcess) {
                const pidInfo = new Val(this._managedProcess.pid, ValType.PROCESS_ID);
                this.out.infoNoWaiting(`_shutdownServer: Server was started by us. Checking managed process state.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                
                if (this._managedProcess.isProcessRunning()) {
                  if (httpShutdownSuccessful) {
                    this.out.infoNoWaiting(`_shutdownServer: HTTP shutdown sent to managed process, but it's still running. Proceeding with signal.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                  } else if (httpShutdownAttempted) {
                    this.out.infoNoWaiting(`_shutdownServer: HTTP shutdown for managed process failed or client was unavailable. Proceeding with signal.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                  } else {
                    this.out.infoNoWaiting(`_shutdownServer: No HTTP shutdown attempted or client unavailable for managed process. Attempting to stop with signal.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                  }

                  try {
                    await this._managedProcess.requestToStop(); // Sends SIGTERM
                    this.out.infoNoWaiting(`_shutdownServer: Signal request sent to managed process.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                    
                    // Wait for the process to actually exit if a completion promise is available.
                    // _handleManagedProcessExitEvent will also be involved in clearing _managedProcess.
                    if (this._managedProcess?.process?.completion) {
                      this.out.infoNoWaiting(`_shutdownServer: Waiting for managed process completion.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                      await this._managedProcess.process.completion;
                      this.out.infoNoWaiting(`_shutdownServer: Managed process completion resolved.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                    } else {
                       this.out.infoNoWaiting(`_shutdownServer: Signal sent to managed process. No completion promise to await or already handled.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'));
                    }
                  } catch (e) {
                    this.out.errorNoWaiting(`_shutdownServer: Error requesting signal stop for managed process.`, pidInfo, new Val(shutdownContext, ValType.NOTE, 'context'), new ValError(e));
                    // Even if signal fails, the state machine will proceed to disconnect/error state.
                  }
                } else {
                  this.out.infoNoWaiting(`_shutdownServer: Managed process (PID: ${this._managedProcess.pid}) already stopped before signal attempt. Context: ${shutdownContext}`);
                }
              } else if (this.wasServerStartedByUs() && !this._managedProcess) {
                // This case implies wasServerStartedByUs might be true due to a previous managed session,
                // but the current _managedProcess is null (e.g. already exited and cleared).
                this.out.warnNoWaiting(`_shutdownServer: Server was marked as started by us, but no current _managedProcess instance found (possibly already exited). Context: ${shutdownContext}`);
              } else {
                this.out.infoNoWaiting(`_shutdownServer: Server not managed by us or no managed process. Process signal step skipped. Context: ${shutdownContext}`);
              }
              // Note: Actual clearing of _managedProcess, _serverClient, _currentPort is handled by subsequent states (DisconnectFromServerState, ErrorState)
              // or by _handleManagedProcessExitEvent. This method focuses on *initiating* the stop.
            }
            ```

2.  **File: `ThorgServerLifecycleManagerInternalContext.ts`**
    *   **Action:** Update the interface definition to reflect the renamed method.
        *   Change: `_stopManagedProcessLogic(operationContext: string): Promise<void>;`
        *   To: `_shutdownServer(shutdownContext: string): Promise<void>;`

3.  **Update All Callers of the Renamed Method:**
    *   **File: `ThorgServerLifecycleManager/impl/states/ErrorState.ts`**
        *   In `onEnter`: change `context._stopManagedProcessLogic('error_state_cleanup')` to `await context._shutdownServer('error_state_cleanup');`.
        *   In `initiateManagedServerShutdown`: change `context._stopManagedProcessLogic('error_state_managed_shutdown_request')` to `await context._shutdownServer('error_state_managed_shutdown_request');`.
    *   **File: `ThorgServerLifecycleManager/impl/states/StartingState.ts`**
        *   In `_startNewServerInstanceLogic` (within the `portFile.exists()` loop, error path for port file timeout): change `await context._stopManagedProcessLogic('port_file_timeout')` to `await context._shutdownServer('port_file_timeout');`.
        *   In `initiateManagedServerShutdown`: change `await context._stopManagedProcessLogic('abort_startup_for_managed_shutdown')` to `await context._shutdownServer('abort_startup_for_managed_shutdown');`.
        *   In `processExternalServerDisconnect`: change `await context._stopManagedProcessLogic('abort_startup_for_external_disconnect_request')` to `await context._shutdownServer('abort_startup_for_external_disconnect_request');`.
    *   **File: `ThorgServerLifecycleManager/impl/states/ShutdownServerState.ts`**
        *   In `onEnter` (this will be further refined in Step 4): Temporarily, ensure the call is updated: `await context._shutdownServer('entering_shutdown_server_state');`.

**Phase 2: Adapt `ShutdownServerState` and Manager's Public Methods**

4.  **File: `ThorgServerLifecycleManager/impl/states/ShutdownServerState.ts`**
    *   **Action:** Modify the `onEnter` method to be the primary orchestrator of the shutdown sequence using the new `context._shutdownServer` method.
        *   The `onEnter` method will call `context._shutdownServer()` and then transition to `DisconnectFromServerState` for cleanup, or `ErrorState` if `_shutdownServer` itself throws a critical error.
        *   **Revised `onEnter` implementation:**
            ```typescript
            import { ThorgServerClient, Val, ValError, ValType } from 'thorg-core-shared-ts';
            import { ILifecycleState, ServerStatus } from './ILifecycleState';
            import { ThorgServerLifecycleManagerInternalContext } from './ThorgServerLifecycleManagerInternalContext';
            import { DisconnectFromServerState } from './DisconnectFromServerState';
            import { ErrorState } from './ErrorState';

            export class ShutdownServerState implements ILifecycleState {
              async onEnter(context: ThorgServerLifecycleManagerInternalContext): Promise<void> {
                context.out.infoNoWaiting('Entering ShutdownServerState - initiating comprehensive server shutdown sequence.');

                try {
                  // The _shutdownServer method now handles:
                  // 1. HTTP shutdown attempt (if client exists).
                  // 2. Signal to managed process (if applicable and still running).
                  // 3. Waiting for managed process completion (if applicable).
                  await context._shutdownServer('entering_shutdown_server_state');
            
                  // After shutdown attempts are made, always transition to DisconnectFromServerState 
                  // to clean up client-side resources (client, port) and ensure managedProcess is null.
                  await context._setState(new DisconnectFromServerState());
                } catch (error) {
                  context.out.error('ShutdownServerState: Error during server shutdown orchestration.', new ValError(error));
                  // If _shutdownServer itself throws, or there's an issue transitioning, go to ErrorState.
                  // ErrorState will attempt its own cleanup of managed processes if any are still tracked.
                  await context._setState(new ErrorState());
                }
              }

              // ensureServerReady should indicate server cannot be made ready during shutdown
              async ensureServerReady(context: ThorgServerLifecycleManagerInternalContext): Promise<ThorgServerClient> {
                context.out.warnNoWaiting('ShutdownServerState: ensureServerReady called during shutdown. Server cannot be made ready.');
                throw new Error('Cannot ensure server ready while shutting down server.');
              }

              // initiateManagedServerShutdown is a no-op if already in this state
              async initiateManagedServerShutdown(context: ThorgServerLifecycleManagerInternalContext): Promise<void> {
                context.out.infoNoWaiting('ShutdownServerState: initiateManagedServerShutdown called. Server shutdown already in progress.');
              }

              // processExternalServerDisconnect is generally not expected here, as this state handles full shutdown
              async processExternalServerDisconnect(context: ThorgServerLifecycleManagerInternalContext, attemptHttpSignal: boolean): Promise<void> {
                context.out.warnNoWaiting('ShutdownServerState: processExternalServerDisconnect called unexpectedly. Managed shutdown sequence continues. Transitioning to DisconnectFromServerState.');
                // If somehow called, ensure cleanup path is taken.
                await context._setState(new DisconnectFromServerState());
              }

              getClient(context: ThorgServerLifecycleManagerInternalContext): ThorgServerClient | null {
                return null; // Server is being shut down
              }

              isServerReady(context: ThorgServerLifecycleManagerInternalContext): boolean {
                return false; // Server is not ready
              }

              getStatus(): ServerStatus {
                return 'shutting_down_server';
              }
            }
            ```

5.  **File: `ThorgServerLifecycleManagerImpl.ts`**
    *   **Action:** Modify the `shutdownServerRegardlessOfWhoStartedIt()` method.
        *   This method should now transition to `ShutdownServerState` if the server is in a state where shutdown is meaningful. `ShutdownServerState` will then use `_shutdownServer` to handle the specifics for managed or external servers.
        *   This simplifies the manager method by delegating the detailed shutdown logic to the state machine.
        *   **Revised `shutdownServerRegardlessOfWhoStartedIt` implementation:**
            ```typescript
            public async shutdownServerRegardlessOfWhoStartedIt(): Promise<void> {
                this.out.infoNoWaiting('Context: shutdownServerRegardlessOfWhoStartedIt called',
                  new Val(this.currentState.getStatus(), ValType.SERVER_STATE_MACHINE_STATE_STATUS, 'currentState'),
                  new Val(this.wasServerStartedByUs(), ValType.BOOLEAN, 'wasServerStartedByUs')
                );

                const currentStatus = this.currentState.getStatus();
                
                // Check if shutdown is applicable or already in progress
                if (currentStatus === 'idle' || 
                    currentStatus === 'stopped' || 
                    currentStatus === 'shutting_down_server' || 
                    currentStatus === 'disconnecting_from_server' ||
                    currentStatus === 'choosing_shutdown_path' // Already in a shutdown decision process
                   ) {
                    this.out.infoNoWaiting(`shutdownServerRegardlessOfWhoStartedIt: Server is currently ${currentStatus}. No new shutdown action will be initiated from here.`);
                    // If already shutting down or disconnected, let the current process complete.
                    // If idle or stopped, there's nothing to shut down.
                    return;
                }

                // For any other relevant state (e.g., 'ready', 'starting', 'connecting', 'error'),
                // transition to ShutdownServerState. ShutdownServerState will then orchestrate
                // the comprehensive shutdown (HTTP first, then signal if managed).
                this.out.infoNoWaiting(`shutdownServerRegardlessOfWhoStartedIt: Current status is ${currentStatus}. Transitioning to ShutdownServerState to perform comprehensive shutdown.`);
                await this._setState(new ShutdownServerState());
            }
            ```
    *   **Action:** Review `shutdownServerIfWeStartedIt()` method.
        *   This method's current logic (transitioning to `ChooseShutdownPathState`, which then decides between `ShutdownServerState` for managed processes or `DisconnectFromServerState` for external ones) remains correct and aligns with its specific semantics. `ShutdownServerState` will correctly use the new `_shutdownServer` logic for managed processes. No changes are required for this method's top-level logic.

**Phase 3: Testing and Verification**

6.  **File: `ThorgServerLifecycleManagerImpl.test.ts`**
    *   **Update Existing Tests:**
        *   Any tests that previously mocked or verified calls to `_stopManagedProcessLogic` must be updated to target `_shutdownServer`.
        *   Ensure mock setups for `mockServerClient.shutdownServer()` and `mockServerProcess.requestToStop()` are accurate for the new logic flow within `_shutdownServer`.
    *   **Enhance/Add Test Cases for `shutdownServerRegardlessOfWhoStartedIt()`:**
        *   **Scenario 1: Externally started server, running.**
            *   Call `shutdownServerRegardlessOfWhoStartedIt()`.
            *   Verify: Manager transitions to `ShutdownServerState`. `_shutdownServer` is called. `mockServerClient.shutdownServer()` is invoked. `mockServerProcess.requestToStop()` is *not* invoked. State eventually becomes `stopped`. `_serverClient` becomes `null`.
        *   **Scenario 2: Managed server, running.**
            *   Call `shutdownServerRegardlessOfWhoStartedIt()`.
            *   Verify: Manager transitions to `ShutdownServerState`. `_shutdownServer` is called. `mockServerClient.shutdownServer()` is invoked. `mockServerProcess.requestToStop()` *is* invoked. State eventually becomes `stopped`. `_serverClient` and `_managedProcess` become `null`.
        *   **Scenario 3: Externally started server, HTTP shutdown fails.**
            *   Mock `mockServerClient.shutdownServer()` to throw an error.
            *   Call `shutdownServerRegardlessOfWhoStartedIt()`.
            *   Verify: `mockServerClient.shutdownServer()` is called. `mockServerProcess.requestToStop()` is *not* called. State eventually becomes `stopped`.
        *   **Scenario 4: Managed server, HTTP shutdown fails.**
            *   Mock `mockServerClient.shutdownServer()` to throw an error.
            *   Call `shutdownServerRegardlessOfWhoStartedIt()`.
            *   Verify: `mockServerClient.shutdownServer()` is called. `mockServerProcess.requestToStop()` *is* called. State eventually becomes `stopped`.
        *   **Scenario 5: No server client (e.g., server crashed before client connection).**
            *   Set `lifecycleManager._serverClient = null;` (for testing internal state). If it's a managed process, `lifecycleManager._managedProcess` should be set.
            *   Call `shutdownServerRegardlessOfWhoStartedIt()`.
            *   Verify: `mockServerClient.shutdownServer()` is *not* called. If managed, `mockServerProcess.requestToStop()` *is* called.
    *   **Review Tests for `shutdownServerIfWeStartedIt()`:**
        *   Confirm that for externally started servers, only disconnection occurs (no HTTP or process signal attempts from this path).
        *   Confirm that for managed servers, the full `_shutdownServer` sequence (HTTP then signal) is triggered via `ShutdownServerState`.
    *   **Verify Behavior of `ErrorState` and `StartingState` calls to `_shutdownServer`:**
        *   Ensure that when these states call `_shutdownServer` (previously `_stopManagedProcessLogic`), the expected HTTP attempt (if a client exists) and subsequent signal (if managed and running) occur correctly.

7.  **Manual Verification (If Feasible):**
    *   If a local Thorg server setup allows, manually test the shutdown scenarios:
        *   Starting a server and shutting it down via `shutdownServerRegardlessOfWhoStartedIt`.
        *   Connecting to an externally running server (if possible to simulate) and shutting it down.
        *   Observing logs for correct shutdown sequence.

---

This plan systematically addresses the requirements by centralizing the shutdown logic, making `ShutdownServerState` the key state for all comprehensive shutdowns, and ensuring the correct sequence of operations (HTTP first, then signal for managed processes). The renaming improves clarity, and the test plan aims to ensure robustness.
