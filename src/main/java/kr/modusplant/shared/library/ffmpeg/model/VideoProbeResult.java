package kr.modusplant.shared.library.ffmpeg.model;

public record VideoProbeResult(
        double durationSeconds,
        int width,
        int height,
        String videoCodec,
        long sizeBytes
) {
}
