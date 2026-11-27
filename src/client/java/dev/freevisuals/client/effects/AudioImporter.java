package dev.freevisuals.client.effects;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import org.jcodec.api.transcode.AudioFrameWithPacket;
import org.jcodec.api.transcode.SourceImpl;
import org.jcodec.common.Format;
import org.jcodec.common.Codec;
import org.jcodec.common.Tuple;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AudioImporter {
    private static final int MAX_PCM_BYTES = 24 * 1024 * 1024;

    static void mp3ToWav(Path source, Path output) throws IOException {
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        int rate = 0, channels = 0;
        try (var in = Files.newInputStream(source)) {
            Bitstream stream = new Bitstream(in);
            Decoder decoder = new Decoder();
            Header header;
            while ((header = stream.readFrame()) != null) {
                if(Thread.currentThread().isInterrupted())throw new IOException("Import cancelled");
                SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, stream);
                if (rate == 0) { rate = samples.getSampleFrequency(); channels = samples.getChannelCount(); }
                if (rate != samples.getSampleFrequency() || channels != samples.getChannelCount())
                    throw new IOException("У MP3 меняется формат аудио внутри файла");
                short[] data = samples.getBuffer();
                checkSize(pcm.size(), samples.getBufferLength() * 2);
                for (int i = 0; i < samples.getBufferLength(); i++) {
                    pcm.write(data[i] & 255);
                    pcm.write((data[i] >>> 8) & 255);
                }
                stream.closeFrame();
            }
        } catch (Exception e) { throw new IOException("Не удалось прочитать MP3: " + e.getMessage(), e); }
        writeWav(pcm, rate, channels, output);
    }

    static void mp4ToWav(Path source, Path output) throws IOException {
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        int rate = 0, channels = 0;
        SourceImpl mp4 = new SourceImpl(source.toString(), Format.MOV, null,
                Tuple.triple(0, 0, Codec.AAC));
        try {
            mp4.init(null);
            if (!mp4.haveAudio()) throw new IOException("В MP4 нет аудиодорожки");
            AudioFrameWithPacket frame;
            while ((frame = mp4.getNextAudioFrame()) != null) {
                if(Thread.currentThread().isInterrupted())throw new IOException("Import cancelled");
                var audio = frame.getAudio();
                var format = audio.getFormat();
                if (format.getSampleSizeInBits() != 16 || !format.isSigned())
                    throw new IOException("Неподдерживаемый формат аудио в MP4");
                if (rate == 0) { rate = format.getSampleRate(); channels = format.getChannels(); }
                if (rate != format.getSampleRate() || channels != format.getChannels())
                    throw new IOException("У MP4 меняется формат аудио внутри файла");
                ByteBuffer data = audio.getData().duplicate();
                checkSize(pcm.size(), data.remaining());
                if (format.isBigEndian()) {
                    while (data.remaining() >= 2) { byte hi = data.get(); pcm.write(data.get()); pcm.write(hi); }
                } else {
                    while (data.hasRemaining()) pcm.write(data.get());
                }
            }
        } catch (IOException e) { throw e; }
        catch (Exception e) { throw new IOException("Не удалось прочитать аудио MP4: " + e.getMessage(), e); }
        finally { mp4.finish(); }
        writeWav(pcm, rate, channels, output);
    }

    static void wavToWav(Path source, Path output) throws IOException {
        try(var original=AudioSystem.getAudioInputStream(source.toFile())) {
            var f=original.getFormat();int channels=f.getChannels();if(channels<1||channels>2)throw new IOException("Only mono/stereo WAV is supported");
            var target=new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,f.getSampleRate(),16,channels,channels*2,f.getSampleRate(),false);
            try(var decoded=AudioSystem.getAudioInputStream(target,original)) {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buffer=new byte[32768];int count;
                while((count=decoded.read(buffer))!=-1){if(Thread.currentThread().isInterrupted())throw new IOException("Import cancelled");checkSize(bytes.size(),count);bytes.write(buffer,0,count);}
                writeWav(bytes,(int)target.getSampleRate(),channels,output);
            }
        }catch(javax.sound.sampled.UnsupportedAudioFileException|IllegalArgumentException e){throw new IOException("Unsupported WAV",e);}
    }

    private static void checkSize(int current, int incoming) throws IOException {
        if (incoming < 0 || current > MAX_PCM_BYTES - incoming)
            throw new IOException("Звук слишком длинный (максимум 24 МБ после декодирования)");
    }

    private static void writeWav(ByteArrayOutputStream pcm, int rate, int channels, Path output) throws IOException {
        if (rate <= 0 || channels < 1 || channels > 2 || pcm.size() == 0)
            throw new IOException("Поддерживается непустая моно или стерео аудиодорожка");
        byte[] bytes = pcm.toByteArray();
        AudioFormat format = new AudioFormat(rate, 16, channels, true, false);
        try (AudioInputStream input = new AudioInputStream(new ByteArrayInputStream(bytes), format,
                bytes.length / format.getFrameSize())) {
            AudioSystem.write(input, javax.sound.sampled.AudioFileFormat.Type.WAVE, output.toFile());
        }
    }
}
