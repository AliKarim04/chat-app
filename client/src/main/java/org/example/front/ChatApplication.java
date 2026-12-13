package org.example.front; // Rattache cette classe au package du front JavaFX.

import javafx.application.Application; // Importe Application, utilise par ce composant.
import javafx.stage.Stage; // Importe Stage, utilise par ce composant.

/**
 * Point d'entree JavaFX de l'application de chat.
 * Cree le controleur au demarrage et libere ses ressources a la fermeture.
 */
public class ChatApplication extends Application { // Declare le composant front et son role dans l application.
    private ChatController controller; // Declare controller, utilise par le composant front.

    /** Construit l'interface et lance la connexion au serveur. */
    @Override // Indique que la methode implemente ou remplace une methode heritee.
    public void start(Stage stage) { // Definit start pour demarrer l interface.
        controller = new ChatController(stage); // Cree controller sous forme de ChatController pour la fonctionnalite en cours.
        controller.show(); // Appelle show pour affiche la fenetre et lance la connexion au serveur.
    } // Termine le bloc de code en cours.

    /** Ferme proprement les ressources gerees par le controleur. */
    @Override // Indique que la methode implemente ou remplace une methode heritee.
    public void stop() { // Definit stop pour liberer les ressources.
        if (controller != null) { // Choisit le traitement a appliquer selon l etat courant.
            controller.close(); // Appelle close pour libere les ressources de la session.
        } // Termine le bloc de code en cours.
    } // Termine le bloc de code en cours.
} // Termine le bloc de code en cours.
