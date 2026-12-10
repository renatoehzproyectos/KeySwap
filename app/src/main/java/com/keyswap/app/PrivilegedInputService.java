package com.keyswap.app;

import android.os.RemoteException;

/**
 * Shizuku UserService: runs as Android shell (UID 2000) when Shizuku is
 * started with Wireless debugging. It does not request or require root.
 */
public class PrivilegedInputService extends IKeySwapService.Stub {
    public PrivilegedInputService() {}

    @Override
    public void sendKeyEvent(int keyCode) throws RemoteException {
        if (keyCode < 0 || keyCode > 300) {
            throw new RemoteException("Código de tecla inválido: " + keyCode);
        }
        try {
            Process process = new ProcessBuilder(
                    "input", "keyevent", String.valueOf(keyCode)
            ).redirectErrorStream(true).start();
            int result = process.waitFor();
            if (result != 0) {
                throw new RemoteException("El comando input terminó con código " + result);
            }
        } catch (java.io.IOException e) {
            throw new RemoteException("No se pudo ejecutar input keyevent: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RemoteException("La simulación fue interrumpida");
        }
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
