# Guide d'installation (Mac) et configuration d'IntelliJ

> Je n'ai pas accès à votre IntelliJ : voici les étapes exactes à faire vous-mêmes (≈ 10 minutes).

## 1. Installer les outils (une seule fois)

Ouvrez le **Terminal** (Cmd + Espace, tapez « Terminal »).

```bash
# Homebrew (si absent) : https://brew.sh
brew install --cask temurin@17     # JDK 17 (puce Apple ou Intel : le bon est choisi automatiquement)
brew install maven git
java -version                      # doit afficher 17 (ou 8/11/21 : tout JDK >= 8 convient)
mvn -v
```

Alternative sans Homebrew : télécharger Temurin sur adoptium.net.

## 2. Récupérer le projet

Soit vous copiez le dossier `escapenet` reçu, soit après dépôt sur GitHub :

```bash
git clone https://github.com/<votre-compte>/escapenet.git
cd escapenet
mvn -DskipTests package     # doit finir par BUILD SUCCESS
```

## 3. Configurer IntelliJ IDEA (Community suffit)

1. **File > Open…** puis choisissez le fichier **`pom.xml`** du projet (pas le dossier) > *Open as Project*.
2. IntelliJ importe Maven tout seul (barre de progression en bas). Attendez la fin.
3. **File > Project Structure > Project** : *SDK* = votre JDK (17 par ex.), *Language level* = **8**. Si le SDK est vide : *Add SDK > Download JDK > Temurin 17*.
4. Créez deux configurations d'exécution (**Run > Edit Configurations… > + > Application**) :

| Nom | Main class | Program arguments | VM options |
|---|---|---|---|
| `Serveur` | `escapenet.server.ServerMain` | *(vide)* | `-Xmx256m` |
| `Client Alice` | `escapenet.client.ClientMain` | `localhost Alpha Alice` | `-Xmx128m` |
| `Client Bob` | `escapenet.client.ClientMain` | `localhost Alpha Bob` | `-Xmx128m` |
| `Client Chloe` | `escapenet.client.ClientMain` | `localhost Alpha Chloe` | `-Xmx128m` |

   Pour chaque client, cochez **Allow multiple instances** si vous voulez lancer plusieurs fois la même configuration.
5. Lancez **Serveur** (triangle vert) : la console doit afficher `serveur prêt`. Puis lancez les 3 clients.
6. Les tests : clic droit sur `src/test/java` > *Run Tests*.

## 4. Problèmes fréquents

| Symptôme | Cause / solution |
|---|---|
| `Address already in use` | Un ancien serveur tourne encore : `pkill -f ServerMain` |
| Le client affiche « Impossible de joindre le serveur » | Lancez d'abord le serveur ; vérifiez `localhost` |
| `release version 8 not supported` | JDK trop ancien : installez JDK 11/17/21 |
| `Equipe complète` | 3 joueurs maximum par équipe : changez le nom d'équipe |
| En réseau, le client se bloque | Lancez le serveur avec `RMI_HOST=<IP du serveur>` et ouvrez les ports 1099, 5050, 61616 |
| Pas d'internet | Normal : la salle finale utilise une question locale |
| Mac lent | Fermez Chrome ; chaque client n'utilise que `-Xmx128m` |

## 5. Mémoire (Mac 8 Go)

Le serveur est limité à 256 Mo (`-Xmx256m`) et chaque client à 128 Mo. Aucun GPU n'est utilisé.

## 6. Rouvrir le NOUVEAU projet dans IntelliJ (mise à jour de l'interface)

Vous avez déjà l'ancienne version ouverte ? Voici la méthode la plus sûre :

1. **Fermez le projet** dans IntelliJ : *File > Close Project*.
2. Dans le Finder, **renommez l'ancien dossier** `escapenet` en `escapenet_ancien` (ou supprimez-le).
3. Dézippez `EscapeNet_projet.zip` : vous obtenez un nouveau dossier `escapenet`. Placez-le au même endroit (par ex. `Téléchargements`).
4. Dans IntelliJ : *File > Open…* puis choisissez le **`pom.xml`** du nouveau dossier > *Open as Project* > **Trust Project**.
5. Attendez le chargement Maven. Si IntelliJ affiche « Maven projects need to be imported », cliquez **Load Maven Project**.
6. Panneau **Maven** (à droite) > icône **Reload All Maven Projects** (flèches circulaires) : cela télécharge les 2 nouvelles polices (Inter et JetBrains Mono).
7. **Lifecycle > clean**, puis **Lifecycle > package** : attendez `BUILD SUCCESS`.
8. Dans le **Terminal** d'IntelliJ :
   ```bash
   chmod +x run-server.sh run-client.sh
   ./run-server.sh
   ```
   puis un nouvel onglet par joueur : `./run-client.sh localhost Alpha Alice` (idem Bob, Chloe).

Si quelque chose se comporte bizarrement : *File > Invalidate Caches… > Invalidate and Restart*, puis refaites l'étape 7.

> Le port du chat est maintenant **5050** (le 5000 est réservé par macOS) : vous n'avez plus à modifier `Config.java`.

## 7. Régler la taille de la fenêtre de jeu (optionnel)

La fenêtre s'adapte à l'écran. Pour forcer une taille (démo, vidéo) : `-Descapenet.winW=1344 -Descapenet.winH=720`
(ajoutez ces options dans *VM options* d'une configuration IntelliJ, ou après `java` en ligne de commande).
