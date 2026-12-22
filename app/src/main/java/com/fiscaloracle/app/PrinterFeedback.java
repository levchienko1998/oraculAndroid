package com.fiscaloracle.app;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;

/** Small synthesized mechanical sounds; no permission, network, or bundled recording. */
class PrinterFeedback {
    enum Effect {
        TICK(30), FEED(176), TEAR(128);

        final int durationMs;
        Effect(int durationMs) { this.durationMs = durationMs; }
    }

    private final Context context;
    private SoundPool pool;
    private final EnumMap<Effect, Integer> samples = new EnumMap<>(Effect.class);
    private final Set<Integer> loaded = new HashSet<>();
    private int pending;
    private int stream;

    PrinterFeedback(Context context) { this.context = context; }

    void warmUp() { if (pool == null) prepare(); }

    void play(boolean tearing) { request(tearing ? Effect.TEAR : Effect.TICK); }

    // A single burst for the settings preview and for printing without animation.
    void playFeed() { request(Effect.FEED); }

    private void request(Effect effect) {
        stop();
        if (!audible()) return;
        warmUp();
        if (pool == null) return;
        int sample = samples.get(effect);
        if (loaded.contains(sample)) start(sample);
        else pending = sample;
    }

    private void start(int sample) {
        stream = pool.play(sample, 0.8f, 0.8f, 1, 0, 1f);
    }

    private boolean audible() {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        NotificationManager notifications = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        return audio != null && notifications != null
                && allowed(audio.getRingerMode(), notifications.getCurrentInterruptionFilter(),
                           audio.getStreamVolume(AudioManager.STREAM_MUSIC));
    }

    static boolean allowed(int ringer, int interruptions, int mediaVolume) {
        return ringer == AudioManager.RINGER_MODE_NORMAL
                && interruptions == NotificationManager.INTERRUPTION_FILTER_ALL && mediaVolume > 0;
    }

    private void prepare() {
        try {
            pool = new SoundPool.Builder().setMaxStreams(1)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            pool.setOnLoadCompleteListener((soundPool, id, status) -> {
                if (soundPool != pool) return;
                if (status != 0) {
                    release();
                    return;
                }
                loaded.add(id);
                // Loading is asynchronous. Do not lose the first press, replay stale
                // ticks or start a sound after stop(), mute or leaving the activity.
                if (pending == id) {
                    pending = 0;
                    if (audible()) start(id);
                }
            });
            for (Effect effect : Effect.values()) {
                int id = pool.load(writeSound(effect).getAbsolutePath(), 1);
                if (id == 0) {
                    release();
                    return;
                }
                samples.put(effect, id);
            }
        } catch (IOException | RuntimeException error) {
            release(); // Feedback is optional; never interrupt receipt generation.
        }
    }

    void stop() {
        pending = 0;
        if (pool != null && stream != 0) pool.stop(stream);
        stream = 0;
    }

    void release() {
        stop();
        if (pool != null) pool.release();
        pool = null;
        samples.clear();
        loaded.clear();
    }

    private File writeSound(Effect effect) throws IOException {
        File file = new File(context.getCacheDir(), "printer-" + effect.name() + "-v2.wav");
        try (FileOutputStream output = new FileOutputStream(file)) { output.write(wave(effect)); }
        return file;
    }

    static byte[] wave(Effect effect) {
        int sampleRate = 22050;
        int count = sampleRate * effect.durationMs / 1000;
        ByteBuffer wav = ByteBuffer.allocate(44 + count * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put(new byte[]{'R','I','F','F'}).putInt(36 + count * 2);
        wav.put(new byte[]{'W','A','V','E','f','m','t',' '}).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(sampleRate).putInt(sampleRate * 2);
        wav.putShort((short) 2).putShort((short) 16).put(new byte[]{'d','a','t','a'}).putInt(count * 2);
        int seed = 5713;
        for (int i = 0; i < count; i++) {
            seed = seed * 1664525 + 1013904223;
            double noise = ((seed >>> 16) / 32767.5) - 1;
            double phase = 2 * Math.PI * i / sampleRate;
            double position = (double) i / (count - 1);
            double sample;
            if (effect == Effect.TEAR) {
                // A brief, textured paper rip with soft edges.
                sample = noise * Math.sin(Math.PI * position) * (0.50 + 0.15 * Math.sin(phase * 74));
            } else {
                // Use a pair of midrange resonances that small phone speakers can
                // reproduce. Four short strikes stand in for the animated line feed.
                double strike = effect == Effect.FEED ? (position * 4) % 1 : position;
                double envelope = Math.sin(Math.PI * Math.min(1, strike * 1.3));
                double click = 0.42 * noise + 0.35 * Math.sin(phase * 575) + 0.23 * Math.sin(phase * 1310);
                sample = click * envelope * (effect == Effect.TICK ? 0.52 : 0.75);
            }
            wav.putShort((short) (sample * Short.MAX_VALUE));
        }
        return wav.array();
    }
}
