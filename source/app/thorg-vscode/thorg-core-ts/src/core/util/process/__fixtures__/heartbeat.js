// emit a heartbeat every 100 ms
let count = 0;
const iv = setInterval(() => {
  process.stdout.write(`heartbeat#${++count}\n`, () => {});
}, 100);

process.on('SIGTERM', () => {
  clearInterval(iv);

  // use write callback to ensure the line is flushed
  process.stdout.write('got-sigterm\n', () => {
    setTimeout(() => process.exit(0), 10);
  });
});

// never exit on its own
setTimeout(() => {}, 30_000);
