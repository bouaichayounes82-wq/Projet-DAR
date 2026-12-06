# EscapeNet — jeu d'évasion coopératif distribué

Mini-projet **Développement d'applications réparties** (LSI 3, Faculté des Sciences de Sfax, 2026-2027).

> 3 joueurs sont enfermés dans une salle virtuelle. Un chronomètre tourne. **Chaque joueur ne voit qu'une partie des indices** :
> ils doivent se parler pour recouper leurs informations, résoudre 4 salles et s'échapper avant la fin du temps.

![Écran de jeu](docs/images/ui-jeu.png)

| Connexion | Victoire |
|---|---|
| ![Connexion](docs/images/ui-connexion.png) | ![Victoire](docs/images/ui-victoire.png) |

## Technologies utilisées

| Technologie | Rôle dans le jeu | Fichiers |
|---|---|---|
| **Socket TCP** | Chat d'équipe en temps réel + chronomètre partagé (message `TICK` chaque seconde) | `ChatServer`, `ChatClient` |
| **RMI** | Logique du jeu côté serveur : rejoindre, lire ses indices, valider une réponse, demander un indice | `GameService`, `GameServiceImpl` |
| **JMS** (Topic) | Diffusion des événements de l'équipe : joueur arrivé, énigme résolue, indice utilisé, victoire, défaite | `EventPublisher`, `EventSubscriber` |
| **JNDI** | Recherche de la `ConnectionFactory` et du Topic JMS **par leur nom** (le code ne connaît pas le broker) | `JndiHelper` |
| **API externe** | Question de la salle finale tirée de [Open Trivia DB](https://opentdb.com) (repli local si pas d'internet) | `TriviaApi` |
| **Docker** | Le serveur (broker JMS inclus) tourne dans un seul conteneur léger | `Dockerfile`, `docker-compose.yml` |

![Architecture](docs/images/architecture.png)

## Interface (Swing + FlatLaf)

Thème sombre « néon », entièrement dessiné en Java2D (aucune image externe) :

- **Voyants RMI / TCP / JMS / JNDI** qui s'allument à chaque message : on voit quelle technologie travaille en direct.
- **Chronomètre circulaire** qui change de couleur et pulse sous 60 s ; **progression des salles** avec coches.
- **Chat en bulles** colorées par joueur, **fil d'événements JMS** avec icônes, **notifications** animées.
- Effets : indice « machine à écrire », tremblement + lueur rouge sur une mauvaise réponse, **confettis** à la victoire.

## Prérequis

- **JDK 8 ou plus** (testé avec JDK 21 ; l'IDE IntelliJ embarque son propre Maven)
- **Maven 3.6+** (`brew install maven` sur Mac) — ou le Maven intégré à IntelliJ
- Aucun GPU, aucun service à installer : le broker JMS est **embarqué** dans le serveur.

## Lancer le jeu

```bash
# 1) Compiler (télécharge les dépendances la première fois)
mvn -DskipTests package

# 2) Terminal 1 : le serveur
./run-server.sh

# 3) Terminaux 2, 3, 4 : les trois joueurs (un par terminal)
./run-client.sh localhost Alpha Alice
./run-client.sh localhost Alpha Bob
./run-client.sh localhost Alpha Chloe
```

Sans arguments, `./run-client.sh` ouvre l'écran de connexion (serveur, équipe, pseudo).
La partie démarre automatiquement quand l'équipe compte **3 joueurs**.

Sous Windows (sans les scripts) :

```bash
java -cp target/escapenet.jar escapenet.server.ServerMain
java -cp target/escapenet.jar escapenet.client.ClientMain localhost Alpha Alice
```

> **Mac :** le port 5000 est déjà pris par macOS (Récepteur AirPlay). Le chat utilise donc le port **5050**.

## Règles du jeu

1. Chaque joueur voit le même **énoncé** mais des **indices secrets différents**.
2. Utilisez le **chat** pour partager vos indices, puis tapez la réponse et cliquez **Valider**.
3. **Indice** : coûte **30 secondes** (une seule fois par énigme).
4. 4 salles : 3 énigmes à indices répartis + 1 quiz final (question issue de l'API).
5. Victoire si les 4 salles sont résolues avant la fin des **8 minutes**. Un classement s'affiche.

Réponses de la démo (pour tester) : salle 1 = `4826`, salle 2 = `reseau`, salle 3 = `1024`, salle finale = numéro de la bonne option.

## Structure du projet

```
escapenet/
├── pom.xml                         Maven (Java 8, ActiveMQ, FlatLaf + polices Inter / JetBrains Mono)
├── run-server.sh / run-client.sh   scripts de lancement (Mac/Linux)
├── Dockerfile, docker-compose.yml  conteneur du serveur
├── src/main/java/escapenet/
│   ├── common/   GameService (RMI), TeamView, ActionResult, JndiHelper, Config
│   ├── server/   ServerMain, GameServer, GameServiceImpl, TeamGame, Stage, StageBank,
│   │             ChatServer, EventPublisher, TriviaApi
│   └── client/   ClientMain, GameFrame, ChatClient, EventSubscriber
│       └── ui/   Theme, LoginDialog, Card, GradientButton, TimerRing, Stepper, PlayerStrip,
│                 StatusLeds, ChatView, EventFeed, GlassLayer (toasts + victoire), ShakePanel, Backdrop, Logo
├── src/test/java/escapenet/        tests unitaires + test de bout en bout
├── video/                          sous-titres, voix off et script de la capsule vidéo
└── docs/                           guides, explications, script vidéo
```

Architecture en 3 packages : `common` (contrat partagé), `server`, `client`. La logique du jeu est **entièrement côté serveur** ;
le client n'est qu'une interface. Pour **ajouter une énigme**, ajoutez un `Stage` dans `StageBank.java`.

## Tests

```bash
mvn test                       # tests unitaires (logique du jeu, parseur de l'API)
mvn -Dtest=EndToEndIT test     # test de bout en bout : vrai serveur + 3 joueurs simulés (RMI + TCP + JMS)
```

## Docker (serveur seulement)

```bash
mvn -DskipTests package          # le Dockerfile copie target/escapenet.jar et target/lib
docker compose up --build        # ports 1099 (RMI), 5050 (chat), 61616 (JMS)
./run-client.sh localhost Alpha Alice   # les clients Swing restent sur le Mac
```

Image `eclipse-temurin:17-jre-alpine` (≈ 200 Mo). Testée : le serveur conteneurisé répond en RMI, JMS (via JNDI) et TCP,
pour environ **42 Mo de RAM** au repos. Sur Mac 8 Go, limitez Docker Desktop à 2 Go (ou utilisez OrbStack / Colima).

## Jouer en réseau (plusieurs ordinateurs)

```bash
RMI_HOST=<IP-du-serveur> ./run-server.sh          # sur l'ordinateur serveur
./run-client.sh <IP-du-serveur> Alpha Alice       # sur les autres ordinateurs
```

## Documentation complémentaire

- [`docs/GUIDE_INSTALLATION.md`](docs/GUIDE_INSTALLATION.md) — installation Mac + IntelliJ pas à pas (et comment rouvrir le projet)
- [`docs/EXPLICATIONS.md`](docs/EXPLICATIONS.md) — le code expliqué fichier par fichier + questions d'entretien
- [`docs/SCRIPT_VIDEO.md`](docs/SCRIPT_VIDEO.md) — la capsule vidéo (voix IA) et comment la refaire
- [`docs/CHECKLIST_RENDU.md`](docs/CHECKLIST_RENDU.md) — correspondance avec la grille, plan Git, planning

## Auteurs

Binôme : **[Mohamed Amine AMRI]** (serveur : RMI, JMS, JNDI) et **[Younes BOUAICHA]** (client Swing, chat TCP, Docker) — LSI 3.
