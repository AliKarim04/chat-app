package org.example.client.audio;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

public final class AudioRecorder {
    private static final int BUFFER_SIZE = 8192;
    private static final AudioFormat FORMAT = new AudioFormat(44100, 16, 1, true, false);

    private TargetDataLine line;
    private Thread captureThread;
    private Path rawFile;
    private Path wavFile;
    private volatile IOException captureError;

    public synchronized boolean isRecording() {
        return line != null;
    }

    public synchronized void start() throws IOException {
        if (line != null) {
            throw new IOException("Un enregistrement est déjà en cours.");
        }

        TargetDataLine newLine;
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            newLine = (TargetDataLine) AudioSystem.getLine(info);
            newLine.open(FORMAT);
        } catch (LineUnavailableException | IllegalArgumentException e) {
            throw new IOException("Microphone indisponible.", e);
        }

        Path directory = Paths.get("recordings").toAbsolutePath().normalize();
        try {
            Files.createDirectories(directory);
            rawFile = Files.createTempFile(directory, "audio-", ".pcm");
        } catch (IOException e) {
            newLine.close();
            throw e;
        }
        wavFile = directory.resolve("audio-" + UUID.randomUUID() + ".wav");
        captureError = null;
        line = newLine;
        line.start();
        captureThread = new Thread(() -> capture(newLine), "audio-capture");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    public Path stop() throws IOException {
        TargetDataLine stoppedLine;
        Thread thread;
        Path raw;
        Path wav;
        synchronized (this) {
            if (line == null) {
                throw new IOException("Aucun enregistrement n'est en cours.");
            }
            stoppedLine = line;
            thread = captureThread;
            raw = rawFile;
            wav = wavFile;
            line = null;
            stoppedLine.stop();
            stoppedLine.close();
        }

        joinCapture(thread);
        if (captureError != null) {
            deleteRawFile(raw, captureError);
            throw captureError;
        }

        try {
            long byteCount = Files.size(raw);
            long frameCount = byteCount / FORMAT.getFrameSize();
            if (frameCount == 0) {
                throw new IOException("L'enregistrement est vide.");
            }
            try (InputStream input = Files.newInputStream(raw);
                 AudioInputStream audio = new AudioInputStream(input, FORMAT, frameCount)) {
                AudioSystem.write(audio, AudioFileFormat.Type.WAVE, wav.toFile());
            }
            Files.deleteIfExists(raw);
            return wav;
        } catch (IOException e) {
            deleteRawFile(raw, e);
            Files.deleteIfExists(wav);
            throw e;
        }
    }

    public void cancel() {
        TargetDataLine stoppedLine;
        Thread thread;
        Path raw;
        synchronized (this) {
            stoppedLine = line;
            thread = captureThread;
            raw = rawFile;
            line = null;
            if (stoppedLine != null) {
                stoppedLine.stop();
                stoppedLine.close();
            }
        }
        if (thread != null) {
            try {
                joinCapture(thread);
            } catch (IOException ignored) {
                // L'enregistrement est annulé ; ses données ne seront pas conservées.
            }
        }
        if (raw != null) {
            try {
                Files.deleteIfExists(raw);
            } catch (IOException ignored) {
                // Le fichier temporaire n'est pas nécessaire après l'annulation.
            }
        }
    }

    private void capture(TargetDataLine recordingLine) {
        try (OutputStream output = Files.newOutputStream(rawFile)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            while (recordingLine.isOpen()) {
                int count = recordingLine.read(buffer, 0, buffer.length);
                if (count > 0) {
                    output.write(buffer, 0, count);
                }
            }
        } catch (IllegalArgumentException e) {
            if (recordingLine.isOpen()) {
                captureError = new IOException("Erreur de lecture du microphone.", e);
            }
        } catch (IOException e) {
            captureError = e;
        }
    }

    private static void joinCapture(Thread thread) throws IOException {
        try {
            thread.join(5000);
            if (thread.isAlive()) {
                throw new IOException("L'enregistrement audio ne s'est pas arrêté.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Arrêt de l'enregistrement interrompu.", e);
        }
    }

    private static void deleteRawFile(Path file, IOException error) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException cleanupError) {
            error.addSuppressed(cleanupError);
        }
    }
}
