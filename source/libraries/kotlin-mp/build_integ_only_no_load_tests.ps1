#!/usr/bin/env pwsh

$env:ASGARD_RUN_INTEG_TESTS = "true"

./gradlew build --parallel