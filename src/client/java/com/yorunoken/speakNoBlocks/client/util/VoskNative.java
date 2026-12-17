package com.yorunoken.speakNoBlocks.client.util;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Minimal binding to libvosk, used in place of org.vosk.LibVosk.
 * <p>
 * LibVosk binds every function it declares as soon as it is loaded, and the macOS libvosk bundled with
 * vosk 0.3.45 doesn't export vosk_recognizer_set_grm, so it always crashes there. An interface-mapped
 * library looks each function up on first call instead, so only the ones below have to exist.
 */
interface VoskNative extends Library {
    VoskNative INSTANCE = Loader.load();

    /** Same value as org.vosk.LogLevel.DEBUG */
    int LOG_LEVEL_DEBUG = 1;

    void vosk_set_log_level(int level);

    Pointer vosk_model_new(String path);

    void vosk_model_free(Pointer model);

    Pointer vosk_recognizer_new(Pointer model, float sampleRate);

    boolean vosk_recognizer_accept_waveform(Pointer recognizer, byte[] data, int len);

    String vosk_recognizer_result(Pointer recognizer);

    String vosk_recognizer_partial_result(Pointer recognizer);

    void vosk_recognizer_reset(Pointer recognizer);

    void vosk_recognizer_free(Pointer recognizer);

    /** Loads the library bundled in the vosk jar, the same way org.vosk.LibVosk does. */
    final class Loader {
        private Loader() {
        }

        private static VoskNative load() {
            if (!Platform.isWindows()) {
                return Native.load("vosk", VoskNative.class);
            }

            // libvosk.dll depends on these, so they have to be unpacked next to it first
            try {
                File marker = Native.extractFromResourcePath("/win32-x86-64/empty", VoskNative.class.getClassLoader());
                File dir = marker.getParentFile();
                // tells JNA to clean up the extracted marker file later
                new File(dir, marker.getName() + ".x").createNewFile();

                unpackDll(dir, "libwinpthread-1");
                unpackDll(dir, "libgcc_s_seh-1");
                unpackDll(dir, "libstdc++-6");
            } catch (IOException e) {
                // the dependencies may already be there, let the load below decide
            }
            return Native.load("libvosk", VoskNative.class);
        }

        private static void unpackDll(File dir, String lib) throws IOException {
            String resource = "/win32-x86-64/" + lib + ".dll";
            try (InputStream in = VoskNative.class.getResourceAsStream(resource)) {
                if (in == null) throw new FileNotFoundException(resource);
                Files.copy(in, new File(dir, lib + ".dll").toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
