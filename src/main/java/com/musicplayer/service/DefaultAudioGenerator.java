package com.musicplayer.service;

import com.musicplayer.model.Playlist;
import com.musicplayer.model.Track;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates and provides the 3 bundled default 16-bit PCM WAV audio tracks
 * with rich metadata and default playlist configuration.
 */
public final class DefaultAudioGenerator {

    public static final String DEFAULT_PLAYLIST_ID = "default-playlist";
    public static final String DEFAULT_PLAYLIST_NAME = "AuraWave Essentials";

    private static final float SAMPLE_RATE = 44100f;
    private static final int CHANNELS = 2;

    private DefaultAudioGenerator() {
    }

    /**
     * Standalone entry point to pre-generate the bundled WAV files into src/main/resources/audio/.
     */
    public static void main(String[] args) throws IOException {
        Path outputDir = Path.of("src", "main", "resources", "audio");
        Files.createDirectories(outputDir);
        generateAllWavFiles(outputDir);
        System.out.println("Generated 3 default WAV tracks in: " + outputDir.toAbsolutePath());
    }

    public static void generateAllWavFiles(Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        writeAmbientTrack(outputDir.resolve("midnight_horizon.wav").toFile(), 18.0);
        writeElectronicTrack(outputDir.resolve("solar_drift.wav").toFile(), 16.0);
        writeLofiJazzTrack(outputDir.resolve("velvet_rain.wav").toFile(), 20.0);
    }

    /**
     * Returns the 3 bundled default tracks, resolving their classpath resource URIs.
     */
    public static List<Track> createDefaultTracks() {
        List<Track> tracks = new ArrayList<>();

        tracks.add(buildBundledTrack(
                "default-track-1",
                "Midnight Horizon",
                "AuraWave Ensemble",
                "Nocturne Echoes",
                18_000,
                "/audio/midnight_horizon.wav",
                "#6C5CE7"
        ));
        tracks.add(buildBundledTrack(
                "default-track-2",
                "Solar Drift",
                "Lumen Pulse",
                "Chromatic Daydreams",
                16_000,
                "/audio/solar_drift.wav",
                "#00B894"
        ));
        tracks.add(buildBundledTrack(
                "default-track-3",
                "Velvet Rain",
                "Kaito & The Mist",
                "Lo-Fi Reflections",
                20_000,
                "/audio/velvet_rain.wav",
                "#E17055"
        ));

        return tracks;
    }

    public static Playlist createDefaultPlaylist() {
        Playlist playlist = new Playlist(DEFAULT_PLAYLIST_ID, DEFAULT_PLAYLIST_NAME, true);
        playlist.addTrack("default-track-1");
        playlist.addTrack("default-track-2");
        playlist.addTrack("default-track-3");
        return playlist;
    }

    private static Track buildBundledTrack(String id, String title, String artist, String album,
                                           double durationMillis, String resourcePath, String seedColor) {
        URL url = DefaultAudioGenerator.class.getResource(resourcePath);
        String uri = url != null ? url.toExternalForm() : null;
        return new Track(id, title, artist, album, durationMillis, uri, resourcePath, true, seedColor);
    }

    /**
     * Track 1: Dreamy ambient synth pad + gentle C-minor arpeggio.
     */
    private static void writeAmbientTrack(File outFile, double durationSec) throws IOException {
        int totalFrames = (int) (SAMPLE_RATE * durationSec);
        byte[] pcm = new byte[totalFrames * CHANNELS * 2];

        // Chord progression: Cm9 -> Abmaj7 -> Fm9 -> G7sus4
        double[][] chords = {
                {130.81, 196.00, 233.08, 311.13, 392.00}, // Cm7/9
                {103.83, 155.56, 207.65, 246.94, 311.13}, // Abmaj7
                {87.31, 174.61, 207.65, 261.63, 349.23},  // Fm7
                {98.00, 196.00, 261.63, 293.66, 392.00}   // G7sus4
        };
        double[] arpNotes = {523.25, 622.25, 783.99, 622.25, 587.33, 622.25, 783.99, 932.33};
        double chordLen = durationSec / chords.length;

        for (int i = 0; i < totalFrames; i++) {
            double t = i / SAMPLE_RATE;
            int chordIdx = Math.min(chords.length - 1, (int) (t / chordLen));
            double localT = t - chordIdx * chordLen;

            // Smooth crossfade envelope per chord
            double chordEnv = Math.min(1.0, localT / 0.35) * Math.min(1.0, (chordLen - localT) / 0.35);
            double masterEnv = fadeEnvelope(t, durationSec, 0.8, 1.5);

            double padL = 0.0;
            double padR = 0.0;
            double[] chord = chords[chordIdx];
            for (int n = 0; n < chord.length; n++) {
                double f = chord[n];
                double detune = 1.0 + (n % 2 == 0 ? 0.0025 : -0.0025);
                double lfo = 0.75 + 0.25 * Math.sin(2.0 * Math.PI * 0.22 * t + n);
                double sL = Math.sin(2.0 * Math.PI * f * t) + 0.3 * Math.sin(2.0 * Math.PI * f * 2.0 * t);
                double sR = Math.sin(2.0 * Math.PI * f * detune * t) + 0.3 * Math.sin(2.0 * Math.PI * f * 2.0 * detune * t);
                padL += sL * lfo;
                padR += sR * lfo;
            }
            padL = (padL / chord.length) * 0.38 * chordEnv;
            padR = (padR / chord.length) * 0.38 * chordEnv;

            // Gentle bell arpeggio every 0.5s
            double stepDur = 0.5;
            int arpIdx = (int) (t / stepDur) % arpNotes.length;
            double arpT = t % stepDur;
            double arpEnv = Math.exp(-arpT * 5.5) * Math.min(1.0, arpT / 0.015);
            double arpFreq = arpNotes[arpIdx];
            double arpSig = (Math.sin(2.0 * Math.PI * arpFreq * t) + 0.25 * Math.sin(2.0 * Math.PI * arpFreq * 2.0 * t)) * arpEnv * 0.22;

            double pan = 0.5 + 0.3 * Math.sin(2.0 * Math.PI * 0.15 * t);
            double left = (padL + arpSig * (1.0 - pan * 0.4)) * masterEnv;
            double right = (padR + arpSig * (0.6 + pan * 0.4)) * masterEnv;

            writeStereoSample(pcm, i, left, right);
        }

        saveWav(outFile, pcm);
    }

    /**
     * Track 2: Upbeat warm electronic chord progression + plucked bassline in F major.
     */
    private static void writeElectronicTrack(File outFile, double durationSec) throws IOException {
        int totalFrames = (int) (SAMPLE_RATE * durationSec);
        byte[] pcm = new byte[totalFrames * CHANNELS * 2];

        // Fmaj7 -> Dm7 -> Bbmaj7 -> C9
        double[][] chords = {
                {174.61, 220.00, 261.63, 329.63},
                {146.83, 220.00, 261.63, 349.23},
                {116.54, 174.61, 220.00, 293.66},
                {130.81, 196.00, 233.08, 293.66}
        };
        double[] bassRoots = {87.31, 73.42, 58.27, 65.41};
        double barLen = durationSec / chords.length;

        for (int i = 0; i < totalFrames; i++) {
            double t = i / SAMPLE_RATE;
            int barIdx = Math.min(chords.length - 1, (int) (t / barLen));
            double beatDur = 0.5; // 120 BPM
            double beatT = t % beatDur;
            double masterEnv = fadeEnvelope(t, durationSec, 0.3, 1.2);

            // Sidechain-style pulsing warm synth chords
            double pump = 0.35 + 0.65 * Math.min(1.0, beatT / 0.18);
            double[] chord = chords[barIdx];
            double synthL = 0.0;
            double synthR = 0.0;
            for (int n = 0; n < chord.length; n++) {
                double f = chord[n];
                // Warm filtered saw-like additive sum
                double waveL = Math.sin(2.0 * Math.PI * f * t)
                        + 0.45 * Math.sin(2.0 * Math.PI * f * 2.0 * t)
                        + 0.2 * Math.sin(2.0 * Math.PI * f * 3.0 * t);
                double waveR = Math.sin(2.0 * Math.PI * (f * 1.003) * t)
                        + 0.45 * Math.sin(2.0 * Math.PI * (f * 1.003) * 2.0 * t)
                        + 0.2 * Math.sin(2.0 * Math.PI * (f * 1.003) * 3.0 * t);
                synthL += waveL;
                synthR += waveR;
            }
            synthL = (synthL / chord.length) * 0.26 * pump;
            synthR = (synthR / chord.length) * 0.26 * pump;

            // Plucked eighth-note bass
            double eighthT = t % 0.25;
            double bassEnv = Math.exp(-eighthT * 9.0) * Math.min(1.0, eighthT / 0.008);
            double bf = bassRoots[barIdx];
            double bass = (Math.sin(2.0 * Math.PI * bf * t) + 0.4 * Math.sin(2.0 * Math.PI * bf * 2.0 * t)) * bassEnv * 0.34;

            // Bright melody lead
            double[] lead = {523.25, 587.33, 659.25, 698.46, 783.99, 698.46, 659.25, 587.33};
            int leadIdx = (int) (t / 0.5) % lead.length;
            double leadT = t % 0.5;
            double leadEnv = Math.exp(-leadT * 4.0) * Math.min(1.0, leadT / 0.01);
            double leadSig = Math.sin(2.0 * Math.PI * lead[leadIdx] * t) * leadEnv * 0.16;

            double left = (synthL + bass + leadSig * 0.85) * masterEnv;
            double right = (synthR + bass + leadSig * 1.15) * masterEnv;
            writeStereoSample(pcm, i, left, right);
        }

        saveWav(outFile, pcm);
    }

    /**
     * Track 3: Mellow Lo-Fi jazz electric piano chords with warm harmonic shimmer.
     */
    private static void writeLofiJazzTrack(File outFile, double durationSec) throws IOException {
        int totalFrames = (int) (SAMPLE_RATE * durationSec);
        byte[] pcm = new byte[totalFrames * CHANNELS * 2];

        // Rhodes-style voicings: Em9 -> A13 -> Dmaj9 -> Bm7
        double[][] chords = {
                {164.81, 196.00, 246.94, 293.66, 369.99},
                {110.00, 196.00, 246.94, 277.18, 329.63},
                {146.83, 220.00, 277.18, 329.63, 369.99},
                {123.47, 185.00, 220.00, 293.66, 369.99}
        };
        double barLen = durationSec / chords.length;

        for (int i = 0; i < totalFrames; i++) {
            double t = i / SAMPLE_RATE;
            int barIdx = Math.min(chords.length - 1, (int) (t / barLen));
            double localT = t - barIdx * barLen;
            double masterEnv = fadeEnvelope(t, durationSec, 0.5, 1.5);

            // Slight tape-wobble vibrato
            double wobble = 1.0 + 0.0018 * Math.sin(2.0 * Math.PI * 1.4 * t);
            double[] chord = chords[barIdx];

            double epL = 0.0;
            double epR = 0.0;
            for (int n = 0; n < chord.length; n++) {
                // Staggered strum onset for each note in chord
                double noteDelay = n * 0.035;
                double nt = Math.max(0.0, localT - noteDelay);
                double noteEnv = nt > 0 ? Math.exp(-nt * 0.65) * Math.min(1.0, nt / 0.02) : 0.0;
                double f = chord[n] * wobble;
                // Electric piano tine + warm fundamental
                double bell = Math.exp(-nt * 8.0) * 0.35 * Math.sin(2.0 * Math.PI * f * 3.0 * t);
                double tone = Math.sin(2.0 * Math.PI * f * t) + 0.22 * Math.sin(2.0 * Math.PI * f * 2.0 * t) + bell;
                double pan = (double) n / (chord.length - 1);
                epL += tone * noteEnv * (1.1 - pan * 0.35);
                epR += tone * noteEnv * (0.75 + pan * 0.35);
            }
            epL = (epL / chord.length) * 0.45;
            epR = (epR / chord.length) * 0.45;

            // Gentle sub-bass
            double bassEnv = Math.exp(-localT * 0.9) * Math.min(1.0, localT / 0.03);
            double bass = Math.sin(2.0 * Math.PI * (chord[0] * 0.5) * t) * bassEnv * 0.25;

            double left = (epL + bass) * masterEnv;
            double right = (epR + bass) * masterEnv;
            writeStereoSample(pcm, i, left, right);
        }

        saveWav(outFile, pcm);
    }

    private static double fadeEnvelope(double t, double total, double fadeIn, double fadeOut) {
        double in = Math.min(1.0, t / fadeIn);
        double out = Math.min(1.0, Math.max(0.0, (total - t) / fadeOut));
        return in * out;
    }

    private static void writeStereoSample(byte[] pcm, int frameIndex, double left, double right) {
        short lSample = (short) Math.max(-32767, Math.min(32767, left * 28000.0));
        short rSample = (short) Math.max(-32767, Math.min(32767, right * 28000.0));
        int idx = frameIndex * 4;
        pcm[idx] = (byte) (lSample & 0xFF);
        pcm[idx + 1] = (byte) ((lSample >> 8) & 0xFF);
        pcm[idx + 2] = (byte) (rSample & 0xFF);
        pcm[idx + 3] = (byte) ((rSample >> 8) & 0xFF);
    }

    private static void saveWav(File outFile, byte[] pcm) throws IOException {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, CHANNELS, true, false);
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pcm);
             AudioInputStream ais = new AudioInputStream(bais, format, pcm.length / format.getFrameSize())) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, outFile);
        }
    }
}
