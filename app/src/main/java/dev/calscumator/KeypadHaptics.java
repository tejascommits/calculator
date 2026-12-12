package dev.calscumator;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

final class KeypadHaptics {
    enum Intensity {
        LOW("Low", 11, 88),
        MEDIUM("Medium", 18, 160),
        HIGH("High", 27, 255);

        final String label;
        final VibrationEffect adjustablePulse;
        final VibrationEffect fixedAmplitudePulse;

        Intensity(String label, int durationMs, int amplitude) {
            this.label = label;
            adjustablePulse = VibrationEffect.createOneShot(durationMs, amplitude);
            fixedAmplitudePulse = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE);
        }
    }

    static void pulse(Context context, Intensity intensity) {
        Vibrator vibrator = context.getSystemService(Vibrator.class);
        if (vibrator == null || !vibrator.hasVibrator()) return;
        VibrationEffect effect = vibrator.hasAmplitudeControl()
                ? intensity.adjustablePulse : intensity.fixedAmplitudePulse;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes touch = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH);
            vibrator.vibrate(effect, touch);
        } else {
            AudioAttributes touch = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            vibrator.vibrate(effect, touch);
        }
    }
}
