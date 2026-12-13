package org.example.front; // Rattache cette classe au package du front JavaFX.

import javafx.geometry.Insets; // Importe Insets, utilise par ce composant.
import javafx.geometry.Pos; // Importe Pos, utilise par ce composant.
import javafx.scene.Node; // Importe Node, utilise par ce composant.
import javafx.scene.Scene; // Importe Scene, utilise par ce composant.
import javafx.scene.control.Button; // Importe Button, utilise par ce composant.
import javafx.scene.control.ContextMenu; // Importe ContextMenu, utilise par ce composant.
import javafx.scene.control.Label; // Importe Label, utilise par ce composant.
import javafx.scene.control.MenuItem; // Importe MenuItem, utilise par ce composant.
import javafx.scene.control.ScrollPane; // Importe ScrollPane, utilise par ce composant.
import javafx.scene.control.TextField; // Importe TextField, utilise par ce composant.
import javafx.scene.control.Tooltip; // Importe Tooltip, utilise par ce composant.
import javafx.scene.image.Image; // Importe Image, utilise par ce composant.
import javafx.scene.image.ImageView; // Importe ImageView, utilise par ce composant.
import javafx.scene.layout.BorderPane; // Importe BorderPane, utilise par ce composant.
import javafx.scene.layout.HBox; // Importe HBox, utilise par ce composant.
import javafx.scene.layout.Priority; // Importe Priority, utilise par ce composant.
import javafx.scene.layout.VBox; // Importe VBox, utilise par ce composant.
import javafx.stage.Stage; // Importe Stage, utilise par ce composant.

import java.nio.file.Path; // Importe Path, utilise par ce composant.
import java.util.ArrayList; // Importe ArrayList, utilise par ce composant.
import java.util.List; // Importe List, utilise par ce composant.
import java.util.function.Consumer; // Importe Consumer, utilise par ce composant.

/**
 * Construit et met a jour l'interface du chat, sans gerer la communication
 * reseau. Les actions utilisateur sont deleguees au controleur via des callbacks.
 */
final class ChatView { // Declare le composant front et son role dans l application.
    // Palette commune a la fenetre et a ses panneaux.
    private static final String THEME_BLUE = "#76B5D8"; // Initialise THEME_BLUE pour conserver la couleur principale du theme.
    private static final String THEME_BLUE_DARK = "#4A95C2"; // Initialise THEME_BLUE_DARK pour conserver la couleur foncee du theme.
    private static final String THEME_BLUE_LIGHT = "#EAF5FB"; // Initialise THEME_BLUE_LIGHT pour conserver la couleur claire du theme.

    // Composants conserves en champs pour pouvoir etre actualises ensuite.
    private final Label status = new Label("Connexion au serveur..."); // Initialise status pour conserver le statut de connexion.
    private final TextField messageInput = new TextField(); // Initialise messageInput pour conserver le champ de saisie.
    private final MessageListView messageList = new MessageListView(); // Initialise messageList pour conserver la liste des messages.
    private final List<Button> connectionButtons = new ArrayList<>(); // Initialise connectionButtons pour conserver les boutons lies a la connexion.
    private final Button imageButton = new Button("Image"); // Initialise imageButton pour conserver le bouton de selection d image.
    private final Button videoButton = new Button("Vidéo"); // Initialise videoButton pour conserver le bouton de selection video.
    private final Button fileButton = new Button("Fichier"); // Initialise fileButton pour conserver le bouton de selection de fichier.
    private final Button sendButton = new Button("Envoyer"); // Initialise sendButton pour conserver le bouton d envoi.
    private final Button recordAudioButton = new Button("Enregistrer audio"); // Initialise recordAudioButton pour conserver le controle d enregistrement audio.
    private final Button emojiButton = new Button("😀"); // Initialise emojiButton pour conserver le bouton emoji.
    private final ContextMenu emojiMenu = new ContextMenu(); // Initialise emojiMenu pour conserver le menu de selection des emojis.
    private final VBox leftPanel = new VBox(14); // Initialise leftPanel pour conserver le panneau de profil.
    private final VBox connectedUsersPanel = new VBox(10); // Initialise connectedUsersPanel pour conserver le panneau des utilisateurs connectes.
    private final Label localName = new Label("Vous"); // Initialise localName pour conserver le nom local.
    private final Label localStatus = new Label("Connexion au serveur..."); // Initialise localStatus pour conserver le statut local.
    private final List<String> connectedUsers = new ArrayList<>(); // Initialise connectedUsers pour conserver la liste des utilisateurs connectes.
    private boolean connected; // Declare connected, utilise par le composant front.

    /** Assemble les panneaux, la conversation et la barre d'actions dans la fenetre. */
    void show(Stage stage) { // Definit show pour afficher la fenetre.
        stage.setTitle("Chat"); // Appelle setTitle pour definit le titre de la fenetre ou du dialogue.

        Label title = new Label("Chat"); // Cree title sous forme de Label pour presenter une information.
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;"); // Appelle setStyle pour applique le style visuel.
        status.setStyle("-fx-text-fill: #666;"); // Appelle setStyle pour applique le style visuel.
        VBox header = new VBox(4, title, status); // Cree header sous forme de VBox pour organiser verticalement les controles.
        header.setPadding(new Insets(16)); // Appelle setPadding pour definit les marges internes.
        header.setStyle("-fx-background-color: white; -fx-border-color: #e5e7eb;"); // Appelle setStyle pour applique le style visuel.

        configureSidePanels(); // Execute cette instruction du traitement courant.

        ScrollPane history = new ScrollPane(messageList.node()); // Cree history sous forme de ScrollPane pour faire defiler le contenu.
        history.setFitToWidth(true); // Execute cette instruction du traitement courant.
        history.setStyle("-fx-background: #f3f4f6; -fx-background-color: #f3f4f6;"); // Appelle setStyle pour applique le style visuel.
        messageList.node().heightProperty().addListener((observable, oldValue, newValue) -> // Definit le traitement execute en reponse a cet evenement ou callback.
                history.setVvalue(1.0)); // Appelle setVvalue pour fait defiler la conversation jusqu au bas.

        configureMediaButton(imageButton, "image"); // Execute cette instruction du traitement courant.
        configureMediaButton(videoButton, "video"); // Execute cette instruction du traitement courant.
        fileButton.setId("send-file"); // Appelle setId pour attribue un identifiant au controle.
        connectionButtons.add(fileButton); // Execute cette instruction du traitement courant.

        recordAudioButton.setId("record-audio"); // Appelle setId pour attribue un identifiant au controle.

        sendButton.setDefaultButton(true); // Appelle setDefaultButton pour associe l envoi a la touche Entree.
        sendButton.setId("send-message"); // Appelle setId pour attribue un identifiant au controle.
        messageInput.setPromptText("Écrire un message..."); // Appelle setPromptText pour affiche une indication dans le champ.
        configureEmojiButton(); // Execute cette instruction du traitement courant.
        configureToolbar(); // Execute cette instruction du traitement courant.
        HBox.setHgrow(messageInput, Priority.ALWAYS); // Appelle setHgrow pour autorise le redimensionnement horizontal.
        //
        HBox toolbar = new HBox(8, imageButton, videoButton, fileButton, // Cree toolbar sous forme de HBox pour organiser horizontalement les controles.
                recordAudioButton, emojiButton, messageInput, sendButton); // Execute cette instruction du traitement courant.
        toolbar.setAlignment(Pos.CENTER); // Appelle setAlignment pour positionne les elements dans le conteneur.
        toolbar.setPadding(new Insets(12)); // Appelle setPadding pour definit les marges internes.
        toolbar.setStyle("-fx-background-color: " + THEME_BLUE_LIGHT + ";" // Appelle setStyle pour applique le style visuel.
                + "-fx-border-color: " + THEME_BLUE + ";"); // Execute cette instruction du traitement courant.

        BorderPane conversation = new BorderPane(history, header, null, toolbar, null); // Cree conversation sous forme de BorderPane pour organiser l interface en zones.

        BorderPane root = new BorderPane(); // Cree root sous forme de BorderPane pour organiser l interface en zones.
        root.setLeft(leftPanel); // Execute cette instruction du traitement courant.
        root.setCenter(conversation); // Execute cette instruction du traitement courant.
        root.setRight(connectedUsersPanel); // Execute cette instruction du traitement courant.
        root.setStyle("-fx-background-color: #f3f4f6;"); // Appelle setStyle pour applique le style visuel.
        stage.setScene(new Scene(root, 980, 700)); // Appelle setScene pour installe la scene principale dans la fenetre.
        stage.setOnCloseRequest(event -> close()); // Appelle setOnCloseRequest pour relie la fermeture de la fenetre au nettoyage.
        setConnected(false); // Execute cette instruction du traitement courant.
        stage.show(); // Appelle show pour affiche la fenetre et lance la connexion au serveur.
    } // Termine le bloc de code en cours.

    /** Relie l'envoi du texte (bouton ou touche Entree) au controleur. */
    void onSendText(Runnable action) { // Definit onSendText pour relier les controles d envoi.
        messageInput.setOnAction(event -> action.run()); // Appelle setOnAction pour associe le traitement a l action utilisateur.
        sendButton.setOnAction(event -> action.run()); // Appelle setOnAction pour associe le traitement a l action utilisateur.
    } // Termine le bloc de code en cours.

    /** Transmet au controleur le type d'image ou de video choisi. */
    void onChooseMedia(Consumer<String> action) { // Definit onChooseMedia pour relier le choix de media.
        imageButton.setOnAction(event -> action.accept("image")); // Appelle setOnAction pour associe le traitement a l action utilisateur.
        videoButton.setOnAction(event -> action.accept("video")); // Appelle setOnAction pour associe le traitement a l action utilisateur.
    } // Termine le bloc de code en cours.

    /** Relie le bouton de piece jointe a son action de controle. */
    void onChooseFile(Runnable action) { // Definit onChooseFile pour relier le choix de fichier.
        fileButton.setOnAction(event -> action.run()); // Appelle setOnAction pour associe le traitement a l action utilisateur.
    } // Termine le bloc de code en cours.

    /** Relie le bouton d'enregistrement audio au controleur. */
    void onRecordAudio(Runnable action) { // Definit onRecordAudio pour relier le controle d enregistrement.
        recordAudioButton.setOnAction(event -> action.run()); // Appelle setOnAction pour associe le traitement a l action utilisateur.
    } // Termine le bloc de code en cours.

    /** Transmet au controleur les erreurs survenues a l'ouverture d'un fichier. */
    void onOpenFileError(Consumer<String> action) { // Definit onOpenFileError pour relier le signalement des erreurs de fichier.
        messageList.onOpenError(action); // Appelle onOpenError pour enregistre le callback d erreur d ouverture.
    } // Termine le bloc de code en cours.

    /** Recupere le texte saisi et vide immediatement le champ de saisie. */
    String takeText() { // Definit takeText pour recuperer le texte saisi.
        String text = messageInput.getText().trim(); // Affecte cette valeur a l etat utilise par le front.
        messageInput.clear(); // Execute cette instruction du traitement courant.
        return text; // Retourne text a l appelant.
    } // Termine le bloc de code en cours.

    /** Active ou desactive les commandes qui necessitent une connexion. */
    void setConnected(boolean connected) { // Definit setConnected pour actualiser l etat de connexion.
        this.connected = connected; // Met a jour l etat de l instance courante.
        connectionButtons.forEach(button -> button.setDisable(!connected)); // Appelle setDisable pour active ou desactive le controle.
        recordAudioButton.setDisable(!connected); // Appelle setDisable pour active ou desactive le controle.
        emojiButton.setDisable(!connected); // Appelle setDisable pour active ou desactive le controle.
        localStatus.setText(connected ? "Connecté" : "Déconnecté"); // Appelle setText pour actualise le texte affiche.
        localStatus.setStyle(connected // Appelle setStyle pour applique le style visuel.
                ? "-fx-text-fill: white;" // Complete la declaration ou l expression en cours.
                : "-fx-text-fill: #FFE3E3;"); // Execute cette instruction du traitement courant.
        if (!connected) { // Choisit le traitement a appliquer selon l etat courant.
            emojiMenu.hide(); // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.

    /**
     * Met à jour l'identité locale affichée dans le panneau gauche.
     *
     * @param name nom du client local
     */
    void setLocalName(String name) { // Definit setLocalName pour actualiser le nom local.
        localName.setText(name); // Appelle setText pour actualise le texte affiche.
    } // Termine le bloc de code en cours.

    // =========================================================
    // Affichage des utilisateurs connectés
    // =========================================================

    /**
     * Remplace la liste des utilisateurs visibles dans le panneau droit.
     *
     * @param users noms des utilisateurs connectés
     */
    void setUsers(List<String> users) { // Definit setUsers pour actualiser les utilisateurs connectes.
        connectedUsers.clear(); // Execute cette instruction du traitement courant.
        connectedUsers.addAll(users); // Execute cette instruction du traitement courant.

        connectedUsersPanel.getChildren().setAll( // Remplace le contenu du conteneur par les elements actualises.
                new Label("Utilisateurs connectés (" + users.size() + ")")); // Execute cette instruction du traitement courant.
        Label title = (Label) connectedUsersPanel.getChildren().get(0); // Affecte cette valeur a l etat utilise par le front.
        title.setStyle("-fx-font-weight: bold;" // Appelle setStyle pour applique le style visuel.
                + "-fx-text-fill: white;"); // Execute cette instruction du traitement courant.

        for (String user : users) { // Parcourt les elements necessaires a la mise a jour de l interface.
            Label avatar = new Label(user.length() > 1 // Cree avatar sous forme de Label pour presenter une information.
                    ? user.substring(user.length() - 1).toUpperCase() // Complete la declaration ou l expression en cours.
                    : user.toUpperCase()); // Execute cette instruction du traitement courant.
            avatar.setAlignment(Pos.CENTER); // Appelle setAlignment pour positionne les elements dans le conteneur.
            avatar.setMinSize(34, 34); // Appelle setMinSize pour definit la taille minimale.
            avatar.setMaxSize(34, 34); // Appelle setMaxSize pour definit la taille maximale.
            avatar.setStyle("-fx-background-color: white;" // Appelle setStyle pour applique le style visuel.
                    + "-fx-background-radius: 17;" // Complete la declaration ou l expression en cours.
                    + "-fx-text-fill: " + THEME_BLUE_DARK + ";" // Complete la declaration ou l expression en cours.
                    + "-fx-font-weight: bold;"); // Execute cette instruction du traitement courant.

            Label name = new Label(user); // Cree name sous forme de Label pour presenter une information.
            name.setStyle("-fx-text-fill: white;"); // Appelle setStyle pour applique le style visuel.
            Label statusLabel = new Label("● Connecté"); // Cree statusLabel sous forme de Label pour presenter une information.
            statusLabel.setStyle("-fx-text-fill: white;"); // Appelle setStyle pour applique le style visuel.
            VBox text = new VBox(2, name, statusLabel); // Cree text sous forme de VBox pour organiser verticalement les controles.

            HBox row = new HBox(8, avatar, text); // Cree row sous forme de HBox pour organiser horizontalement les controles.
            row.setAlignment(Pos.CENTER_LEFT); // Appelle setAlignment pour positionne les elements dans le conteneur.
            row.setPadding(new Insets(4, 8, 4, 8)); // Appelle setPadding pour definit les marges internes.
            connectedUsersPanel.getChildren().add(row); // Ajoute ce controle au conteneur parent.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.

    /** Met a jour l'etat visuel du bouton pendant l'enregistrement audio. */
    void setRecording(boolean recording) { // Definit setRecording pour actualiser le controle d enregistrement.
        recordAudioButton.setText(""); // Appelle setText pour actualise le texte affiche.
        recordAudioButton.setTooltip(new Tooltip(recording // Appelle setTooltip pour ajoute une aide contextuelle.
                ? "Arrêter l'enregistrement" // Complete la declaration ou l expression en cours.
                : "Enregistrer l'audio")); // Execute cette instruction du traitement courant.
        recordAudioButton.setDisable(!connected); // Appelle setDisable pour active ou desactive le controle.
    } // Termine le bloc de code en cours.

    /** Signale que l'audio est en cours de finalisation et bloque le bouton. */
    void setRecordingFinalizing() { // Definit setRecordingFinalizing pour signaler la finalisation de l enregistrement.
        recordAudioButton.setText(""); // Appelle setText pour actualise le texte affiche.
        recordAudioButton.setTooltip(new Tooltip("Finalisation de l'enregistrement")); // Appelle setTooltip pour ajoute une aide contextuelle.
        recordAudioButton.setDisable(true); // Appelle setDisable pour active ou desactive le controle.
    } // Termine le bloc de code en cours.

    /** Actualise le message de statut sous le titre de la fenetre. */
    void setStatus(String text) { // Definit setStatus pour actualiser le statut.
        status.setText(text); // Appelle setText pour actualise le texte affiche.
    } // Termine le bloc de code en cours.

    /** Delegue l'affichage du texte au composant specialise dans les messages. */
    void addText(String sender, String text, boolean local) { // Definit addText pour afficher un message texte.
        messageList.addText(sender, text, local); // Appelle addText pour ajoute le message texte a la conversation.
    } // Termine le bloc de code en cours.

    /** Delegue l'affichage du media et de son apercu ou lecteur. */
    void addMedia(String sender, String type, String name, Path file, boolean local) { // Definit addMedia pour afficher un media.
        messageList.addMedia(sender, type, name, file, local); // Appelle addMedia pour ajoute le media a la conversation.
    } // Termine le bloc de code en cours.

    /** Delegue l'affichage d'une piece jointe ouvrable. */
    void addFile(String sender, String name, Path file, boolean local) { // Definit addFile pour afficher une piece jointe.
        messageList.addFile(sender, name, file, local); // Appelle addFile pour ajoute le fichier a la conversation.
    } // Termine le bloc de code en cours.

    /** Libere les lecteurs audio/video rattaches a la conversation. */
    void close() { // Definit close pour liberer les ressources.
        messageList.close(); // Appelle close pour libere les ressources de la session.
    } // Termine le bloc de code en cours.

    // =========================================================
    // Construction des panneaux latéraux
    // =========================================================

    /**
     * Configure les panneaux gauche (profil) et droit (utilisateurs).
     */
    private void configureSidePanels() { // Definit configureSidePanels pour configurer les panneaux lateraux.
        leftPanel.setPrefWidth(210); // Appelle setPrefWidth pour definit la largeur preferee.
        leftPanel.setMinWidth(210); // Appelle setMinWidth pour definit la largeur minimale.
        leftPanel.setPadding(new Insets(18)); // Appelle setPadding pour definit les marges internes.
        leftPanel.setStyle("-fx-background-color: " + THEME_BLUE + ";" // Appelle setStyle pour applique le style visuel.
                + "-fx-border-color: " + THEME_BLUE_DARK + ";"); // Execute cette instruction du traitement courant.

        Label avatarInitial = new Label("Vous"); // Cree avatarInitial sous forme de Label pour presenter une information.
        avatarInitial.setMinSize(64, 64); // Appelle setMinSize pour definit la taille minimale.
        avatarInitial.setMaxSize(64, 64); // Appelle setMaxSize pour definit la taille maximale.
        avatarInitial.setAlignment(Pos.CENTER); // Appelle setAlignment pour positionne les elements dans le conteneur.
        avatarInitial.setStyle("-fx-text-fill: " + THEME_BLUE_DARK + ";" // Appelle setStyle pour applique le style visuel.
                + "-fx-background-color: white;" // Complete la declaration ou l expression en cours.
                + "-fx-background-radius: 32;" // Complete la declaration ou l expression en cours.
                + "-fx-font-weight: bold;"); // Execute cette instruction du traitement courant.

        localName.setStyle("-fx-font-size: 16px;" // Appelle setStyle pour applique le style visuel.
                + "-fx-font-weight: bold;" // Complete la declaration ou l expression en cours.
                + "-fx-text-fill: white;"); // Execute cette instruction du traitement courant.
        localStatus.setStyle("-fx-text-fill: white;"); // Appelle setStyle pour applique le style visuel.

        VBox identityText = new VBox(4, localName, localStatus); // Cree identityText sous forme de VBox pour organiser verticalement les controles.
        HBox identity = new HBox(10, avatarInitial, identityText); // Cree identity sous forme de HBox pour organiser horizontalement les controles.
        identity.setAlignment(Pos.CENTER_LEFT); // Appelle setAlignment pour positionne les elements dans le conteneur.
        identity.setStyle("-fx-padding: 4;"); // Appelle setStyle pour applique le style visuel.

        leftPanel.getChildren().setAll(identity); // Remplace le contenu du conteneur par les elements actualises.

        connectedUsersPanel.setPrefWidth(210); // Appelle setPrefWidth pour definit la largeur preferee.
        connectedUsersPanel.setMinWidth(210); // Appelle setMinWidth pour definit la largeur minimale.
        connectedUsersPanel.setPadding(new Insets(14)); // Appelle setPadding pour definit les marges internes.
        connectedUsersPanel.setStyle("-fx-background-color: " + THEME_BLUE + ";" // Appelle setStyle pour applique le style visuel.
                + "-fx-border-color: " + THEME_BLUE_DARK + ";"); // Execute cette instruction du traitement courant.
        connectedUsersPanel.setFillWidth(true); // Appelle setFillWidth pour etend les enfants sur la largeur disponible.
        Label title = new Label("Utilisateurs connectés (0)"); // Cree title sous forme de Label pour presenter une information.
        title.setStyle("-fx-font-weight: bold;" // Appelle setStyle pour applique le style visuel.
                + "-fx-text-fill: white;"); // Execute cette instruction du traitement courant.
        connectedUsersPanel.getChildren().setAll(title); // Remplace le contenu du conteneur par les elements actualises.
    } // Termine le bloc de code en cours.

    private void configureMediaButton(Button button, String type) { // Definit configureMediaButton pour executer cette fonctionnalite du front.
        button.setId("choose-" + type); // Appelle setId pour attribue un identifiant au controle.
        connectionButtons.add(button); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    // =========================================================
    // Style uniforme de la barre d'actions
    // =========================================================

    /**
     * Applique le thème bleu aux boutons, au champ et aux statuts de la barre.
     */
    private void configureToolbar() { // Definit configureToolbar pour configurer la barre d actions.
        setIconButton(imageButton, "icons/camera.png", "Choisir une image", 48); // Execute cette instruction du traitement courant.
        setIconButton(videoButton, "icons/video.png", "Choisir une vidéo", 48); // Execute cette instruction du traitement courant.
        setIconButton(fileButton, "icons/document.png", "Choisir un fichier", 48); // Execute cette instruction du traitement courant.
        setIconButton(recordAudioButton, "icons/micro.png", "Enregistrer l'audio", 48); // Execute cette instruction du traitement courant.
        setIconButton(emojiButton, "icons/smiley.png", "Ajouter un emoji", 48); // Execute cette instruction du traitement courant.

        sendButton.setPrefHeight(38); // Execute cette instruction du traitement courant.
        sendButton.setPrefWidth(92); // Appelle setPrefWidth pour definit la largeur preferee.
        sendButton.setStyle("-fx-background-color: " + THEME_BLUE_DARK + ";" // Appelle setStyle pour applique le style visuel.
                + "-fx-text-fill: white;" // Complete la declaration ou l expression en cours.
                + "-fx-font-weight: bold;" // Complete la declaration ou l expression en cours.
                + "-fx-background-radius: 5;" // Complete la declaration ou l expression en cours.
                + "-fx-border-radius: 5;" // Complete la declaration ou l expression en cours.
                + "-fx-cursor: hand;"); // Execute cette instruction du traitement courant.

        messageInput.setPrefHeight(38); // Execute cette instruction du traitement courant.
        messageInput.setStyle("-fx-font-family: 'Segoe UI Emoji';" // Appelle setStyle pour applique le style visuel.
                + "-fx-background-radius: 5;" // Complete la declaration ou l expression en cours.
                + "-fx-border-radius: 5;" // Complete la declaration ou l expression en cours.
                + "-fx-border-color: " + THEME_BLUE + ";" // Complete la declaration ou l expression en cours.
                + "-fx-background-color: white;" // Complete la declaration ou l expression en cours.
                + "-fx-padding: 8;"); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    // =========================================================
    // Icônes graphiques des actions
    // =========================================================

    /**
     * Convertit un bouton texte en bouton arrondi contenant une image PNG.
     *
     * @param button bouton à personnaliser
     * @param resource chemin de l'image dans les ressources
     * @param tooltip texte affiché au survol
     * @param size taille du bouton et de l'icône
     */
    private void setIconButton(Button button, String resource, String tooltip, double size) { // Definit setIconButton pour executer cette fonctionnalite du front.
        Image icon = new Image(getClass().getResourceAsStream("/" + resource)); // Cree icon sous forme de Image pour la fonctionnalite en cours.
        ImageView iconView = new ImageView(icon); // Cree iconView sous forme de ImageView pour afficher une image.
        iconView.setFitWidth(size); // Appelle setFitWidth pour adapte la largeur.
        iconView.setFitHeight(size); // Appelle setFitHeight pour adapte la hauteur.
        iconView.setPreserveRatio(true); // Appelle setPreserveRatio pour conserve les proportions.
        iconView.setSmooth(true); // Appelle setSmooth pour active le lissage.

        button.setText(""); // Appelle setText pour actualise le texte affiche.
        button.setGraphic(iconView); // Appelle setGraphic pour ajoute l icone au bouton.
        button.setTooltip(new Tooltip(tooltip)); // Appelle setTooltip pour ajoute une aide contextuelle.
        button.setPrefSize(size, size); // Appelle setPrefSize pour definit la taille preferee.
        button.setMinSize(size, size); // Appelle setMinSize pour definit la taille minimale.
        button.setMaxSize(size, size); // Appelle setMaxSize pour definit la taille maximale.
        button.setStyle("-fx-background-color: transparent;" // Appelle setStyle pour applique le style visuel.
                + "-fx-padding: 0;" // Complete la declaration ou l expression en cours.
                + "-fx-background-radius: 24;" // Complete la declaration ou l expression en cours.
                + "-fx-cursor: hand;"); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    /**
     * Configure le bouton emoji et la liste des emojis disponibles.
     * Chaque emoji selectionne est ajoute a la position actuelle du curseur.
     */
    private void configureEmojiButton() { // Definit configureEmojiButton pour configurer le choix des emojis.
        emojiButton.setId("add-emoji"); // Appelle setId pour attribue un identifiant au controle.
        emojiButton.setTooltip(new Tooltip("Ajouter un emoji")); // Appelle setTooltip pour ajoute une aide contextuelle.
        emojiButton.setStyle("-fx-font-family: 'Segoe UI Emoji';"); // Appelle setStyle pour applique le style visuel.

        String[] emojis = { // Affecte cette valeur a l etat utilise par le front.
                "😀", "😃", "😄", "😁", "😊", "😍", "🤩", "😘", // Complete la declaration ou l expression en cours.
                "😂", "🤣", "😎", "🥳", "🤗", "😇", "🙂", "😉", // Complete la declaration ou l expression en cours.
                "😢", "😭", "😮", "😡", "🤔", "👍", "👎", "👏", // Complete la declaration ou l expression en cours.
                "🙌", "🙏", "❤️", "🔥", "⭐", "🎉", "✅", "❌" // Complete la declaration ou l expression en cours.
        }; // Execute cette instruction du traitement courant.

        for (String emoji : emojis) { // Parcourt les elements necessaires a la mise a jour de l interface.
            MenuItem item = new MenuItem(emoji); // Cree item sous forme de MenuItem pour la fonctionnalite en cours.
            item.setStyle("-fx-font-family: 'Segoe UI Emoji';"); // Appelle setStyle pour applique le style visuel.
            item.setOnAction(event -> insertEmoji(emoji)); // Appelle setOnAction pour associe le traitement a l action utilisateur.
            emojiMenu.getItems().add(item); // Execute cette instruction du traitement courant.
        } // Termine le bloc de code en cours.

        emojiButton.setOnAction(event -> // Appelle setOnAction pour associe le traitement a l action utilisateur.
                emojiMenu.show(emojiButton, // Appelle show pour affiche la fenetre et lance la connexion au serveur.
                        emojiButton.localToScreen(emojiButton.getWidth() / 2, emojiButton.getHeight()).getX(), // Complete la declaration ou l expression en cours.
                        emojiButton.localToScreen(emojiButton.getWidth() / 2, emojiButton.getHeight()).getY())); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.

    /**
     * Insere un emoji dans le champ de saisie sans effacer le texte existant.
     *
     * @param emoji emoji a inserer
     */
    private void insertEmoji(String emoji) { // Definit insertEmoji pour inserer un emoji dans la saisie.
        int position = messageInput.getCaretPosition(); // Affecte cette valeur a l etat utilise par le front.
        String text = messageInput.getText(); // Affecte cette valeur a l etat utilise par le front.
        messageInput.setText(text.substring(0, position) + emoji + text.substring(position)); // Appelle setText pour actualise le texte affiche.
        messageInput.positionCaret(position + emoji.length()); // Execute cette instruction du traitement courant.
        messageInput.requestFocus(); // Execute cette instruction du traitement courant.
    } // Termine le bloc de code en cours.
} // Termine le bloc de code en cours.
