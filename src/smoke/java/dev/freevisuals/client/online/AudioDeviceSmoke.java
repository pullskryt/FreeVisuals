package dev.freevisuals.client.online;
import java.nio.file.*;
public final class AudioDeviceSmoke {
 public static void main(String[] args)throws Exception{Path file=Files.createTempDirectory("fv-audio-").resolve("room-audio.json");var devices=new AudioDevices(file);if(!devices.list(true).getFirst().id().isEmpty()||!devices.list(false).getFirst().id().isEmpty())throw new AssertionError("System defaults missing");devices.select(true,"missing-input-test");devices.select(false,"missing-output-test");var copy=new AudioDevices(file);if(!copy.selected(true).equals("missing-input-test")||!copy.selected(false).equals("missing-output-test"))throw new AssertionError("Selection not persisted");copy.cycle(true,1);if(!copy.list(true).stream().anyMatch(d->d.id().equals(copy.selected(true))))throw new AssertionError("Invalid device selection");System.out.println("AUDIO_DEVICES_OK input/output enumeration and atomic persistence; no audio devices opened");}
}
