package dev.helpervoice;

import net.minecraft.client.MinecraftClient;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.TargetDataLine;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Desktop-only microphone adapter. Android launchers need a separate AudioRecord
 * adapter and Android-packaged Vosk native libraries; this class is never loaded there.
 */
public final class DesktopVoiceInput implements AutoCloseable {
    private static final Pattern TEXT_FIELD = Pattern.compile("\"text\"\\s*:\\s*\"([^\"]*)\"");
    private static final String WAKE_PHRASE = "hey helpervoice";

    private final MinecraftClient client;
    private final Consumer<String> statusListener;
    private volatile boolean running;
    private volatile boolean wakeArmed;
    private TargetDataLine microphone;
    private Thread worker;
    private Model model;
    private Recognizer recognizer;

    public DesktopVoiceInput(MinecraftClient client, Consumer<String> statusListener) {
        this.client = client;
        this.statusListener = statusListener;
    }

    public synchronized boolean start() {
        if (running) return true;
        try {
            Path modelPath = client.runDirectory.toPath().resolve("config/helpervoice/model");
            if (!Files.isDirectory(modelPath)) {
                status("Install an offline Vosk model in config/helpervoice/model first.");
                return false;
            }

            AudioFormat format = new AudioFormat(16000.0f, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            microphone = (TargetDataLine) AudioSystem.getLine(info);
            microphone.open(format);
            microphone.start();

            model = new Model(modelPath.toAbsolutePath().toString());
            recognizer = new Recognizer(model, 16000.0f);
            running = true;
            worker = new Thread(() -> captureLoop(format), "HelperVoice-Desktop-Microphone");
            worker.setDaemon(true);
            worker.start();
            status("Listening for “Hey HelperVoice” (desktop microphone).");
            return true;
        } catch (Exception exception) {
            close();
            status("Could not start microphone: " + exception.getMessage());
            return false;
        }
    }

    private void captureLoop(AudioFormat format) {
        byte[] buffer = new byte[4096];
        while (running) {
            int count = microphone.read(buffer, 0, buffer.length);
            if (count <= 0) continue;
            try {
                if (recognizer.acceptWaveForm(buffer, count)) {
                    String spoken = extractText(recognizer.getResult());
                    if (!spoken.isBlank()) handleTranscript(spoken);
                }
            } catch (Exception exception) {
                status("Speech recognition stopped: " + exception.getMessage());
                close();
                break;
            }
        }
    }

    private void handleTranscript(String transcript) {
        String normalized = transcript.toLowerCase(Locale.ROOT);
        int wakeIndex = normalized.indexOf(WAKE_PHRASE);
        String command;

        if (wakeIndex >= 0) {
            wakeArmed = true;
            command = transcript.substring(wakeIndex + WAKE_PHRASE.length()).trim();
            if (command.isEmpty()) {
                status("Wake phrase heard. Listening for your command.");
                return;
            }
        } else if (wakeArmed) {
            command = transcript.trim();
        } else {
            return;
        }

        wakeArmed = false;
        client.execute(() -> {
            String reply = HelperVoiceCommands.execute(command);
            status("Heard: " + command + " — " + reply);
        });
    }

    private static String extractText(String json) {
        Matcher matcher = TEXT_FIELD.matcher(json);
        return matcher.find() ? matcher.group(1).replace("\\u0027", "'") : "";
    }

    private void status(String message) {
        client.execute(() -> statusListener.accept(message));
    }

    @Override
    public synchronized void close() {
        running = false;
        if (microphone != null) {
            microphone.stop();
            microphone.close();
            microphone = null;
        }
        if (recognizer != null) {
            recognizer.close();
            recognizer = null;
        }
        if (model != null) {
            model.close();
            model = null;
        }
        worker = null;
    }

    public boolean isRunning() { return running; }
}
