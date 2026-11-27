package dev.freevisuals.client.effects;

import net.minecraft.client.sounds.AudioStream;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

/** Streams an imported PCM WAV through Minecraft's normal sound engine. */
public final class PcmAudioStream implements AudioStream {
    private final AudioInputStream input;

    public PcmAudioStream(Path path) throws IOException {
        try { input = AudioSystem.getAudioInputStream(path.toFile()); }
        catch (javax.sound.sampled.UnsupportedAudioFileException e) { throw new IOException("Некорректный WAV", e); }
    }

    @Override
    public javax.sound.sampled.AudioFormat getFormat() { return input.getFormat(); }

    @Override
    public ByteBuffer read(int size) throws IOException {
        byte[] bytes = input.readNBytes(size);
        ByteBuffer result = ByteBuffer.allocateDirect(bytes.length);
        result.put(bytes).flip();
        return result;
    }

    @Override
    public void close() throws IOException { input.close(); }
}
