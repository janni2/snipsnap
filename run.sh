#! /bin/sh
# starts the server from the distribution directory (target/dist after "mvn package")
cd "$(dirname "$0")" || exit 1
JAVA=${JAVA_HOME:+$JAVA_HOME/bin/}java
if [ "$1" = "-admin" ]; then
  shift
  exec "$JAVA" -cp "lib/*" org.snipsnap.server.AdminClient "$@"
fi
exec "$JAVA" --enable-native-access=ALL-UNNAMED -Djava.awt.headless=true -Xmx512m $JAVA_OPTS -cp "lib/*" org.snipsnap.server.AppServer "$@"
