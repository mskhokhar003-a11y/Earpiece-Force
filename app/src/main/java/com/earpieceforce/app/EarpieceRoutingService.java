package com.earpieceforce.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;

/** Holds a visible, temporary communication-mode request while the user tests another app. */
public final class EarpieceRoutingService extends Service {
    static final String ACTION_ENABLE = "com.earpieceforce.app.ENABLE";
    static final String ACTION_DISABLE = "com.earpieceforce.app.DISABLE";

    private static final String CHANNEL_ID = "routing_test_active";
    private static final int NOTIFICATION_ID = 1001;

    private static volatile boolean routingActive;

    private AudioManager audioManager;
    private AudioRoutingController controller;
    private boolean active;
    private int previousMode;
    private boolean previousSpeakerphoneOn;

    @Override
    public void onCreate() {
        super.onCreate();
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        controller = new AudioRoutingController(audioManager);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_DISABLE.equals(action)) {
            disableAndStop();
            return START_NOT_STICKY;
        }
        enableIfNeeded();
        return START_NOT_STICKY;
    }

    private void enableIfNeeded() {
        if (active) {
            return;
        }

        // Never alters stream volumes, microphone state, phone state, or privileged telephony APIs.
        previousMode = audioManager.getMode();
        previousSpeakerphoneOn = audioManager.isSpeakerphoneOn();
        AudioRoutingController.Result result = controller.requestCommunicationEarpiece();
        active = true;
        routingActive = true;

        String status = result.modeReported
                ? getString(R.string.status_enabled)
                : getString(R.string.status_mode_not_confirmed);
        RoutingStateStore.save(this, true, status, result.explanation,
                getString(R.string.system_wide_waiting_for_test));
        startForeground(NOTIFICATION_ID, buildNotification());
        announceStateChanged();
    }

    private void disableAndStop() {
        if (active) {
            controller.restore(previousMode, previousSpeakerphoneOn);
            active = false;
            routingActive = false;
        }
        RoutingStateStore.save(this, false, getString(R.string.status_disabled),
                getString(R.string.route_restored), RoutingStateStore.read(this).systemWide);
        announceStateChanged();
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (active) {
            controller.restore(previousMode, previousSpeakerphoneOn);
            active = false;
            routingActive = false;
            RoutingStateStore.save(this, false, getString(R.string.status_disabled),
                    getString(R.string.route_restored), RoutingStateStore.read(this).systemWide);
            announceStateChanged();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    static boolean isRoutingActive() {
        return routingActive;
    }

    private Notification buildNotification() {
        Intent disableIntent = new Intent(this, EarpieceRoutingService.class).setAction(ACTION_DISABLE);
        PendingIntent disablePendingIntent = PendingIntent.getService(this, 1, disableIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(this, 2, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(getString(R.string.notification_text))
                .setContentIntent(openPendingIntent)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel,
                        getString(R.string.disable), disablePendingIntent).build())
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.notification_channel_description));
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    private void announceStateChanged() {
        Intent update = new Intent(RoutingStateStore.ACTION_STATUS_CHANGED);
        update.setPackage(getPackageName());
        sendBroadcast(update);
    }
}
