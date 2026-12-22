package com.fiscaloracle.app;

import android.app.NotificationManager;
import android.media.AudioManager;
import android.test.AndroidTestCase;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Inspect policy and synthesized audio without changing system settings or emitting sound. */
@SuppressWarnings("deprecation")
public class PrinterFeedbackTest extends AndroidTestCase {
    public void testPrinterRespectsSilentVibrateDndAndMutedMedia() {
        int normal = AudioManager.RINGER_MODE_NORMAL;
        int all = NotificationManager.INTERRUPTION_FILTER_ALL;
        assertTrue(PrinterFeedback.allowed(normal, all, 1));
        assertFalse(PrinterFeedback.allowed(normal, all, 0));
        assertFalse(PrinterFeedback.allowed(AudioManager.RINGER_MODE_SILENT, all, 8));
        assertFalse(PrinterFeedback.allowed(AudioManager.RINGER_MODE_VIBRATE, all, 8));
        assertFalse(PrinterFeedback.allowed(normal, NotificationManager.INTERRUPTION_FILTER_NONE, 8));
        assertFalse(PrinterFeedback.allowed(normal, NotificationManager.INTERRUPTION_FILTER_PRIORITY, 8));
        assertFalse(PrinterFeedback.allowed(normal, NotificationManager.INTERRUPTION_FILTER_ALARMS, 8));
    }

    public void testPrinterSamplesHaveAudibleLevelSmoothEdgesAndNoClipping() {
        for (PrinterFeedback.Effect effect : PrinterFeedback.Effect.values()) {
            ByteBuffer wav = ByteBuffer.wrap(PrinterFeedback.wave(effect)).order(ByteOrder.LITTLE_ENDIAN);
            int sampleRate = wav.getInt(24);
            int samples = sampleRate * effect.durationMs / 1000;
            assertEquals(44 + samples * 2, wav.capacity());
            assertEquals(samples * 2, wav.getInt(40));
            assertEquals(0, wav.getShort(44));
            assertEquals(0, wav.getShort(wav.capacity() - 2));
            wav.position(44);
            double energy = 0;
            while (wav.hasRemaining()) {
                double amplitude = wav.getShort() / (double) Short.MAX_VALUE;
                assertTrue(Math.abs(amplitude) < 0.95);
                energy += amplitude * amplitude;
            }
            assertTrue(effect.name(), Math.sqrt(energy / samples) > 0.1);
        }
    }
}
