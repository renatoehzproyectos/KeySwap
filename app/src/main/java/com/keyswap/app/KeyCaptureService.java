package com.keyswap.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.KeyEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;

import rikka.shizuku.Shizuku;

public class KeyCaptureService extends AccessibilityService {
    public static final String ACTION_DETECTED = "com.keyswap.ACTION_DETECTED";

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        if (event == null) return false;

        // Emitir una sola detección por pulsación; no capturar la repetición al mantener.
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) {
            return false;
        }

        int sourceCode = event.getKeyCode();
        Intent detected = new Intent(ACTION_DETECTED);
        detected.setPackage(getPackageName());
        detected.putExtra("keyCode", sourceCode);
        sendBroadcast(detected);

        SharedPreferences prefs = getSharedPreferences("keys", MODE_PRIVATE);
        int targetCode = prefs.getInt("map_" + sourceCode, -1);
        if (targetCode == -1) return false;

        // El evento original se consume. Shizuku ejecuta la inyección como shell,
        // sin root, después de que el usuario inicia Shizuku mediante depuración inalámbrica.
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            sendStatus("Shizuku no está conectado o no tiene permiso.");
            return true;
        }

        try {
            String keyName = "KEYCODE_" + KeyEvent.keyCodeToString(targetCode)
                    .replace("KEYCODE_", "");
            Process process = Shizuku.newProcess(
                    new String[]{"sh", "-c", "input keyevent " + targetCode},
                    null,
                    null
            );
            new Thread(() -> {
                try {
                    int result = process.waitFor();
                    if (result != 0) sendStatus("Android no aceptó el botón simulado (" + result + ").");
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }).start();
            return true;
        } catch (Exception e) {
            sendStatus("No se pudo simular el botón: " + e.getMessage());
            return true;
        }
    }

    private void sendStatus(String message) {
        Intent i = new Intent("com.keyswap.STATUS");
        i.setPackage(getPackageName());
        i.putExtra("message", message);
        sendBroadcast(i);
    }

    @Override public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
}
