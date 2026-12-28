package dev.helpervoice;

import net.minecraft.client.MinecraftClient;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Android microphone adapter accessed entirely through reflection so the
 * common Fabric source set does not need an Android SDK at compile time.
 * The launcher must grant RECORD_AUDIO and provide Vosk Android native libs.
 */
public final class AndroidVoiceInput implements AutoCloseable {
    private static final int SAMPLE_RATE = 16000;
    private static final int CHANNEL_IN_MONO = 16; // AudioFormat.CHANNEL_IN_MONO
    private static final int PCM_16BIT = 2;        // AudioFormat.ENCODING_PCM_16BIT
    private static final int MIC_SOURCE = 1;       // MediaRecorder.AudioSource.MIC
    private static final String WAKE_PHRASE = "hey helpervoice";
    private static final Pattern TEXT_FIELD = Pattern.compile("\\\"text\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"");

    private final MinecraftClient client;
    private final Consumer<String> statusListener;
    private volatile boolean running;
    private volatile boolean wakeArmed;
    private Object audioRecord;
    private Method readMethod;
    private Method stopMethod;
    private Method releaseMethod;
    private Thread worker;
    private Model model;
    private Recognizer recognizer;

    public AndroidVoiceInput(MinecraftClient client, Consumer<String> statusListener) {
        this.client = client;
        this.statusListener = statusListener;
    }

    public synchronized boolean start() {
        if (running) return true;
        try {
            Object context = getApplicationContext();
            if (context == null) {
                status("Could not access Android application context. Open the game through its launcher.");
                return false;
            }
            int permission = context.getClass()
                .getMethod("checkSelfPermission", String.class)
                .invoke(context, "android.permission.RECORD_AUDIO") instanceof Integer value ? value : -1;
            if (permission != 0) {
                status("Microphone permission is not granted. Allow microphone access for your Minecraft launcher in Android settings.");
                return false;
            }

            Class<?> audioRecordClass = Class.forName("android.media.AudioRecord");
            int minimum = (int) audioRecordClass.getMethod("getMinBufferSize", int.class, int.class, int.class)
                .invoke(null, SAMPLE_RATE, CHANNEL_IN_MONO, PCM_16BIT);
            if (minimum <= 0) {
                status("Android reports that 16 kHz microphone capture is unavailable.");
                return false;
            }
            Constructor<?> constructor = audioRecordClass.getConstructor(
                int.class, int.class, int.class, int.class, int.class);
            audioRecord = constructor.newInstance(MIC_SOURCE, SAMPLE_RATE, CHANNEL_IN_MONO, PCM_16BIT,
                Math.max(minimum, 8192));
            int state = (int) audioRecordClass.getMethod("getState").invoke(audioRecord);
            if (state != 1) {
                releaseAudio();
                status("Android could not initialize the microphone recorder.");
                return false;
            }

            Path modelPath = client.runDirectory.toPath().resolve("config/helpervoice/model");
            if (!Files.isDirectory(modelPath)) {
                releaseAudio();
                status("Install an offline Vosk model in config/helpervoice/model first.");
                return false;
            }

            model = new Model(modelPath.toAbsolutePath().toString());
            recognizer = new Recognizer(model, SAMPLE_RATE);
            readMethod = audioRecordClass.getMethod("read", byte[].class, int.class, int.class);
            stopMethod = audioRecordClass.getMethod("stop");
            releaseMethod = audioRecordClass.getMethod("release");
            audioRecordClass.getMethod("startRecording").invoke(audioRecord);

            running = true;
            worker = new Thread(this::captureLoop, "HelperVoice-Android-Microphone");
            worker.setDaemon(true);
            worker.start();
            status("Listening for “Hey HelperVoice” (Android microphone).");
            return true;
        } catch (Throwable error) {
            close();
            status("Android voice could not start: " + rootMessage(error));
            return false;
        }
    }

    private void captureLoop() {
        byte[] buffer = new byte[4096];
        while (running) {
            try {
                int count = (int) readMethod.invoke(audioRecord, buffer, 0, buffer.length);
                if (count > 0 && recognizer.acceptWaveForm(buffer, count)) {
                    String spoken = extractText(recognizer.getResult());
                    if (!spoken.isBlank()) handleTranscript(spoken);
                }
            } catch (Throwable error) {
                status("Android speech recognition stopped: " + rootMessage(error));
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

    private static Object getApplicationContext() throws Exception {
        Class<?> activityThread = Class.forName("android.app.ActivityThread");
        Object application = activityThread.getMethod("currentApplication").invoke(null);
        if (application == null) return null;
        return application.getClass().getMethod("getApplicationContext").invoke(application);
    }

    private static String extractText(String json) {
        Matcher matcher = TEXT_FIELD.matcher(json);
        return matcher.find() ? matcher.group(1).replace("\\u0027", "'") : "";
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    private void status(String message) {
        client.execute(() -> statusListener.accept(message));
    }

    private void releaseAudio() {
        if (audioRecord == null) return;
        try {
            if (stopMethod != null) stopMethod.invoke(audioRecord);
        } catch (Throwable ignored) { }
        try {
            if (releaseMethod != null) releaseMethod.invoke(audioRecord);
            else audioRecord.getClass().getMethod("release").invoke(audioRecord);
        } catch (Throwable ignored) { }
        audioRecord = null;
    }

    @Override
    public synchronized void close() {
        running = false;
        releaseAudio();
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
