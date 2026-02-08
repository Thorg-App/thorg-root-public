## Essential Commands

### Building

```bash
# Builds thorg-server and copies JAR for thorg-vscode access.
# Necessary when making changes both on server and on client.  
./copy_thorg_server_to_vsc.sh

# 🔨 PRIOR DEEMING TASK DONE: ALWAYS run ./compile.sh 🔨
./compile.sh # Compile thorg-vscode accounts for kotlin js libraries.

# Compile specific layers
npm run compile:core
npm run compile:presentation
```

### Testing

```bash
# Sanity check (~5s if artifacts present, longer if rebuilding)
# Self-heals missing artifacts (KotlinJS libs, server JAR, DevCli JAR) then runs basic tests
./sanity_check.sh  # or on Windows: .\sanity_check.ps1

# Run all tests
npm run test

# Run VSCode-specific tests
npm run test:vscode

# Run core library tests
npm run test:core

# Run a single test file with vitest (thorg-core-shared-ts, thorg-core-ts, thorg-presentation)
./single_vitest.sh <xxx.test.ts>
```

- For each change perform sufficient testing.


### Storybook (for UI components)

```bash
# Build static Storybook
npm run build-storybook
```

### Extension Development

```bash
# Build and package extension (.vsix file)
./build.sh

# Run the extension in VSCode (ask user to test it when doing this)
./run.sh
```

### package.json command
`package.json` is partially modified by commands rather than directly see:
- [UpdatePackageCommandsCommand (modifies: package.json/contributes.commands)](thorg://notes/6qja7yh5q3xjw4ro4sclar8)
- [UpdatePackageJsonConfigurationCommand (modifies: package.json/contributes.configuration)](thorg://notes/ojjxyrvia40bsqnb5c4jfbd)
