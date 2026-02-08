import net from 'net';

export class NetworkUtil {
  /**
   * Checks if a port is reachable on localhost by attempting a TCP connection.
   */
  public static async isLocalhostPortReachable(port: number, timeoutMillis = 200): Promise<boolean> {
    return new Promise<boolean>((resolve) => {
      const socket = new net.Socket();

      const onError = () => {
        socket.destroy();
        resolve(false);
      };

      socket.setTimeout(timeoutMillis);
      socket.once('error', onError);
      socket.once('timeout', onError);

      socket.connect(port, 'localhost', () => {
        socket.end();
        resolve(true);
      });
    });
  }
}
