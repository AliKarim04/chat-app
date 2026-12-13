# Ajouter ou modifier un bouton dans le front

La plupart des changements d'interface se font dans `client\src\main\java\org\example\front\ChatView.java`. Les actions du bouton sont reliées au contrôleur dans `ChatController.java`.

## Ajouter un bouton qui déclenche une action

1. **Déclarer le bouton** avec les autres champs de `ChatView` :

   ```java
   private final Button helpButton = new Button("Aide");
   ```

2. **L'ajouter à la barre d'actions** dans `show()`, dans la création de `toolbar` :

   ```java
   HBox toolbar = new HBox(8, imageButton, videoButton, fileButton,
           recordAudioButton, emojiButton, messageInput, sendButton, helpButton);
   ```

3. **Configurer son apparence** dans `configureToolbar()` :

   ```java
   helpButton.setPrefSize(80, 38);
   helpButton.setStyle("-fx-background-color: " + THEME_BLUE_DARK + ";"
           + "-fx-text-fill: white;"
           + "-fx-background-radius: 5;");
   ```

4. **Relier le bouton à une action.** Ajouter une méthode dans `ChatView` :

   ```java
   void onHelp(Runnable action) {
       helpButton.setOnAction(event -> action.run());
   }
   ```

   Puis relier cette méthode dans le constructeur de `ChatController` :

   ```java
   view.onHelp(this::showHelp);
   ```

   Enfin, ajouter `showHelp()` dans `ChatController` pour définir le comportement du bouton.

5. **Vérifier le résultat** en lançant l'application ou en exécutant les tests du client :

   ```powershell
   mvn -q -f client\pom.xml test
   ```

## Modifier la taille ou la couleur d'un bouton existant

- Pour le bouton **Envoyer**, modifier `sendButton.setPrefWidth(...)` et `sendButton.setPrefHeight(...)` dans `configureToolbar()`. Sa couleur est définie par `-fx-background-color`.
- Pour les boutons **avec icône**, `setIconButton(...)` règle la taille du bouton et de l'image. Modifier le paramètre `size` dans les appels de `configureToolbar()`. Le style de ces boutons est également défini dans `setIconButton(...)`.

Exemple de style pour un bouton classique bleu avec un texte blanc :

```java
button.setStyle("-fx-background-color: #4A95C2;"
        + "-fx-text-fill: white;");
```

Si le bouton doit être désactivé lorsque le chat est déconnecté, l'ajouter aussi à `connectionButtons`, comme le font les boutons configurés dans `configureMediaButton(...)`.
