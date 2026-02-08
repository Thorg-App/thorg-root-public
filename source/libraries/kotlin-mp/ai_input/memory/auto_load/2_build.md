### Build Commands

Build the entire project:

```bash
./gradlew buildLibs
```

Build specific module (for JVM only preferred for faster iteration)

```bash
./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
```

Clean and compile:

```bash
./gradlew clean
./gradlew compile
```
