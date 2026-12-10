package com.keyswap.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.RemoteException;
import android.view.KeyEvent;

public class KeyCaptureService extends AccessibilityService {
    public static final String ACTION_DETECTED = "com.keyswap.ACTION_DETECTED";

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        if (event == null || event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) {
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

        // Consumir la tecla original y pedir al UserService (UID shell por ADB) la simulación.
        IKeySwapService remote = MainActivity.inputService;
        if (remote == null) {
            sendStatus("Shizuku UserService no está conectado. Abre KeySwap y conecta Shizuku.");
            return true;
        }
        try {
            remote.sendKeyEvent(targetCode);
        } catch (RemoteException e) {
            sendStatus("No se pudo enviar el botón simulado: " + e.getMessage());
        }
        return true;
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
