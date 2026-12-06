# Serveur EscapeNet dans un conteneur leger (broker JMS embarque : un seul conteneur suffit).
# Etape 1 : mvn -DskipTests package      Etape 2 : docker build -t escapenet-server .
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/escapenet.jar /app/escapenet.jar
COPY target/lib /app/lib

# RMI annonce cette adresse aux clients : "localhost" si les clients tournent sur la meme machine
ENV RMI_HOST=localhost
ENV JAVA_OPTS="-Xmx256m -Dfile.encoding=UTF-8"

# 1099 = RMI, 5050 = chat TCP, 61616 = broker JMS
EXPOSE 1099 5050 61616
CMD ["sh", "-c", "java $JAVA_OPTS -Djava.rmi.server.hostname=$RMI_HOST -cp escapenet.jar escapenet.server.ServerMain"]
