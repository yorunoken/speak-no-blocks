package com.yorunoken.speakNoBlocks.client.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yorunoken.speakNoBlocks.config.ModConfig;
import com.yorunoken.speakNoBlocks.network.VoicePacketPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.TargetDataLine;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class VoskHandler {
    private Model englishModel;
    private Model dutchModel;
    private Recognizer englishRecognizer;
    private Recognizer dutchRecognizer;
    private Thread listenerThread;
    private boolean isRunning = false;
    public static String status = "Stopped";

    private static final float SAMPLE_RATE = 16000.0f;

    public boolean isActive() {
        return isRunning;
    }

    public void start() {
        if (isRunning) return;

        status = "Starting...";

        listenerThread = new Thread(this::runRecognitionLoop, "Vosk Listener thread");
        listenerThread.start();
    }

    public void stop() {
        if (!isRunning) return;

        status = "Stopping...";
        isRunning = false;

        if (listenerThread != null) {
            listenerThread.interrupt();
        }
    }

    private void runRecognitionLoop() {
        try {
            LibVosk.setLogLevel(LogLevel.DEBUG);

            Path gameDirectory = Minecraft.getInstance().gameDirectory.toPath();
            Path englishModelPath = gameDirectory.resolve("vosk-model-en");
            Path dutchModelPath = gameDirectory.resolve("vosk-model-nl");
            if (!Files.isDirectory(englishModelPath) || !Files.isDirectory(dutchModelPath)) {
                status = "Error: Download English and Dutch models in Mod Menu settings";
                return;
            }
            System.out.println("Loading English and Dutch Vosk models");

            this.englishModel = new Model(englishModelPath.toString());
            this.dutchModel = new Model(dutchModelPath.toString());
            this.englishRecognizer = new Recognizer(englishModel, SAMPLE_RATE);
            this.dutchRecognizer = new Recognizer(dutchModel, SAMPLE_RATE);

            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

            if (!AudioSystem.isLineSupported(info)) {
                System.err.println("Microphone not supported with this format!");
                return;
            }

            TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
            microphone.open();
            microphone.start();

            System.out.println("Vosk is listening...");
            isRunning = true;
            status = "Listening";

            int bufferSize = 2000;
            byte[] b = new byte[bufferSize];

            while (isRunning) {
                int bytesRead = microphone.read(b, 0, b.length);

                if (bytesRead > 0) {
                    String englishJson = englishRecognizer.acceptWaveForm(b, bytesRead)
                            ? englishRecognizer.getResult()
                            : englishRecognizer.getPartialResult();
                    String dutchJson = dutchRecognizer.acceptWaveForm(b, bytesRead)
                            ? dutchRecognizer.getResult()
                            : dutchRecognizer.getPartialResult();

                    boolean matched = processVoiceCommand(englishJson);
                    if (!matched) {
                        matched = processVoiceCommand(dutchJson);
                    }
                    if (matched) {
                        englishRecognizer.reset();
                        dutchRecognizer.reset();
                    }
                }
            }

            microphone.close();
            englishRecognizer.close();
            dutchRecognizer.close();
            englishModel.close();
            dutchModel.close();
            status = "Stopped";
        } catch(Exception e) {
            e.printStackTrace();
            status = "Error: " + e.getMessage();
            isRunning = false;
        }
    }

    private boolean processVoiceCommand(String json) {
        if (json == null || json.isEmpty()) return false;

        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            String text = "";

            // Handle for complete sentences *and* partial sentences
            if (obj.has("text")) text = obj.get("text").getAsString();
            else if (obj.has("partial")) text = obj.get("partial").getAsString();

            if (text.isEmpty()) return false;

            Map<String, List<String>> commands = ModConfig.get().getCommandMap();

            String normalizedText = text.toLowerCase(Locale.ROOT);
            Optional<String> match = commands.keySet().stream()
                    .filter(normalizedText::contains)
                    .max(Comparator.comparingInt(String::length));

            if (match.isPresent()) {
                String keyword = match.get();
                List<String> blocks = commands.get(keyword);
                System.out.println("Matched: " + keyword);
                System.out.println("Blocks to destroy: " + blocks);

                ClientPlayNetworking.send(new VoicePacketPayload(blocks));
                return true;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}
