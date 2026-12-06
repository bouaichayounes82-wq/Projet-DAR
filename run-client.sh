#!/bin/bash
# Lance un client.  Sans argument : fenetre de connexion.
# Avec arguments    : ./run-client.sh localhost Alpha Sam   (serveur, equipe, pseudo)
cd "$(dirname "$0")"
[ -f target/escapenet.jar ] || mvn -q -DskipTests package
exec java -Xmx128m -Dfile.encoding=UTF-8 -cp target/escapenet.jar escapenet.client.ClientMain "$@"
