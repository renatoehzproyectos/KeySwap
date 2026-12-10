package com.keyswap.app;

import android.view.KeyEvent;

public final class KeyCodes {
    private KeyCodes() {}
    public static String name(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_BUTTON_A: return "A / Cruz";
            case KeyEvent.KEYCODE_BUTTON_B: return "B / Círculo";
            case KeyEvent.KEYCODE_BUTTON_X: return "X / Cuadrado";
            case KeyEvent.KEYCODE_BUTTON_Y: return "Y / Triángulo";
            case KeyEvent.KEYCODE_BUTTON_L1: return "L1";
            case KeyEvent.KEYCODE_BUTTON_R1: return "R1";
            case KeyEvent.KEYCODE_BUTTON_L2: return "L2";
            case KeyEvent.KEYCODE_BUTTON_R2: return "R2";
            case KeyEvent.KEYCODE_BUTTON_THUMBL: return "L3";
            case KeyEvent.KEYCODE_BUTTON_THUMBR: return "R3";
            case KeyEvent.KEYCODE_BUTTON_START: return "Start";
            case KeyEvent.KEYCODE_BUTTON_SELECT: return "Select";
            case KeyEvent.KEYCODE_DPAD_UP: return "Cruceta ↑";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "Cruceta ↓";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "Cruceta ←";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "Cruceta →";
            default: return "Botón " + code;
        }
    }
}
