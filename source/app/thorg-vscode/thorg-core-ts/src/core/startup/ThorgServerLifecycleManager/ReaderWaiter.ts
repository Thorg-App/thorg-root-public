import { ThorgServerProcess } from '../ThorgServerStarter';
import {
  delay,
  Out,
  OutFactory,
  PingResponse,
  ThorgServerClient,
  throttleDiscarding,
  Val,
  ValError,
  ValType,
} from '@thorg/core-shared';
import { LifecycleManagerConstants, ThorgServerLifecycleManagerError } from './impl';

export class ReaderWaiter {
  private readonly out: Out;
  constructor(
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass("WaitServerReadyManager")
  }

  async waitForServerReady(
    managedProcess: ThorgServerProcess | null,
    client: ThorgServerClient,
    operationContext: 'connect_to_existing' | 'start_new_instance'
  ): Promise<void> {
    this.out.infoNoWaiting(
      `waiting_for_server_to_be_ready_for_vsc_on_port:${operationContext}`,
      new Val(client.port, ValType.PORT)
    );

    const startTime = Date.now();
    let lastPingError: Error | unknown = null;

    while (Date.now() - startTime < LifecycleManagerConstants.PING_TIMEOUT_MS) {
      try {
        const pingResponse: PingResponse = await client.ping();
        throttleDiscarding(
          () => {
            this.out.debugNoWaiting(
              'ping_response_received',
              new Val(client.port, ValType.PORT, 'port'),
              new Val(operationContext, ValType.NOTE, 'context'),
              new Val(pingResponse.status, ValType.NOTE, 'status'),
              new Val(pingResponse.isReadyForVSC, ValType.BOOLEAN, 'isReadyForVSC'),
              new Val(pingResponse.achievedStates, ValType.ARR_USER_SPECIFIC, 'achievedStates')
            );
          },
          {
            intervalMs: 500
          }
        )


        // Fail-fast on error status
        // If server reports error status, throw immediately rather than retrying until timeout.
        // This provides better UX by surfacing failures quickly with actionable error messages.
        if (pingResponse.status === 'error') {
          throw new ThorgServerLifecycleManagerError({
            message: 'lifecycle_manager_server_initialization_failed',
            values: [
              new Val(client.port, ValType.PORT, 'port'),
              new Val(operationContext, ValType.NOTE, 'operationContext'),
            ],
          });
        }

        if (pingResponse.isReadyForVSC) {
          this.out.infoNoWaiting(
            'server_is_ready_for_vsc',
            new Val(client.port, ValType.PORT, 'port'),
            new Val(operationContext, ValType.NOTE, 'context')
          );
          return;
        }
        lastPingError = null;
      } catch (error) {
        // Rethrow ThorgServerLifecycleManagerError to fail-fast on initialization errors
        if (error instanceof ThorgServerLifecycleManagerError) {
          throw error;
        }

        lastPingError = error;
        this.out.debugNoWaiting(
          'ping_failed_will_retry',
          new Val(client.port, ValType.PORT, 'port'),
          new Val(operationContext, ValType.NOTE, 'context'),
          new ValError(error)
        );
      }

      if (
        operationContext === 'start_new_instance' &&
        managedProcess &&
        !managedProcess.isProcessRunning()
      ) {
        throw new ThorgServerLifecycleManagerError({
          message: 'lifecycle_manager_managed_process_died_waiting_ready',
          values: [new Val(managedProcess.pid, ValType.PROCESS_ID, 'processId')],
        });
      }

      await delay(LifecycleManagerConstants.PING_RETRY_INTERVAL_MS);
    }

    const errorValues: (Val | ValError)[] = [
      new Val(client.port, ValType.PORT, 'port'),
      new Val(operationContext, ValType.NOTE, 'operationContext'),
      new Val(LifecycleManagerConstants.PING_TIMEOUT_MS, ValType.TIMEOUT_MS, 'pingTimeout'),
    ];

    if (lastPingError && !(lastPingError instanceof Error)) {
      errorValues.push(new Val(lastPingError, ValType.OBJ_USER_SPECIFIC, 'lastPingDetail'));
    }

    throw new ThorgServerLifecycleManagerError({
      message: 'lifecycle_manager_ping_timeout',
      cause: lastPingError instanceof Error ? lastPingError : undefined,
      values: errorValues,
    });
  }

}