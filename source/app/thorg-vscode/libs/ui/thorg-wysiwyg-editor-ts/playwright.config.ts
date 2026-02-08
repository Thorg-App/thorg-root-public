import { defineConfig, devices } from '@playwright/test';
import os from 'os';

/**
 * Calculate worker count based on available CPU cores.
 * Uses cores/3 to balance parallelism vs RAM usage (~200-300MB per Chromium instance).
 * Minimum of 1 worker, capped at 16 to avoid diminishing returns.
 */
function calculateWorkerCount(): number {
  const cpuCount = os.cpus().length;
  const workers = Math.max(1, Math.floor(cpuCount / 3));
  return Math.min(workers, 16); // Cap at 16 to avoid excessive resource usage
}

export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: 0,
  workers: calculateWorkerCount(),
  reporter: 'list',
  use: {
    baseURL: 'http://localhost:5174',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    // Grant clipboard permissions for paste testing
    permissions: ['clipboard-read', 'clipboard-write'],
  },
  projects: [
    {
      name: 'chromium',
      use: { 
        ...devices['Desktop Chrome'],
        // Enable clipboard access in browser context
        contextOptions: {
          permissions: ['clipboard-read', 'clipboard-write'],
        },
      },
    },
  ],
  webServer: {
    // --force: Re-optimizes Vite's dependency pre-bundle on every start.
    // Required because file:-linked CJS packages (@thorg/core-data-only, @asgard/core-shared)
    // don't trigger Vite's cache invalidation when their dist/ is rebuilt.
    command: 'npm run dev -- --port 5174 --force',
    url: 'http://localhost:5174',
    reuseExistingServer: !process.env.CI,
    timeout: 120000,
  },
});
