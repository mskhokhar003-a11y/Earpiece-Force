package com.earpieceforce.app;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** UI for the route request and for recording a human physical-output test result. */
public final class MainActivity extends Activity {
    private AudioManager audioManager;
    private TextView statusView;
    private TextView routeView;
    private TextView systemWideView;
    private TextView deviceListView;
    private Button enableButton;
    private Button disableButton;
    private Button heardButton;
    private Button notHeardButton;
    private boolean receiverRegistered;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            renderState();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        statusView = findViewById(R.id.status_value);
        routeView = findViewById(R.id.route_value);
        systemWideView = findViewById(R.id.system_wide_value);
        deviceListView = findViewById(R.id.device_list);
        enableButton = findViewById(R.id.enable_button);
        disableButton = findViewById(R.id.disable_button);
        heardButton = findViewById(R.id.heard_button);
        notHeardButton = findViewById(R.id.not_heard_button);

        enableButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startRoutingService(EarpieceRoutingService.ACTION_ENABLE);
            }
        });
        disableButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startRoutingService(EarpieceRoutingService.ACTION_DISABLE);
            }
        });
        heardButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                RoutingStateStore.saveSystemWideObservation(MainActivity.this,
                        getString(R.string.system_wide_heard));
                renderState();
            }
        });
        notHeardButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                RoutingStateStore.saveSystemWideObservation(MainActivity.this,
                        getString(R.string.system_wide_not_heard));
                renderState();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(RoutingStateStore.ACTION_STATUS_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, filter);
        }
        receiverRegistered = true;
        renderState();
    }

    @Override
    protected void onStop() {
        if (receiverRegistered) {
            unregisterReceiver(stateReceiver);
            receiverRegistered = false;
        }
        super.onStop();
    }

    private void startRoutingService(String action) {
        if (EarpieceRoutingService.ACTION_ENABLE.equals(action)
                && audioManager.getMode() == AudioManager.MODE_IN_CALL) {
            RoutingStateStore.save(this, false, getString(R.string.status_real_call_active),
                    getString(R.string.route_real_call_active), getString(R.string.system_wide_idle));
            renderState();
            return;
        }
        Intent intent = new Intent(this, EarpieceRoutingService.class).setAction(action);
        // Disabling is initiated from a visible activity; it does not need to create a new FGS.
        if (EarpieceRoutingService.ACTION_DISABLE.equals(action)) {
            startService(intent);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void renderState() {
        RoutingStateStore.Snapshot state = RoutingStateStore.read(this);
        if (state.enabled && !EarpieceRoutingService.isRoutingActive()) {
            // A force-stop can prevent onDestroy. Do not leave the UI claiming a request remains
            // active after this app has been started in a fresh process.
            RoutingStateStore.save(this, false, getString(R.string.status_service_not_running),
                    getString(R.string.route_service_not_running), state.systemWide);
            state = RoutingStateStore.read(this);
        }
        statusView.setText(state.status);
        routeView.setText(state.route);
        systemWideView.setText(state.systemWide);
        enableButton.setEnabled(!state.enabled);
        disableButton.setEnabled(state.enabled);
        heardButton.setEnabled(state.enabled);
        notHeardButton.setEnabled(state.enabled);
        deviceListView.setText(buildDiagnostics());
    }

    private String buildDiagnostics() {
        List<String> items = new ArrayList<>();
        items.add("Current audio mode: " + describeMode(audioManager.getMode()));
        items.add("Speakerphone reported: " + (audioManager.isSpeakerphoneOn() ? "ON" : "OFF"));
        items.add("Detected output devices:");

        AudioDeviceInfo[] devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        if (devices.length == 0) {
            items.add("• none reported");
        } else {
            for (AudioDeviceInfo device : devices) {
                CharSequence productName = device.getProductName();
                String name = productName == null ? "" : productName.toString();
                items.add("• " + describeDevice(device.getType())
                        + (name.isEmpty() ? "" : " — " + name));
            }
        }
        return joinLines(items);
    }

    private String describeMode(int mode) {
        switch (mode) {
            case AudioManager.MODE_NORMAL:
                return "NORMAL";
            case AudioManager.MODE_RINGTONE:
                return "RINGTONE";
            case AudioManager.MODE_IN_CALL:
                return "IN CALL";
            case AudioManager.MODE_IN_COMMUNICATION:
                return "IN COMMUNICATION";
            default:
                return "UNKNOWN (" + mode + ")";
        }
    }

    private String describeDevice(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE:
                return "Built-in earpiece";
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER:
                return "Built-in loudspeaker";
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                return "Wired headphones";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                return "Wired headset";
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                return "Bluetooth A2DP";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                return "Bluetooth SCO";
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET:
                return "USB audio";
            default:
                return "Audio device type " + type;
        }
    }

    private String joinLines(List<String> lines) {
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(line);
        }
        return builder.toString();
    }
}
