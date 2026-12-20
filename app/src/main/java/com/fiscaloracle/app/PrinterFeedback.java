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
import java.util.HashSet;
import java.util.Set;

/** Small synthesized mechanical sounds; no permission, network, or bundled recording. */
final class PrinterFeedback {
    private final Context context;
    private SoundPool pool;
    private final Set<Integer> loaded = new HashSet<>();
    private int tick;
    private int tear;
    private int stream;

    PrinterFeedback(Context context) { this.context = context; }

    void warmUp() { if (pool == null) prepare(); }

    void play(boolean tearing) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        NotificationManager notifications = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL
                || (notifications != null && notifications.getCurrentInterruptionFilter()
                    != NotificationManager.INTERRUPTION_FILTER_ALL)) {
            stop();
            return;
        }
        if (pool == null) prepare();
        if (pool == null) return;
        int sample = tearing ? tear : tick;
        if (loaded.contains(sample)) {
            stop();
            stream = pool.play(sample, 0.35f, 0.35f, 1, 0, 1f);
        }
    }

    private void prepare() {
        try {
            pool = new SoundPool.Builder().setMaxStreams(1)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            pool.setOnLoadCompleteListener((soundPool, id, status) -> {
                if (soundPool == pool && status == 0) loaded.add(id);
            });
            tick = pool.load(writeSound("printer-tick-v1.wav", false).getAbsolutePath(), 1);
            tear = pool.load(writeSound("printer-tear-v1.wav", true).getAbsolutePath(), 1);
        } catch (IOException | RuntimeException error) {
            release(); // Feedback is optional; never interrupt receipt generation.
        }
    }

    void stop() {
        if (pool != null && stream != 0) pool.stop(stream);
        stream = 0;
    }

    void release() {
        stop();
        if (pool != null) pool.release();
        pool = null;
        loaded.clear();
    }

    private File writeSound(String name, boolean tearing) throws IOException {
        File file = new File(context.getCacheDir(), name);
        int sampleRate = 22050;
        int count = tearing ? 2205 : 662;
        ByteBuffer wav = ByteBuffer.allocate(44 + count * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put(new byte[]{'R','I','F','F'}).putInt(36 + count * 2);
        wav.put(new byte[]{'W','A','V','E','f','m','t',' '}).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(sampleRate).putInt(sampleRate * 2);
        wav.putShort((short) 2).putShort((short) 16).put(new byte[]{'d','a','t','a'}).putInt(count * 2);
        int seed = 5713;
        for (int i = 0; i < count; i++) {
            seed = seed * 1664525 + 1013904223;
            double noise = ((seed >>> 16) / 32767.5) - 1;
            double envelope = Math.sin(Math.PI * i / count);
            double tone = Math.sin(2 * Math.PI * 160 * i / sampleRate);
            double sample = (tearing ? noise : noise * 0.5 + tone * 0.5) * envelope * 0.12;
            wav.putShort((short) (sample * Short.MAX_VALUE));
        }
        try (FileOutputStream output = new FileOutputStream(file)) { output.write(wav.array()); }
        return file;
    }
}
