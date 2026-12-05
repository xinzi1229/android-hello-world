#!/bin/sh

# Gradle start up script for POSIX generated for minimal wrappers
exec java -jar "$(dirname "$0")/gradle/wrapper/gradle-wrapper.jar" "$@" 2>/dev/null || \
  gradle "$@"
