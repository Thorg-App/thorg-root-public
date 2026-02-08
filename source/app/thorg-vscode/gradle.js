#!/usr/bin/env node

/**
 * Cross-platform gradle wrapper script.
 *
 * Detects the operating system and runs the appropriate gradlew script:
 * - Windows: gradlew.bat
 * - Unix-like (Linux, macOS): ./gradlew
 *
 * All command-line arguments are passed through to gradle.
 *
 * Usage via npm scripts:
 *   npm run gradle -- <task> [options]
 *
 * The `--` is required when passing flags (e.g., --info, --debug) to gradle,
 * otherwise npm interprets them as its own flags. For consistency, always use
 * `--` even for simple task names like `verify`.
 */

const { execSync } = require('child_process');
const process = require('process');

const isWindows = process.platform === 'win32';
const gradleCommand = isWindows ? 'gradlew.bat' : './gradlew';

// Get all arguments passed to this script (excluding node and script path)
const args = process.argv.slice(2);

// Build the full command with arguments
const fullCommand = args.length > 0
  ? `${gradleCommand} ${args.join(' ')}`
  : gradleCommand;

try {
  execSync(fullCommand, {
    stdio: 'inherit',
    cwd: __dirname
  });
} catch (error) {
  // execSync throws if the command exits with non-zero status
  // The error is already printed to stderr via stdio: 'inherit'
  process.exit(error.status || 1);
}
