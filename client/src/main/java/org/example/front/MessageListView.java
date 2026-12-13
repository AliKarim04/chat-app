package org.example.front; // Rattache cette classe au package du front JavaFX.

import javafx.geometry.Insets; // Importe Insets, utilise par ce composant.
import javafx.geometry.Pos; // Importe Pos, utilise par ce composant.
import javafx.scene.Node; // Importe Node, utilise par ce composant.
import javafx.scene.control.Button; // Importe Button, utilise par ce composant.
import javafx.scene.control.Label; // Importe Label, utilise par ce composant.
import javafx.scene.control.Slider; // Importe Slider, utilise par ce composant.
import javafx.scene.image.Image; // Importe Image, utilise par ce composant.
import javafx.scene.image.ImageView; // Importe ImageView, utilise par ce composant.
import javafx.scene.layout.HBox; // Importe HBox, utilise par ce composant.
import javafx.scene.layout.Priority; // Importe Priority, utilise par ce composant.
import javafx.scene.layout.VBox; // Importe VBox, utilise par ce composant.
import javafx.scene.media.Media; // Importe Media, utilise par ce composant.
import javafx.scene.media.MediaPlayer; // Importe MediaPlayer, utilise par ce composant.
import javafx.scene.media.MediaView; // Importe MediaView, utilise par ce composant.
import javafx.util.Duration; // Importe Duration, utilise par ce composant.

import java.awt.Desktop; // Importe Desktop, utilise par ce composant.
import java.io.IOException; // Importe IOException, utilise par ce composant.
import java.nio.file.Path; // Importe Path, utilise par ce composant.
import java.time.LocalTime; // Importe LocalTime, utilise par ce composant.
import java.time.format.DateTimeFormatter; // Importe DateTimeFormatter, utilise par ce composant.
import java.util.ArrayList; // Importe ArrayList, utilise par ce composant.
import java.util.List; // Importe List, utilise par ce composant.
import java.util.function.Consumer; // Importe Consumer, utilise par ce composant.

/**
 * Affiche les messages sous forme de cartes et construit les apercus,
 * commandes de lecture et actions d'ouverture des pieces jointes.
 */
final class MessageListView { // Declare le composant front et son role dans l application.
    // Conteneur visible dans la zone defilante et lecteurs a liberer a la fermeture.
    private final VBox messages = new VBox(12); // Initialise messages pour conserver le conteneur des messages.
    private final List<MediaPlayer> players = new ArrayList<>(); // Initialise players pour conserver les lecteurs media a liberer.
    private Consumer<String> openError = message -> { }; // Initialise openError pour conserver le callback de signalement des erreurs.

    /** Prepare le conteneur vertical qui accueillera les cartes de conversation. */
    MessageListView() { // Definit MessageListView pour executer cette fonctionnalite du front.
        messages.setPadding(new Insets(18)); // Appelle setPadding pour definit les marges internes.
        messages.setFillWidth(true); // Appelle setFillWidth pour etend les enfants sur la largeur disponible.
    } // Termine le bloc de code en cours.

    /** Fournit le noeud JavaFX a inserer dans la zone de defilement. */
    VBox node() { // Definit node pour fournir le conteneur JavaFX.
        return messages; // Retourne messages a l appelant.
    } // Termine le bloc de code en cours.

    /** Definit comment signaler a la vue parente un echec d'ouverture de fichier. */
    void onOpenError(Consumer<String> callback) { // Definit onOpenError pour definir le callback d erreur.
        openError = callback; // Affecte cette valeur a l etat utilise par le front.
    } // Termine le bloc de code en cours.

    /** Cree une carte contenant un message texte. */
    void addText(String sender, String text, boolean local) { // Definit addText pour afficher un message texte.
        Label content = new Label(text); // Cree content sous forme de Label pour presenter une information.
        content.setWrapText(true); // Appelle setWrapText pour autorise le retour a la ligne.
        content.setMaxWidth(480); // Appelle setMaxWidth pour limite la largeur maximale.
        content.setStyle("-fx-font-family: 'Segoe UI Emoji';"); // Appelle setStyle pour applique le style visuel.
        messages.getChildren().add(card(sender, content, local)); // Ajoute ce controle au conteneur parent.
    } // Termine le bloc de code en cours.

    /** Cree une carte media avec apercu d'image ou lecteur audio/video. */
    void addMedia(String sender, String type, String name, Path file, boolean local) { // Definit addMedia pour afficher un media.
        VBox content = new VBox(8); // Cree content sous forme de VBox pour organiser verticalement les controles.
        Label fileName = new Label(name); // Cree fileName sous forme de Label pour presenter une information.
        fileName.setStyle("-fx-font-weight: bold;"); // Appelle setStyle pour applique le style visuel.
        content.getChildren().add(fileName); // Ajoute ce controle au conteneur parent.
        try { // Encadre une operation susceptible de produire une erreur.
            switch (type) { // Choisit le traitement a appliquer selon l etat courant.
                case "image" -> content.getChildren().add(imagePreview(file)); // Selectionne le traitement correspondant a cette valeur.
                case "audio", "video" -> content.getChildren().add(mediaPlayer(type, file)); // Selectionne le traitement correspondant a cette valeur.
                default -> throw new IllegalArgumentException("Type de média inconnu : " + type); // Selectionne le traitement correspondant a cette valeur.
            } // Termine le bloc de code en cours.
        } catch (RuntimeException e) { // Definit catch pour executer cette fonctionnalite du front.
            content.getChildren().add(new Label("Impossible de lire ce média : " // Ajoute ce controle au conteneur parent.
                    + e.getMessage())); // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.
        messages.getChildren().add(card(sender, content, local)); // Ajoute ce controle au conteneur parent.
    } // Termine le bloc de code en cours.

    /** Cree une carte de piece jointe avec un bouton d'ouverture du fichier. */
    void addFile(String sender, String name, Path file, boolean local) { // Definit addFile pour afficher une piece jointe.
        Label fileName = new Label(name); // Cree fileName sous forme de Label pour presenter une information.
        fileName.setWrapText(true); // Appelle setWrapText pour autorise le retour a la ligne.
        Button open = new Button("Ouvrir le fichier"); // Cree open sous forme de Button pour declencher une action.
        open.setOnAction(event -> openFile(file)); // Appelle setOnAction pour associe le traitement a l action utilisateur.
        messages.getChildren().add(card(sender, new VBox(8, fileName, open), local)); // Ajoute ce controle au conteneur parent.
    } // Termine le bloc de code en cours.

    /** Libere les lecteurs medias pour eviter de conserver des ressources natives. */
    void close() { // Definit close pour liberer les ressources.
        players.forEach(MediaPlayer::dispose); // Met a jour les messages ou les lecteurs media conserves par la vue.
        players.clear(); // Met a jour les messages ou les lecteurs media conserves par la vue.
    } // Termine le bloc de code en cours.

    /** Charge une miniature adaptee a la zone d'affichage, sans deformer l'image. */
    private ImageView imagePreview(Path file) { // Definit imagePreview pour construire l apercu image.
        ImageView preview = new ImageView(new Image(file.toUri().toString(), // Cree preview sous forme de ImageView pour afficher une image.
                420, 320, true, true, true)); // Execute cette instruction du traitement courant.
        preview.setPreserveRatio(true); // Appelle setPreserveRatio pour conserve les proportions.
        preview.setSmooth(true); // Appelle setSmooth pour active le lissage.
        return preview; // Retourne preview a l appelant.
    } // Termine le bloc de code en cours.

    /** Construit les controles de lecture, la timeline et eventuellement l'image video. */
    private VBox mediaPlayer(String type, Path file) { // Definit mediaPlayer pour construire le lecteur media.
        MediaPlayer player = new MediaPlayer(new Media(file.toUri().toString())); // Cree player sous forme de MediaPlayer pour lire un media.
        players.add(player); // Met a jour les messages ou les lecteurs media conserves par la vue.

        Button playButton = new Button("Lecture"); // Cree playButton sous forme de Button pour declencher une action.
        Slider timeline = new Slider(); // Cree timeline sous forme de Slider pour la fonctionnalite en cours.
        Label time = new Label("0:00"); // Cree time sous forme de Label pour presenter une information.
        HBox controls = new HBox(8, playButton, timeline, time); // Cree controls sous forme de HBox pour organiser horizontalement les controles.
        controls.setAlignment(Pos.CENTER); // Appelle setAlignment pour positionne les elements dans le conteneur.
        HBox.setHgrow(timeline, Priority.ALWAYS); // Appelle setHgrow pour autorise le redimensionnement horizontal.

        VBox playerView = new VBox(8); // Cree playerView sous forme de VBox pour organiser verticalement les controles.
        MediaView video = type.equals("video") ? new MediaView(player) : null; // Cree une vue video uniquement pour les medias video.
        if (video != null) { // Verifie si ce media necessite un affichage video.
            video.setPreserveRatio(true); // Appelle setPreserveRatio pour conserve les proportions.
            video.setFitWidth(420); // Appelle setFitWidth pour adapte la largeur.
            video.setFitHeight(260); // Appelle setFitHeight pour adapte la hauteur.
            playerView.getChildren().add(video); // Ajoute ce controle au conteneur parent.
        } // Termine le bloc de code en cours.
        playerView.getChildren().add(controls); // Ajoute ce controle au conteneur parent.

        playButton.setOnAction(event -> togglePlayback(player, playButton)); // Appelle setOnAction pour associe le traitement a l action utilisateur.
        player.setOnReady(() -> timeline.setMax( // Appelle setOnReady pour configure le lecteur quand le media est pret.
                Math.max(0, player.getTotalDuration().toSeconds()))); // Execute cette instruction du traitement courant.
        player.currentTimeProperty().addListener((observable, oldTime, currentTime) -> { // Definit currentTimeProperty pour executer cette fonctionnalite du front.
            if (!timeline.isValueChanging() && currentTime != null) { // Choisit le traitement a appliquer selon l etat courant.
                timeline.setValue(currentTime.toSeconds()); // Appelle setValue pour actualise la valeur du curseur.
                time.setText(formatDuration(currentTime)); // Appelle setText pour actualise le texte affiche.
            } // Termine le bloc de code en cours.
        }); // Execute cette instruction du traitement courant.
        timeline.setOnMouseReleased(event -> player.seek(Duration.seconds(timeline.getValue()))); // Appelle seek pour deplace la lecture a la position choisie.
        player.setOnEndOfMedia(() -> { // Definit setOnEndOfMedia pour executer cette fonctionnalite du front.
            player.seek(Duration.ZERO); // Replace le lecteur au debut des que le media se termine.
            player.pause(); // Laisse le lecteur pret a redemarrer depuis le debut.
            timeline.setValue(0); // Replace le curseur au debut.
            time.setText("0:00"); // Reinitialise le temps affiche.
            playButton.setText("Lecture"); // Appelle setText pour actualise le texte affiche.
        }); // Execute cette instruction du traitement courant.
        player.setOnError(() -> { // Traite les formats ou codecs que le lecteur integre ne peut pas lire.
            time.setText("Format non pris en charge"); // Signale l erreur sans masquer les commandes ni l apercu video.
        }); // Termine le traitement de l erreur du lecteur.
        return playerView; // Retourne playerView a l appelant.
    } // Termine le bloc de code en cours.

    /** Assemble l'expediteur, l'heure, le contenu et l'avatar dans une bulle alignee. */
    private HBox card(String sender, Node content, boolean local) { // Definit card pour construire la carte du message.
        Label senderLabel = new Label(sender); // Cree senderLabel sous forme de Label pour presenter une information.
        senderLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #666;"); // Appelle setStyle pour applique le style visuel.

        Label timeLabel = new Label(LocalTime.now() // Cree timeLabel sous forme de Label pour presenter une information.
                .format(DateTimeFormatter.ofPattern("HH:mm"))); // Execute cette instruction du traitement courant.
        timeLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #9aa0a6;"); // Appelle setStyle pour applique le style visuel.

        VBox bubble = new VBox(6, senderLabel, content, timeLabel); // Cree bubble sous forme de VBox pour organiser verticalement les controles.
        bubble.setPadding(new Insets(10)); // Appelle setPadding pour definit les marges internes.
        bubble.setMaxWidth(520); // Appelle setMaxWidth pour limite la largeur maximale.
        bubble.setStyle(local // Appelle setStyle pour applique le style visuel.
                ? "-fx-background-color: #d9fdd3; -fx-background-radius: 12;" // Complete la declaration ou l expression en cours.
                : "-fx-background-color: white; -fx-background-radius: 12;"); // Execute cette instruction du traitement courant.

        Label avatar = new Label(sender.startsWith("Client") // Cree avatar sous forme de Label pour presenter une information.
                ? sender.substring(Math.max(0, sender.length() - 1)).toUpperCase() // Complete la declaration ou l expression en cours.
                : sender.substring(0, Math.min(1, sender.length())).toUpperCase()); // Execute cette instruction du traitement courant.
        avatar.setMinSize(34, 34); // Appelle setMinSize pour definit la taille minimale.
        avatar.setMaxSize(34, 34); // Appelle setMaxSize pour definit la taille maximale.
        avatar.setAlignment(Pos.CENTER); // Appelle setAlignment pour positionne les elements dans le conteneur.
        avatar.setStyle("-fx-background-color: #bde0fe;" // Appelle setStyle pour applique le style visuel.
                + "-fx-background-radius: 17;" // Complete la declaration ou l expression en cours.
                + "-fx-font-weight: bold;"); // Execute cette instruction du traitement courant.

        HBox row = local // Affecte cette valeur a l etat utilise par le front.
                ? new HBox(8, bubble, avatar) // Complete la declaration ou l expression en cours.
                : new HBox(8, avatar, bubble); // Execute cette instruction du traitement courant.
        row.setAlignment(local ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT); // Appelle setAlignment pour positionne les elements dans le conteneur.
        return row; // Retourne row a l appelant.
    } // Termine le bloc de code en cours.

    /** Ouvre une piece jointe avec l'application par defaut du systeme. */
    private void openFile(Path file) { // Definit openFile pour ouvrir une piece jointe.
        try { // Encadre une operation susceptible de produire une erreur.
            if (!Desktop.isDesktopSupported()) { // Choisit le traitement a appliquer selon l etat courant.
                throw new IOException("L'ouverture de fichiers n'est pas prise en charge."); // Signale explicitement que cette operation ne peut pas aboutir.
            } // Termine le bloc de code en cours.
            Desktop.getDesktop().open(file.toFile()); // Appelle open pour ouvre le fichier avec l application par defaut.
        } catch (IOException e) { // Definit catch pour executer cette fonctionnalite du front.
            openError.accept("Impossible d'ouvrir le fichier : " + e.getMessage()); // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.

    /** Alterne entre lecture et pause et ajuste le libelle du bouton. */
    private void togglePlayback(MediaPlayer player, Button playButton) { // Definit togglePlayback pour alterner lecture et pause.
        if (player.getStatus() == MediaPlayer.Status.PLAYING) { // Choisit le traitement a appliquer selon l etat courant.
            player.pause(); // Appelle pause pour met en pause le media.
            playButton.setText("Lecture"); // Appelle setText pour actualise le texte affiche.
        } else { // Complete la declaration ou l expression en cours.
            player.play(); // Appelle play pour demarre la lecture du media.
            playButton.setText("Pause"); // Appelle setText pour actualise le texte affiche.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.

    /** Formate une duree en minutes et secondes pour l'affichage du lecteur. */
    private static String formatDuration(Duration duration) { // Definit formatDuration pour formater la duree du media.
        int seconds = (int) Math.floor(duration.toSeconds()); // Affecte cette valeur a l etat utilise par le front.
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60); // Retourne (seconds / 60) + ":" + String.format("%02d", seconds % 60) a l appelant.
    } // Termine le bloc de code en cours.

} // Termine le bloc de code en cours.
