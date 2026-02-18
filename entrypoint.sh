#!/bin/sh
# Build classpath from all JARs in /function/app (avoids glob expansion issues in container)
# Add FDK native lib (fnunixsocket) to java.library.path and LD_LIBRARY_PATH
set -e
CP=$(echo /function/app/*.jar | tr ' ' ':')
case "$(uname -m)" in
  x86_64)  PREF=/function/native/amd64; ALT=/function/native/arm64 ;;
  aarch64) PREF=/function/native/arm64; ALT=/function/native/amd64 ;;
  *)       PREF=/function/native/amd64; ALT=/function/native/arm64 ;;
esac
# Use directory that actually contains libfnunixsocket.so, or fallback to /function/native if extracted flat
if [ -f "$PREF/libfnunixsocket.so" ]; then
  LIB_DIR=$PREF
elif [ -f "$ALT/libfnunixsocket.so" ]; then
  LIB_DIR=$ALT
elif [ -f "/function/native/libfnunixsocket.so" ]; then
  LIB_DIR=/function/native
else
  LIB_DIR=$PREF
fi
export LD_LIBRARY_PATH="$LIB_DIR${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
# Java 24+ (JEP 472): enable native access for unnamed module (suppresses restricted method warnings)
exec java --enable-native-access=ALL-UNNAMED -Djava.library.path="$LIB_DIR" -cp "$CP" com.fnproject.fn.runtime.EntryPoint "$@"
