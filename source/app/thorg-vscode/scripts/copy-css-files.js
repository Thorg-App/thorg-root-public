#!/usr/bin/env node

/**
 * Copies CSS files from source directories to their corresponding location
 * in the dist directory for TypeScript library builds.
 *
 * Justification:
 * The TypeScript compiler (tsc) transpiles .ts and .tsx files but does not
 * handle non-code assets like .css files. React components import their CSS
 * modules using relative paths, so the CSS files must be available in the
 * dist directory at the same relative locations.
 *
 * Usage:
 *   node scripts/copy-css-files.js                     # Copy all libraries
 *   node scripts/copy-css-files.js --target=thorg-presentation
 *   node scripts/copy-css-files.js --target=thorg-react-flow
 */
const fs = require('fs');
const path = require('path');
const glob = require('glob');

// Configuration for all libraries that need CSS copying
const COPY_CONFIGS = [
  {
    name: 'thorg-presentation',
    src: path.resolve(__dirname, '../thorg-presentation/src'),
    dist: path.resolve(__dirname, '../thorg-presentation/dist'),
  },
  {
    name: 'thorg-react-flow',
    src: path.resolve(__dirname, '../libs/ui/thorg-react-flow/src'),
    dist: path.resolve(__dirname, '../libs/ui/thorg-react-flow/dist'),
  },
];

/**
 * Ensures a directory exists, creating it recursively if needed.
 */
function ensureDirectoryExists(dirPath) {
  if (!fs.existsSync(dirPath)) {
    fs.mkdirSync(dirPath, { recursive: true });
  }
}

/**
 * Copies all CSS files from srcDir to distDir, preserving directory structure.
 * Returns the number of files copied.
 */
function copyCssFilesForLibrary(name, srcDir, distDir) {
  console.log(`Copying CSS files for ${name}...`);

  // Find all CSS files in the src directory
  const cssFiles = glob.sync('**/*.css', { cwd: srcDir });

  let copiedCount = 0;

  cssFiles.forEach((filePath) => {
    const sourcePath = path.join(srcDir, filePath);
    const targetPath = path.join(distDir, filePath);
    const targetDir = path.dirname(targetPath);

    // Ensure the target directory exists
    ensureDirectoryExists(targetDir);

    // Copy the file
    fs.copyFileSync(sourcePath, targetPath);
    copiedCount++;

    console.log(`  Copied: ${filePath}`);
  });

  console.log(`  Total: ${copiedCount} CSS files copied for ${name}.`);
  return copiedCount;
}

/**
 * Parses command line arguments to extract --target value.
 * Returns null if no target specified (meaning process all).
 */
function parseTargetArg() {
  const targetArg = process.argv.find((arg) => arg.startsWith('--target='));
  if (targetArg) {
    return targetArg.split('=')[1];
  }
  return null;
}

// Main execution
try {
  const targetName = parseTargetArg();
  let configsToProcess = COPY_CONFIGS;

  if (targetName) {
    const targetConfig = COPY_CONFIGS.find((c) => c.name === targetName);
    if (!targetConfig) {
      console.error(`Error: Unknown target '${targetName}'.`);
      console.error(`Available targets: ${COPY_CONFIGS.map((c) => c.name).join(', ')}`);
      process.exit(1);
    }
    configsToProcess = [targetConfig];
  }

  let totalCopied = 0;
  for (const config of configsToProcess) {
    totalCopied += copyCssFilesForLibrary(config.name, config.src, config.dist);
  }

  console.log(`CSS file copying completed successfully. Total files: ${totalCopied}`);
} catch (error) {
  console.error('Error copying CSS files:', error);
  process.exit(1);
}
