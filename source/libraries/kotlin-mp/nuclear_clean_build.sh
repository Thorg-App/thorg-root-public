#!/usr/bin/env bash

main() {
  cli.ask_yes_or_no "☢️ Are you sure you want to run ${color_red:?}NUCLEAR CLEAN?${color_reset:?} (this will knock out caches and require redownload)☢️"  || {
    echo "NO-OP: did not run."
    return 1
  }
  cli.ask_yes_or_no "☢️ Just double checking that you didn't just press Y by accident. Still sure of ${color_red:?}NUCLEAR CLEAN?${color_reset:?} ☢️" || {
    echo "NO-OP: did not run."
    return 1
  }

  cli.ask_yes_no "Are you ok with gradle 8.12 install?" || {
    echo "NO-OP edit the script."
    return 1
  }

  # Change directory to kol
  eai2 cd ${THORG_KOTLIN_MP_ROOT:?}

  # 1. Stop everything
  eai2 ./gradlew --stop
  ea2 killall -9 java
  ea2 pkill -9 -f kotlin
  ea2 pkill -9 -f gradle

  # 2. Delete EVERYTHING cache-related
  eai2 rm -rf .idea/
  eai2 rm -rf ~/.gradle/caches/
  eai2 rm -rf ~/.gradle/daemon/
  eai2 rm -rf ~/.gradle/kotlin-profile/
  eai2 rm -rf ~/.gradle/wrapper/
  eai2 rm -rf ~/.kotlin/
  eai2 rm -rf ~/.m2
  eai2 rm -rf .gradle/
  eai2 rm -rf build/
  eai2 rm -rf */build/
  eai2 rm -rf **/build/

  # 3. Re-download Gradle wrapper
  eai2 ./gradlew wrapper --gradle-version 8.12

  # 4. Build with COMPLETELY clean slate, no daemon
  eai2 ./gradlew :compile --no-daemon --refresh-dependencies --rerun-tasks
}

main "${@}" || exit 1
