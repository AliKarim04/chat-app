package org.example;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

public class ServeurMT {
    public static final CopyOnWriteArrayList<GestionnaireClient> clients =
            new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        int port = 6000;
        int compteur = 0;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Démarrage du serveur de chat sur le port " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                ++compteur;
                System.out.println("Nouvelle connexion numero " + compteur + " : "
                        + clientSocket.getInetAddress());

                GestionnaireClient clientThread = new GestionnaireClient(clientSocket, compteur);
                clientThread.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
