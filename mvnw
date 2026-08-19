#!/bin/sh
# ----------------------------------------------------------------------------
# Apache Maven Wrapper startup batch script, version 3.2.0
# ----------------------------------------------------------------------------

# Find the project base dir, i.e. the dir that contains the folder ".mvn".
# Falls back to current working directory if not found.

if [ -z "$MAVEN_PROJECT_BASEDIR" ]; then
  MAVEN_PROJECT_BASEDIR="$(pwd)"
fi

WRAPPER_JAR="$MAVEN_PROJECT_BASEDIR/.mvn/wrapper/maven-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "Error: Could not find $WRAPPER_JAR"
  exit 1
fi

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVACMD="$JAVA_HOME/bin/java"
else
  JAVACMD="java"
fi

exec "$JAVACMD" -jar "$WRAPPER_JAR" "$@"
