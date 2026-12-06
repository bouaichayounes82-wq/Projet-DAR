#!/bin/bash
# Lance le serveur EscapeNet (broker JMS + RMI + chat TCP).
# Pour jouer en reseau : RMI_HOST=<IP du Mac> ./run-server.sh
cd "$(dirname "$0")"
[ -f target/escapenet.jar ] || mvn -q -DskipTests package
exec java -Xmx256m -Dfile.encoding=UTF-8 -cp target/escapenet.jar escapenet.server.ServerMain
