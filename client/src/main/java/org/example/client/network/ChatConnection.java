package org.example.client.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ChatConnection {
    // =========================================================
    // Constantes du protocole et limites de sécurité
    // =========================================================

    private static final int TYPE_TEXT = 1;
    private static final int TYPE_MEDIA = 2;
    private static final int TYPE_FILE = 3;
    private static final int TYPE_USERS = 4;
    private static final long MAX_FILE_SIZE = 500L * 1024 * 1024;
    private static final int BUFFER_SIZE = 8192;
    private static final Set<String> IMAGE_EXTENSIONS =
            Set.of("png", "jpg", "jpeg", "gif", "bmp");
    private static final Set<String> AUDIO_EXTENSIONS =
            Set.of("mp3", "wav", "aiff", "aif", "m4a");
    private static final Set<String> VIDEO_EXTENSIONS =
            Set.of("mp4", "m4v", "flv", "fxm");

    // =========================================================
    // Configuration de la connexion
    // =========================================================

    private final String host;
    private final int port;
    private final Listener listener;
    private volatile Socket socket;
    private volatile DataInputStream input;
    private volatile DataOutputStream output;
    private volatile boolean closed;

    /**
     * Initialise une connexion avec les informations du serveur.
     *
     * @param host adresse du serveur
     * @param port port du serveur
     * @param listener gestionnaire des événements reçus
     */
    public ChatConnection(String host, int port, Listener listener) {
        this.host = host;
        this.port = port;
        this.listener = listener;
    }

    // =========================================================
    // Cycle de vie de la connexion
    // =========================================================

    /**
     * Lance la connexion dans un thread séparé afin de ne pas bloquer l'interface.
     */
    public void connect() {
        Thread thread = new Thread(this::connectAndListen, "chat-connection");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Ferme la socket active et marque la connexion comme terminée.
     */
    public void close() {
        closed = true;
        Socket currentSocket = socket;
        if (currentSocket != null) {
            try {
                currentSocket.close();
            } catch (IOException e) {
                listener.onDisconnected("Erreur de fermeture : " + e.getMessage());
            }
        }
    }

    /**
     * Connecte le client, annonce la connexion puis écoute les messages entrants.
     */
    private void connectAndListen() {
        boolean connected = false;
        try {
            socket = new Socket(host, port);
            input = new DataInputStream(socket.getInputStream());
            output = new DataOutputStream(socket.getOutputStream());
            connected = true;
            listener.onConnected();
            listen();
            if (!closed) {
                listener.onDisconnected("Déconnecté du serveur.");
            }
        } catch (IOException e) {
            if (!closed) {
                String prefix = connected ? "Connexion perdue" : "Connexion impossible";
                listener.onDisconnected(prefix + " : " + e.getMessage());
            }
        } finally {
            closeSocket();
        }
    }

    // =========================================================
    // Envoi des messages
    // =========================================================

    /**
     * Envoie un message texte au serveur.
     *
     * @param text contenu du message
     * @throws IOException si la connexion ou l'envoi échoue
     */
    public void sendText(String text) throws IOException {
        DataOutputStream stream = requireOutput();
        synchronized (stream) {
            stream.writeByte(TYPE_TEXT);
            stream.writeUTF(text);
            stream.flush();
        }
    }

    /**
     * Valide puis envoie un fichier média.
     *
     * @param type catégorie du média : image, audio ou video
     * @param file chemin du fichier à envoyer
     * @throws IOException si le fichier ou le média est invalide
     */
    public void sendMedia(String type, Path file) throws IOException {
        validateMedia(type, file);
        sendContent(TYPE_MEDIA, type, file);
    }

    /**
     * Envoie un fichier quelconque au serveur.
     *
     * @param file chemin du fichier à envoyer
     * @throws IOException si le fichier ou l'envoi échoue
     */
    public void sendFile(Path file) throws IOException {
        sendContent(TYPE_FILE, null, file);
    }

    /**
     * Écrit dans le flux les métadonnées et les octets d'un fichier.
     *
     * @param messageType type du message : média ou fichier
     * @param mediaType catégorie du média, ou null pour un fichier normal
     * @param file fichier à transmettre
     * @throws IOException si le fichier est absent ou si l'envoi échoue
     */
    private void sendContent(int messageType, String mediaType, Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Le fichier sélectionné n'existe pas.");
        }
        long size = Files.size(file);
        validateSize(size);
        String name = file.getFileName().toString();
        DataOutputStream stream = requireOutput();

        synchronized (stream) {
            stream.writeByte(messageType);
            if (messageType == TYPE_MEDIA) {
                stream.writeUTF(mediaType);
            }
            stream.writeUTF(name);
            stream.writeLong(size);
            try (InputStream fileInput = Files.newInputStream(file)) {
                copy(fileInput, stream, size);
            }
            stream.flush();
        }
    }

    // =========================================================
    // Réception des messages
    // =========================================================

    /**
     * Lit continuellement les messages reçus depuis le serveur.
     *
     * @throws IOException si le protocole ou le flux est invalide
     */
    private void listen() throws IOException {
        while (!closed) {
            int type;
            try {
                type = input.readUnsignedByte();
            } catch (EOFException e) {
                return;
            }
            if (type == TYPE_USERS) {
                receiveUsers();
                continue;
            }
            String sender = input.readUTF();
            switch (type) {
                case TYPE_TEXT -> listener.onText(sender, input.readUTF());
                case TYPE_MEDIA -> receiveMedia(sender);
                case TYPE_FILE -> receiveFile(sender);
                default -> throw new IOException("Type de message inconnu : " + type);
            }
        }
    }

    // =========================================================
    // Gestion des utilisateurs connectés
    // =========================================================

    /**
     * Lit la liste des utilisateurs envoyée par le serveur puis notifie l'interface.
     *
     * @throws IOException si la liste reçue est invalide
     */
    private void receiveUsers() throws IOException {
        int count = input.readInt();
        if (count < 0 || count > 10_000) {
            throw new IOException("Liste d'utilisateurs invalide.");
        }

        List<String> users = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            users.add(input.readUTF());
        }
        listener.onUsers(List.copyOf(users));
    }

    /**
     * Valide puis reçoit un média envoyé par un autre utilisateur.
     *
     * @param sender nom de l'expéditeur
     * @throws IOException si le type ou le contenu du média est invalide
     */
    private void receiveMedia(String sender) throws IOException {
        String type = input.readUTF();
        if (!type.equals("image") && !type.equals("audio") && !type.equals("video")) {
            throw new IOException("Type de média reçu invalide.");
        }
        receiveContent(sender, type);
    }

    /**
     * Reçoit un fichier normal envoyé par un autre utilisateur.
     *
     * @param sender nom de l'expéditeur
     * @throws IOException si le fichier reçu est invalide
     */
    private void receiveFile(String sender) throws IOException {
        receiveContent(sender, null);
    }

    /**
     * Lit les métadonnées et écrit le contenu reçu dans le dossier received.
     *
     * @param sender nom de l'expéditeur
     * @param mediaType type du média, ou null pour un fichier normal
     * @throws IOException si le nom, la taille ou l'écriture échoue
     */
    private void receiveContent(String sender, String mediaType) throws IOException {
        String name = safeFileName(input.readUTF());
        long size = input.readLong();
        validateSize(size);

        Path receivedDirectory = Paths.get("received").toAbsolutePath().normalize();
        Files.createDirectories(receivedDirectory);
        Path receivedFile = receivedDirectory.resolve(UUID.randomUUID() + "_" + name);
        try (OutputStream fileOutput = Files.newOutputStream(receivedFile)) {
            copy(input, fileOutput, size);
        } catch (IOException e) {
            Files.deleteIfExists(receivedFile);
            throw e;
        }

        if (mediaType == null) {
            listener.onFile(sender, name, receivedFile);
        } else {
            listener.onMedia(sender, mediaType, name, receivedFile);
        }
    }

    // =========================================================
    // Validation des données
    // =========================================================

    /**
     * Vérifie que l'extension du fichier correspond à son type de média.
     *
     * @param type catégorie du média
     * @param file fichier à contrôler
     * @throws IOException si le type ou l'extension est invalide
     */
    private void validateMedia(String type, Path file) throws IOException {
        Set<String> allowedExtensions = switch (type) {
            case "image" -> IMAGE_EXTENSIONS;
            case "audio" -> AUDIO_EXTENSIONS;
            case "video" -> VIDEO_EXTENSIONS;
            default -> throw new IOException("Type de média inconnu : " + type);
        };
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!allowedExtensions.contains(extension)) {
            throw new IOException("Le format du fichier ne correspond pas au type " + type + ".");
        }
    }

    /**
     * Vérifie que le flux de sortie est disponible avant un envoi.
     *
     * @return flux de sortie de la connexion
     * @throws IOException si le client n'est pas connecté
     */
    private DataOutputStream requireOutput() throws IOException {
        DataOutputStream stream = output;
        if (closed || stream == null) {
            throw new IOException("Pas de connexion au serveur.");
        }
        return stream;
    }

    /**
     * Vérifie que la taille d'un fichier est valide et dans la limite autorisée.
     *
     * @param size taille en octets
     * @throws IOException si la taille est invalide
     */
    private static void validateSize(long size) throws IOException {
        if (size < 0 || size > MAX_FILE_SIZE) {
            throw new IOException("Fichier invalide ou supérieur à 500 Mo.");
        }
    }

    /**
     * Nettoie un nom de fichier reçu afin d'éviter les chemins dangereux.
     *
     * @param name nom reçu depuis le serveur
     * @return nom de fichier sécurisé
     * @throws IOException si aucun nom valide ne peut être obtenu
     */
    private static String safeFileName(String name) throws IOException {
        String baseName = name.replace('\\', '/');
        baseName = baseName.substring(baseName.lastIndexOf('/') + 1)
                .replaceAll("[^\\p{L}\\p{N}._ -]", "_");
        if (baseName.isBlank() || baseName.equals(".") || baseName.equals("..")) {
            throw new IOException("Nom de fichier invalide.");
        }
        return baseName;
    }

    // =========================================================
    // Utilitaires de transfert et fermeture
    // =========================================================

    /**
     * Transfère exactement le nombre d'octets demandé entre deux flux.
     *
     * @param source flux source
     * @param destination flux de destination
     * @param size nombre d'octets à transférer
     * @throws IOException si le transfert échoue ou est incomplet
     */
    private static void copy(InputStream source, OutputStream destination, long size)
            throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long remaining = size;
        while (remaining > 0) {
            int count = source.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (count < 0) {
                throw new IOException("Fichier incomplet.");
            }
            destination.write(buffer, 0, count);
            remaining -= count;
        }
    }

    /**
     * Ferme la socket dans le bloc final du cycle de connexion.
     */
    private void closeSocket() {
        Socket currentSocket = socket;
        if (currentSocket != null) {
            try {
                currentSocket.close();
            } catch (IOException e) {
                listener.onDisconnected("Erreur de fermeture : " + e.getMessage());
            }
        }
    }

    /**
     * Définit les événements que l'interface peut recevoir depuis la connexion.
     */
    public interface Listener {
        void onConnected();

        void onDisconnected(String message);

        void onText(String sender, String text);

        void onMedia(String sender, String type, String name, Path file);

        void onFile(String sender, String name, Path file);

        // =====================================================
        // Mise à jour de la liste des utilisateurs
        // =====================================================

        /**
         * Notifie l'interface lorsque la liste des clients change.
         *
         * @param users noms des utilisateurs actuellement connectés
         */
        void onUsers(List<String> users);
    }
}
