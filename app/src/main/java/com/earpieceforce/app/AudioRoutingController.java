package com.earpieceforce.app;

import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;

/**
 * Uses only public communication-audio APIs. The framework—not this app—chooses whether media
 * streams owned by other apps follow a communication route on a particular device.
 */
final class AudioRoutingController {
    private final AudioManager audioManager;

    AudioRoutingController(AudioManager audioManager) {
        this.audioManager = audioManager;
    }

    Result requestCommunicationEarpiece() {
        try {
            audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
            boolean modeReported = audioManager.getMode() == AudioManager.MODE_IN_COMMUNICATION;

            if (RoutePolicy.supportsExplicitCommunicationDevice(Build.VERSION.SDK_INT)) {
                AudioDeviceInfo earpiece = findAvailableEarpiece();
                if (earpiece == null) {
                    return new Result(modeReported, false,
                            "Communication mode was requested, but Android did not list a built-in earpiece as an available communication device.");
                }
                boolean accepted = audioManager.setCommunicationDevice(earpiece);
                return new Result(modeReported, accepted, accepted
                        ? "Earpiece request accepted for communication audio. This is not an override for YouTube or other apps' media."
                        : "Android rejected the earpiece request. The device audio policy remains in control.");
            }

            // Android 11 has no public explicit earpiece-selection API. This is only a legacy
            // communication-route preference; it cannot promise earpiece or media-app routing.
            audioManager.setSpeakerphoneOn(false);
            boolean speakerphoneOff = !audioManager.isSpeakerphoneOn();
            return new Result(modeReported, speakerphoneOff, speakerphoneOff
                    ? "Android 11 fallback requested speakerphone OFF. The system may select the earpiece for communication audio; other-app media remains unverified."
                    : "Android did not report speakerphone OFF, so the communication-route preference was not confirmed.");
        } catch (SecurityException | IllegalArgumentException exception) {
            return new Result(false, false,
                    "Android blocked the routing request: " + exception.getClass().getSimpleName() + ".");
        }
    }

    void restore(int previousMode, boolean previousSpeakerphoneOn) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice();
            }
            audioManager.setSpeakerphoneOn(previousSpeakerphoneOn);
            // MODE_IN_CALL belongs to the telephony app. Never attempt to set it, even while
            // restoring a snapshot taken when a genuine cellular call was already underway.
            if (previousMode != AudioManager.MODE_IN_CALL) {
                audioManager.setMode(previousMode);
            }
        } catch (SecurityException | IllegalArgumentException ignored) {
            // We must not crash while trying to restore settings during service shutdown.
        }
    }

    private AudioDeviceInfo findAvailableEarpiece() {
        for (AudioDeviceInfo device : audioManager.getAvailableCommunicationDevices()) {
            if (device.getType() == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) {
                return device;
            }
        }
        return null;
    }

    static final class Result {
        final boolean modeReported;
        final boolean routeAccepted;
        final String explanation;

        Result(boolean modeReported, boolean routeAccepted, String explanation) {
            this.modeReported = modeReported;
            this.routeAccepted = routeAccepted;
            this.explanation = explanation;
        }
    }
}

