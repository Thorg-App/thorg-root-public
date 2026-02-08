// Custom Chrome launcher with flags for containerized/sandboxed environments.
// Generate unique temp dir instead of /dev/shm (avoids permission issues)
// Use os.tmpdir() for cross-platform compatibility (Windows uses C:\Users\...\Temp, Linux uses /tmp)
const os = require('os');
const path = require('path');
const karmaId = Math.random().toString(36).substring(2);
const userDataDir = path.join(os.tmpdir(), `karma-chrome-${karmaId}`);

config.set({
    // Override browsers to use our custom launcher instead of ChromeHeadless
    // Use ChromeHeadless (not ChromiumHeadless) since Google Chrome is installed, not Chromium
    // ChromeHeadless uses CHROME_BIN env var, ChromiumHeadless uses CHROMIUM_BIN
    browsers: ['ChromeHeadlessNoSandbox'],
    customLaunchers: {
        ChromeHeadlessNoSandbox: {
            base: 'ChromeHeadless',
            flags: [
                '--no-sandbox',
                '--disable-setuid-sandbox',
                '--disable-dev-shm-usage',
                '--headless=new',  // Chrome 112+ new headless mode
                `--user-data-dir=${userDataDir}`
            ]
        }
    }
});