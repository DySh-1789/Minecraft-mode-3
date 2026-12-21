package com.santasneak;

import com.santasneak.compat.voicechat.AudioWavEncoder;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioWavEncoderTest {
    @Test
    void downsamplesAndEncodesValidWavHeader() throws Exception {
        short[] pcm48k = new short[4800];
        for (int i = 0; i < pcm48k.length; i++) {
            pcm48k[i] = (short) (Math.sin(i * 0.05) * 3000);
        }
        short[] pcm16k = AudioWavEncoder.downsample48kTo16k(pcm48k);
        assertEquals(1600, pcm16k.length);
        assertTrue(AudioWavEncoder.computeRms(pcm16k) > 1000.0);

        byte[] wav = AudioWavEncoder.encodePcmToWav(pcm16k);
        assertTrue(wav.length > 44);
        assertEquals("RIFF", new String(wav, 0, 4, StandardCharsets.US_ASCII));
        assertEquals("WAVE", new String(wav, 8, 4, StandardCharsets.US_ASCII));
    }
}
