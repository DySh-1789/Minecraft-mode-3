package com.santasneak.compat.voicechat;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Utility to downsample 48kHz mono PCM from Simple Voice Chat into 16kHz 16-bit WAV bytes
 * suitable for Gemini multimodal audio transcription and Whisper-compatible APIs.
 */
public final class AudioWavEncoder {
    public static final int SVC_SAMPLE_RATE = 48000;
    public static final int TARGET_SAMPLE_RATE = 16000;

    public static short[] downsample48kTo16k(short[] pcm48k) {
        int outLen = pcm48k.length / 3;
        short[] out = new short[outLen];
        for (int i = 0; i < outLen; i++) {
            int base = i * 3;
            int avg = (pcm48k[base] + pcm48k[base + 1] + pcm48k[base + 2]) / 3;
            out[i] = (short) avg;
        }
        return out;
    }

    public static double computeRms(short[] samples) {
        if (samples == null || samples.length == 0) {
            return 0.0;
        }
        double sumSq = 0.0;
        for (short s : samples) {
            sumSq += (double) s * (double) s;
        }
        return Math.sqrt(sumSq / samples.length);
    }

    public static byte[] encodePcmToWav(short[] pcm16k) throws IOException {
        ByteBuffer pcmBuffer = ByteBuffer.allocate(pcm16k.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (short s : pcm16k) {
            pcmBuffer.putShort(s);
        }
        byte[] pcmBytes = pcmBuffer.array();
        AudioFormat format = new AudioFormat(TARGET_SAMPLE_RATE, 16, 1, true, false);
        try (AudioInputStream ais = new AudioInputStream(
                new ByteArrayInputStream(pcmBytes), format, pcm16k.length);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, out);
            return out.toByteArray();
        }
    }

    private AudioWavEncoder() {}
}
