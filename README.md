# Chat App

Application de chat de bureau réalisée dans le cadre d'un **projet académique**.
Le projet comprend un client graphique JavaFX et un serveur Java qui communiquent
par sockets TCP.

## Fonctionnalités

- Échange de messages texte entre les clients connectés.
- Envoi de fichiers et de médias (images, vidéos et audio).
- Enregistrement et envoi de messages audio.
- Affichage des utilisateurs connectés.
- Intégration facultative de Gemini : envoyez un message commençant par
  `@gemini` pour demander une réponse à l'assistant.

## Technologies

- Java 17
- Maven
- JavaFX 17
- Sockets TCP
- Gemini API (optionnelle)

## Prérequis

- JDK 17 ou version ultérieure.
- Maven 3.8 ou version ultérieure.
- Une clé API Gemini uniquement si vous souhaitez utiliser l'assistant Gemini.

## Compilation

Depuis le dossier racine du projet :

```powershell
mvn clean package
```

## Lancement

Dans votre IDE, lancez d'abord la classe principale du serveur :

```text
serveur/src/main/java/org/example/ServeurMT.java
```

Puis lancez le client :

```text
client/src/main/java/org/example/Client.java
```

Le client se connecte au serveur sur `127.0.0.1`, port `6000`. Pour utiliser
plusieurs clients sur la même machine, lancez le client plusieurs fois.

## Configuration de Gemini (facultative)

À la racine du projet, copiez `.env.example` vers `.env`, puis remplacez la
valeur d'exemple par votre clé API :

```dotenv
GEMINI_API_KEY=votre_cle_api
GEMINI_MODEL=gemini-flash-latest
```

Ne publiez jamais votre fichier `.env` ni votre clé API. Le fichier `.env` est
exclu du dépôt par `.gitignore`.

## Structure

```text
client/   Client JavaFX, interface, audio et connexion réseau
serveur/  Serveur TCP et intégration Gemini
```

## Contexte

Ce logiciel est un projet académique réalisé à des fins d'apprentissage. Il
n'est pas présenté comme un service de chat prêt pour la production.
