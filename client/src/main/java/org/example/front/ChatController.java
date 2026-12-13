package org.example.front; // Rattache cette classe au package du front JavaFX.

import javafx.application.Platform; // Importe Platform, utilise par ce composant.
import javafx.stage.FileChooser; // Importe FileChooser, utilise par ce composant.
import javafx.stage.Stage; // Importe Stage, utilise par ce composant.
import org.example.client.audio.AudioRecorder; // Importe AudioRecorder, utilise par ce composant.
import org.example.client.network.ChatConnection; // Importe ChatConnection, utilise par ce composant.

import java.io.IOException; // Importe IOException, utilise par ce composant.
import java.nio.file.Path; // Importe Path, utilise par ce composant.
import java.util.concurrent.ExecutorService; // Importe ExecutorService, utilise par ce composant.
import java.util.concurrent.Executors; // Importe Executors, utilise par ce composant.

/**
 * Fait le lien entre la vue JavaFX et les services de connexion et d'audio.
 * Il traite les actions de l'utilisateur et transmet les evenements du serveur
 * a la vue, en renvoyant les mises a jour graphiques sur le thread JavaFX.
 */
final class ChatController { // Declare le composant front et son role dans l application.
    private static final String SERVER_HOST = "127.0.0.1"; // Initialise SERVER_HOST pour conserver une valeur utilisee par l interface.
    private static final int SERVER_PORT = 6000; // Initialise SERVER_PORT pour conserver une valeur utilisee par l interface.

    // Services partages par les actions de l'interface pendant la session.
    private final Stage stage; // Declare stage, utilise par le composant front.
    private final ChatView view; // Declare view, utilise par le composant front.
    private final ChatConnection connection; // Declare connection, utilise par le composant front.
    private final AudioRecorder audioRecorder = new AudioRecorder(); // Initialise audioRecorder pour conserver l enregistreur audio.

    // Les envois potentiellement lents ne bloquent pas le thread JavaFX.
    private final ExecutorService actions = Executors.newSingleThreadExecutor(runnable -> { // Definit newSingleThreadExecutor pour executer cette fonctionnalite du front.
        Thread thread = new Thread(runnable, "chat-actions"); // Cree thread sous forme de Thread pour executer les actions hors du thread JavaFX.
        thread.setDaemon(true); // Execute cette instruction du traitement courant.
        return thread; // Retourne thread a l appelant.
    }); // Execute cette instruction du traitement courant.

    /** Prepare la vue, les ecouteurs reseau et les actions associees aux commandes. */
    ChatController(Stage stage) { // Definit ChatController pour executer cette fonctionnalite du front.
        this.stage = stage; // Met a jour l etat de l instance courante.
        this.view = new ChatView(); // Cree view sous forme de ChatView pour la fonctionnalite en cours.
        this.connection = new ChatConnection(SERVER_HOST, SERVER_PORT, // Cree connection sous forme de ChatConnection pour la fonctionnalite en cours.
                new ChatConnection.Listener() { // Definit Listener pour executer cette fonctionnalite du front.
            @Override // Indique que la methode implemente ou remplace une methode heritee.
            public void onConnected() { // Definit onConnected pour traiter la connexion au serveur.
                Platform.runLater(() -> { // Definit runLater pour executer cette fonctionnalite du front.
                    view.setStatus("Connecté"); // Appelle setStatus pour actualise le statut visible.
                    view.setConnected(true); // Appelle setConnected pour actualise les controles selon la connexion.
                        }); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.

            @Override // Indique que la methode implemente ou remplace une methode heritee.
            public void onDisconnected(String message) { // Definit onDisconnected pour traiter la deconnexion.
                Platform.runLater(() -> { // Definit runLater pour executer cette fonctionnalite du front.
                    view.setStatus(message); // Appelle setStatus pour actualise le statut visible.
                    view.setConnected(false); // Appelle setConnected pour actualise les controles selon la connexion.
                }); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.

            @Override // Indique que la methode implemente ou remplace une methode heritee.
            public void onText(String sender, String text) { // Definit onText pour traiter un message recu.
                Platform.runLater(() -> view.addText(sender, text, false)); // Appelle addText pour ajoute le message texte a la conversation.
            } // Termine le bloc de code en cours.

            @Override // Indique que la methode implemente ou remplace une methode heritee.
            public void onMedia(String sender, String type, String name, Path file) { // Definit onMedia pour traiter un media recu.
                Platform.runLater(() -> view.addMedia(sender, type, name, file, false)); // Appelle addMedia pour ajoute le media a la conversation.
            } // Termine le bloc de code en cours.

            @Override // Indique que la methode implemente ou remplace une methode heritee.
            public void onFile(String sender, String name, Path file) { // Definit onFile pour traiter une piece jointe recue.
                Platform.runLater(() -> view.addFile(sender, name, file, false)); // Appelle addFile pour ajoute le fichier a la conversation.
            } // Termine le bloc de code en cours.

            // =========================================================
            // Mise à jour des utilisateurs connectés
            // =========================================================

            /**
             * Actualise la liste affichée lorsque le serveur annonce un changement.
             *
             * @param users noms des utilisateurs connectés
             */
            @Override // Indique que la methode implemente ou remplace une methode heritee.
            public void onUsers(java.util.List<String> users) { // Definit onUsers pour traiter la liste des utilisateurs.
                Platform.runLater(() -> view.setUsers(users)); // Appelle setUsers pour actualise la liste des utilisateurs.
            } // Termine le bloc de code en cours.
        }); // Execute cette instruction du traitement courant.

        view.onSendText(this::sendText); // Transmet cette mise a jour a la vue du chat.
        view.onChooseMedia(this::chooseMedia); // Transmet cette mise a jour a la vue du chat.
        view.onChooseFile(this::chooseFile); // Transmet cette mise a jour a la vue du chat.
        view.onRecordAudio(this::toggleAudioRecording); // Transmet cette mise a jour a la vue du chat.
        view.onOpenFileError(view::setStatus); // Appelle onOpenFileError pour relie les erreurs d ouverture a la vue.
    } // Termine le bloc de code en cours.

    /** Affiche la fenetre puis demarre la connexion au serveur. */
    void show() { // Definit show pour afficher la fenetre.
        view.show(stage); // Appelle show pour affiche la fenetre et lance la connexion au serveur.
        connection.connect(); // Appelle connect pour demarre la connexion au serveur.
    } // Termine le bloc de code en cours.

    /** Arrete les taches et ferme toutes les ressources de la session. */
    void close() { // Definit close pour liberer les ressources.
        actions.shutdownNow(); // Appelle shutdownNow pour arrete la file d actions asynchrones.
        audioRecorder.cancel(); // Appelle cancel pour annule l enregistrement audio.
        connection.close(); // Appelle close pour libere les ressources de la session.
        view.close(); // Appelle close pour libere les ressources de la session.
    } // Termine le bloc de code en cours.

    /** Envoie le texte saisi et ajoute le message local apres succes. */
    private void sendText() { // Definit sendText pour envoyer un message texte.
        String text = view.takeText(); // Affecte cette valeur a l etat utilise par le front.
        if (text.isBlank()) { // Choisit le traitement a appliquer selon l etat courant.
            return; // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.
        actions.execute(() -> { // Definit execute pour executer cette fonctionnalite du front.
            try { // Encadre une operation susceptible de produire une erreur.
                connection.sendText(text); // Appelle sendText pour transmet le message texte au serveur.
                Platform.runLater(() -> view.addText("Vous", text, true)); // Appelle addText pour ajoute le message texte a la conversation.
            } catch (IOException e) { // Definit catch pour executer cette fonctionnalite du front.
                showError("Échec de l'envoi du message", e); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.
        }); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    /** Ouvre le selecteur de fichiers avec les extensions du media demande. */
    private void chooseMedia(String type) { // Definit chooseMedia pour choisir un media.
        FileChooser chooser = new FileChooser(); // Cree chooser sous forme de FileChooser pour la fonctionnalite en cours.
        chooser.setTitle("Choisir un fichier " + type); // Appelle setTitle pour definit le titre de la fenetre ou du dialogue.
        switch (type) { // Choisit le traitement a appliquer selon l etat courant.
            case "image" -> chooser.getExtensionFilters().add( // Selectionne le traitement correspondant a cette valeur.
                    new FileChooser.ExtensionFilter("Images", // Complete la declaration ou l expression en cours.
                            "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp")); // Execute cette instruction du traitement courant.
            case "video" -> chooser.getExtensionFilters().add( // Selectionne le traitement correspondant a cette valeur.
                    new FileChooser.ExtensionFilter("Vidéos", // Complete la declaration ou l expression en cours.
                            "*.mp4", "*.m4v", "*.flv", "*.fxm")); // Execute cette instruction du traitement courant.
            default -> throw new IllegalArgumentException("Type de média inconnu : " + type); // Selectionne le traitement correspondant a cette valeur.
        } // Termine le bloc de code en cours.
        java.io.File selected = chooser.showOpenDialog(stage); // Affecte cette valeur a l etat utilise par le front.
        if (selected != null) { // Choisit le traitement a appliquer selon l etat courant.
            sendMedia(type, selected.toPath()); // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.

    /** Ouvre le selecteur de fichiers pour choisir une piece jointe. */
    private void chooseFile() { // Definit chooseFile pour choisir une piece jointe.
        FileChooser chooser = new FileChooser(); // Cree chooser sous forme de FileChooser pour la fonctionnalite en cours.
        chooser.setTitle("Choisir un fichier à envoyer"); // Appelle setTitle pour definit le titre de la fenetre ou du dialogue.
        java.io.File selected = chooser.showOpenDialog(stage); // Affecte cette valeur a l etat utilise par le front.
        if (selected != null) { // Choisit le traitement a appliquer selon l etat courant.
            sendFile(selected.toPath()); // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.

    /** Envoie un media depuis le pool d'actions, puis l'affiche localement. */
    private void sendMedia(String type, Path file) { // Definit sendMedia pour envoyer un media.
        actions.execute(() -> { // Definit execute pour executer cette fonctionnalite du front.
            try { // Encadre une operation susceptible de produire une erreur.
                connection.sendMedia(type, file); // Appelle sendMedia pour transmet le media au serveur.
                Platform.runLater(() -> view.addMedia( // Appelle addMedia pour ajoute le media a la conversation.
                        "Vous", type, file.getFileName().toString(), file, true)); // Execute cette instruction du traitement courant.
            } catch (IOException e) { // Definit catch pour executer cette fonctionnalite du front.
                showError("Échec de l'envoi du média", e); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.
        }); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    /** Envoie un fichier quelconque et ajoute sa carte dans la conversation. */
    private void sendFile(Path file) { // Definit sendFile pour envoyer une piece jointe.
        actions.execute(() -> { // Definit execute pour executer cette fonctionnalite du front.
            try { // Encadre une operation susceptible de produire une erreur.
                connection.sendFile(file); // Appelle sendFile pour transmet le fichier au serveur.
                Platform.runLater(() -> view.addFile( // Appelle addFile pour ajoute le fichier a la conversation.
                        "Vous", file.getFileName().toString(), file, true)); // Execute cette instruction du traitement courant.
            } catch (IOException e) { // Definit catch pour executer cette fonctionnalite du front.
                showError("Échec de l'envoi du fichier", e); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.
        }); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    /**
     * Demarre l'enregistrement ou l'arrete puis envoie le fichier audio obtenu.
     * L'arret et l'envoi sont executes hors du thread JavaFX.
     */
    private void toggleAudioRecording() { // Definit toggleAudioRecording pour gerer l enregistrement audio.
        if (!audioRecorder.isRecording()) { // Choisit le traitement a appliquer selon l etat courant.
            try { // Encadre une operation susceptible de produire une erreur.
                audioRecorder.start(); // Appelle start pour demarre le traitement ou l enregistrement.
                view.setRecording(true); // Appelle setRecording pour actualise l etat du controle audio.
                view.setStatus("Enregistrement audio en cours..."); // Appelle setStatus pour actualise le statut visible.
            } catch (IOException e) { // Definit catch pour executer cette fonctionnalite du front.
                showError("Impossible d'accéder au microphone", e); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.
            return; // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.

        view.setRecordingFinalizing(); // Appelle setRecordingFinalizing pour bloque le controle durant la finalisation.
        view.setStatus("Finalisation de l'enregistrement audio..."); // Appelle setStatus pour actualise le statut visible.
        actions.execute(() -> { // Definit execute pour executer cette fonctionnalite du front.
            try { // Encadre une operation susceptible de produire une erreur.
                Path recording = audioRecorder.stop(); // Appelle stop pour termine le traitement ou l enregistrement.
                connection.sendMedia("audio", recording); // Appelle sendMedia pour transmet le media au serveur.
                Platform.runLater(() -> { // Definit runLater pour executer cette fonctionnalite du front.
                    view.setRecording(false); // Appelle setRecording pour actualise l etat du controle audio.
                    view.setStatus("Enregistrement envoyé"); // Appelle setStatus pour actualise le statut visible.
                    view.addMedia("Vous", "audio", recording.getFileName().toString(), // Appelle addMedia pour ajoute le media a la conversation.
                            recording, true); // Execute cette instruction du traitement courant.
                }); // Execute cette instruction du traitement courant.
            } catch (IOException e) { // Definit catch pour executer cette fonctionnalite du front.
                Platform.runLater(() -> { // Definit runLater pour executer cette fonctionnalite du front.
                    view.setRecording(false); // Appelle setRecording pour actualise l etat du controle audio.
                    view.setStatus("Échec de l'enregistrement audio : " + e.getMessage()); // Appelle setStatus pour actualise le statut visible.
                }); // Execute cette instruction du traitement courant.
            } // Termine le bloc de code en cours.
        }); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    /** Affiche les erreurs d'envoi sans acceder a l'interface hors de son thread. */
    private void showError(String action, IOException error) { // Definit showError pour executer cette fonctionnalite du front.
        Platform.runLater(() -> view.setStatus(action + " : " + error.getMessage())); // Appelle setStatus pour actualise le statut visible.
    } // Termine le bloc de code en cours.
} // Termine le bloc de code en cours.
