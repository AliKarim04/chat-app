package org.example;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

class

GestionnaireClient extends Thread {
    // =========================================================
    // Constantes du protocole réseau
    // =========================================================

    private static final int TYPE_TEXTE = 1;
    private static final int TYPE_MEDIA = 2;
    private static final int TYPE_FICHIER = 3;
    private static final int TYPE_UTILISATEURS = 4;
    private static final long TAILLE_MAX_MEDIA = 500L * 1024 * 1024;
    private static final int TAILLE_BUFFER = 8192;
    private static final GeminiClient GEMINI = new GeminiClient();

    // =========================================================
    // Informations propres à chaque client
    // =========================================================

    private final Socket clientSocket;
    private final int numeroClient;
    private DataOutputStream out;

    /**
     * Initialise le gestionnaire pour une nouvelle connexion cliente.
     *
     * @param socket socket du client accepté
     * @param numeroClient numéro attribué à cette connexion
     */
    public GestionnaireClient(Socket socket, int numeroClient) {
        this.clientSocket = socket;
        this.numeroClient = numeroClient;
    }

    /**
     * Gère le cycle de vie complet d'un client jusqu'à sa déconnexion.
     */
    @Override
    public void run() {
        try (Socket socket = clientSocket) {
            DataInputStream in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());
            ServeurMT.clients.add(this);
            envoyerListeUtilisateurs();
            diffuserListeUtilisateurs();
            diffuserTexte("Client #" + numeroClient + " a rejoint le chat.");

            while (true) {
                int type;
                try {
                    type = in.readUnsignedByte();
                } catch (java.io.EOFException e) {
                    break;
                }
                if (type == TYPE_TEXTE) {
                    String message = in.readUTF();
                    System.out.println("Client #" + numeroClient + " : " + message);
                    diffuserTexte("Client #" + numeroClient + " : " + message);
                    String geminiPrompt = extrairePromptGemini(message);
                    if (geminiPrompt != null) {
                        demanderReponseGemini(geminiPrompt);
                    }
                } else if (type == TYPE_MEDIA) {
                    recevoirMedia(in);
                } else if (type == TYPE_FICHIER) {
                    recevoirFichier(in);
                } else {
                    throw new IOException("Type de message inconnu : " + type);
                }
            }
        } catch (IOException e) {
            System.out.println("Connexion perdue avec le Client #" + numeroClient
                    + " : " + e.getMessage());
        } finally {
            ServeurMT.clients.remove(this);
            diffuserListeUtilisateurs();
            diffuserTexte("Client #" + numeroClient + " a quitté le chat.");
        }
    }

    // =========================================================
    // Liste des utilisateurs connectés
    // =========================================================

    /**
     * Retourne le nom affiché de ce client.
     *
     * @return nom du client
     */
    public String getDisplayName() {
        return "Client #" + numeroClient;
    }

    /**
     * Envoie la liste des utilisateurs au client qui vient de se connecter.
     */
    private void envoyerListeUtilisateurs() {
        try {
            synchronized (out) {
                ecrireListeUtilisateurs(out);
                out.flush();
            }
        } catch (IOException e) {
            fermerConnexion();
        }
    }

    /**
     * Diffuse la liste mise à jour à tous les clients connectés.
     */
    private void diffuserListeUtilisateurs() {
        for (GestionnaireClient client : ServeurMT.clients) {
            try {
                synchronized (client.out) {
                    ecrireListeUtilisateurs(client.out);
                    client.out.flush();
                }
            } catch (IOException e) {
                client.fermerConnexion();
            }
        }
    }

    /**
     * Écrit la liste des clients connectés dans un flux réseau.
     *
     * @param destination flux de sortie du client
     * @throws IOException si l'écriture échoue
     */
    private static void ecrireListeUtilisateurs(DataOutputStream destination)
            throws IOException {
        destination.writeByte(TYPE_UTILISATEURS);
        destination.writeInt(ServeurMT.clients.size() + 1);
        for (GestionnaireClient client : ServeurMT.clients) {
            destination.writeUTF(client.getDisplayName());
        }
        destination.writeUTF("Gemini");
    }

    // =========================================================
    // Réception des médias et des fichiers
    // =========================================================

    /**
     * Lit et valide les informations d'un média reçu.
     *
     * @param in flux d'entrée du client
     * @throws IOException si le type ou le contenu est invalide
     */
    private void recevoirMedia(DataInputStream in) throws IOException {
        String typeMedia = in.readUTF();
        if (!typeMedia.equals("image") && !typeMedia.equals("audio")
                && !typeMedia.equals("video")) {
            throw new IOException("Type de média invalide.");
        }
        recevoirContenu(in, TYPE_MEDIA, typeMedia);
    }

    /**
     * Lance la réception d'un fichier sans type média.
     *
     * @param in flux d'entrée du client
     * @throws IOException si le fichier est invalide
     */
    private void recevoirFichier(DataInputStream in) throws IOException {
        recevoirContenu(in, TYPE_FICHIER, "fichier");
    }

    /**
     * Lit les métadonnées et le contenu d'un fichier temporaire.
     *
     * @param in flux d'entrée du client
     * @param typeMessage type réseau du média ou du fichier
     * @param typeContenu type descriptif du contenu
     * @throws IOException si les données ou la taille sont invalides
     */
    private void recevoirContenu(DataInputStream in, int typeMessage, String typeContenu)
            throws IOException {
        String nomFichier = nettoyerNomFichier(in.readUTF());
        long taille = in.readLong();
        if (taille < 0 || taille > TAILLE_MAX_MEDIA) {
            throw new IOException("Fichier invalide ou supérieur à 500 Mo.");
        }

        Path fichierTemporaire = Files.createTempFile("chat-media-", ".tmp");
        try {
            try (OutputStream fichier = Files.newOutputStream(fichierTemporaire)) {
                copier(in, fichier, taille);
            }
            diffuserContenu(typeMessage, typeContenu, nomFichier, taille, fichierTemporaire);
            System.out.println("Client #" + numeroClient + " a envoyé "
                    + typeContenu + " : " + nomFichier);
        } finally {
            Files.deleteIfExists(fichierTemporaire);
        }
    }

    // =========================================================
    // Diffusion des messages aux clients
    // =========================================================

    /**
     * Envoie un message texte à tous les autres clients connectés.
     *
     * @param message contenu du message à diffuser
     */
    private void diffuserTexte(String message) {
        for (GestionnaireClient client : ServeurMT.clients) {
            if (client != this) {
                try {
                    synchronized (client.out) {
                        client.out.writeByte(TYPE_TEXTE);
                        client.out.writeUTF("Serveur");
                        client.out.writeUTF(message);
                        client.out.flush();
                    }
                } catch (IOException e) {
                    client.fermerConnexion();
                }
            }
        }
    }

    // =========================================================
    // Assistant Gemini toujours connecté
    // =========================================================

    /**
     * Vérifie la mention @gemini puis extrait uniquement la question envoyée.
     *
     * @param message texte complet du client
     * @return question sans @gemini, ou null si Gemini n'est pas mentionné
     */
    private static String extrairePromptGemini(String message) {
        if (message == null) {
            return null;
        }

        String texte = message.trim();
        if (!texte.regionMatches(true, 0, "@gemini", 0, "@gemini".length())) {
            return null;
        }

        String prompt = texte.substring("@gemini".length()).trim();
        return prompt.isEmpty() ? null : prompt;
    }

    /**
     * Demande une réponse à Gemini sans bloquer la réception des autres messages.
     *
     * @param message question ou texte envoyé par le client
     */
    private void demanderReponseGemini(String message) {
        CompletableFuture.runAsync(() -> {
            try {
                if (!GEMINI.isConfigured()) {
                    System.err.println("[Gemini] Clé API absente.");
                    envoyerTexteGemini("Gemini",
                            "Gemini n’est pas configuré : clé API absente.");
                    return;
                }
                System.out.println("[Gemini] Requête reçue.");
                String reponse = GEMINI.generate(message);
                envoyerTexteGemini("Gemini", reponse);
                System.out.println("[Gemini] Réponse envoyée.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("[Gemini] Requête interrompue.");
                envoyerTexteGemini("Gemini", "La requête Gemini a été interrompue.");
            } catch (IOException | RuntimeException e) {
                String detail = e.getMessage() == null
                        ? e.getClass().getSimpleName()
                        : e.getMessage();
                System.err.println("[Gemini] Échec : " + detail);
                envoyerTexteGemini("Gemini",
                        "Erreur Gemini : " + detail);
            }
        });
    }

    /**
     * Envoie la réponse Gemini uniquement au client à l'origine de la question.
     *
     * @param sender nom affiché de l'expéditeur
     * @param message texte de la réponse
     */
    private void envoyerTexteGemini(String sender, String message) {
        DataOutputStream destination = out;
        if (destination == null || clientSocket.isClosed()) {
            return;
        }
        try {
            synchronized (destination) {
                destination.writeByte(TYPE_TEXTE);
                destination.writeUTF(sender);
                destination.writeUTF(message);
                destination.flush();
            }
        } catch (IOException e) {
            System.err.println("[Gemini] Impossible d'envoyer la réponse au Client #"
                    + numeroClient + " : " + e.getMessage());
            fermerConnexion();
        }
    }

    /**
     * Diffuse un fichier ou un média temporaire aux autres clients.
     *
     * @param typeMessage type réseau du contenu
     * @param typeContenu type image, audio, vidéo ou fichier
     * @param nomFichier nom sécurisé du fichier
     * @param taille taille en octets
     * @param fichier fichier temporaire contenant les données
     * @throws IOException si la diffusion échoue
     */
    private void diffuserContenu(int typeMessage, String typeContenu, String nomFichier,
                                 long taille, Path fichier) throws IOException {
        for (GestionnaireClient client : ServeurMT.clients) {
            if (client != this) {
                try {
                    synchronized (client.out) {
                        client.out.writeByte(typeMessage);
                        client.out.writeUTF("Client #" + numeroClient);
                        if (typeMessage == TYPE_MEDIA) {
                            client.out.writeUTF(typeContenu);
                        }
                        client.out.writeUTF(nomFichier);
                        client.out.writeLong(taille);
                        try (InputStream contenu = Files.newInputStream(fichier)) {
                            copier(contenu, client.out, taille);
                        }
                        client.out.flush();
                    }
                } catch (IOException e) {
                    client.fermerConnexion();
                }
            }
        }
    }

    // =========================================================
    // Fermeture et utilitaires
    // =========================================================

    /**
     * Ferme la socket de ce gestionnaire.
     */
    private void fermerConnexion() {
        try {
            clientSocket.close();
        } catch (IOException ignored) {
            // La connexion sera retirée de la liste quand son thread se terminera.
        }
    }

    /**
     * Transfère exactement un nombre d'octets depuis une source vers une destination.
     *
     * @param source flux contenant les données
     * @param destination flux recevant les données
     * @param taille nombre d'octets à transférer
     * @throws IOException si le transfert échoue ou est incomplet
     */
    private static void copier(InputStream source, OutputStream destination, long taille)
            throws IOException {
        byte[] buffer = new byte[TAILLE_BUFFER];
        long restant = taille;
        while (restant > 0) {
            int lus = source.read(buffer, 0, (int) Math.min(buffer.length, restant));
            if (lus < 0) {
                throw new IOException("Fichier reçu incomplet.");
            }
            destination.write(buffer, 0, lus);
            restant -= lus;
        }
    }

    /**
     * Nettoie un nom de fichier pour éviter les chemins dangereux.
     *
     * @param nom nom reçu depuis le réseau
     * @return nom de fichier sécurisé
     * @throws IOException si le nom est vide ou invalide
     */
    private static String nettoyerNomFichier(String nom) throws IOException {
        String nomSimple = nom.replace('\\', '/');
        nomSimple = nomSimple.substring(nomSimple.lastIndexOf('/') + 1)
                .replaceAll("[^\\p{L}\\p{N}._ -]", "_");
        if (nomSimple.isBlank() || nomSimple.equals(".") || nomSimple.equals("..")) {
            throw new IOException("Nom de fichier invalide.");
        }
        return nomSimple;
    }
}
