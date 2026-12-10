package com.keyswap.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.IBinder;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.text.TextUtils;

import java.util.*;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    public static volatile IKeySwapService inputService;
    private boolean userServiceBinding = false;
    private Shizuku.UserServiceArgs userServiceArgs;
    private final ServiceConnection userServiceConnection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            inputService = IKeySwapService.Stub.asInterface(binder);
            userServiceBinding = true;
            refreshShizuku();
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            inputService = null;
            userServiceBinding = false;
            refreshShizuku();
        }
    };
    private static final int SHIZUKU_REQUEST = 71;
    private static final int MODE_NONE = 0, MODE_FIRST = 1, MODE_SECOND = 2;
    private int captureMode = MODE_NONE;
    private int firstCode = -1;
    private TextView status, shizukuStatus, mappingList, captureButton;
    private final Map<Integer,Integer> mappings = new LinkedHashMap<>();
    private final Map<Integer,String> detected = new LinkedHashMap<>();
    private BroadcastReceiver receiver;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> refreshShizuku();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(11,14,22));
        getWindow().setNavigationBarColor(Color.rgb(11,14,22));
        loadMappings();
        Shizuku.addRequestPermissionResultListener(permissionListener);
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (KeyCaptureService.ACTION_DETECTED.equals(intent.getAction())) {
                    int code = intent.getIntExtra("keyCode", -1);
                    if (code >= 0) onDetected(code);
                } else if ("com.keyswap.STATUS".equals(intent.getAction())) {
                    Toast.makeText(MainActivity.this, intent.getStringExtra("message"), Toast.LENGTH_LONG).show();
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(KeyCaptureService.ACTION_DETECTED);
        filter.addAction("com.keyswap.STATUS");
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
        render();
        refreshShizuku();
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = dp(top); return p;
    }
    private Button button(String text, int color) {
        Button b = new Button(this); b.setText(text); b.setTextColor(Color.WHITE); b.setTextSize(14);
        b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD); b.setBackground(shape(color, 16)); return b;
    }

    private void render() {
        int white = Color.WHITE, muted = 0xffa6afc2, panel = 0xff171e2d, purple = 0xff8172f5;
        LinearLayout root = column();
        root.setPadding(dp(22), dp(22), dp(22), dp(24));
        root.setBackgroundColor(0xff0b0e16);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.addView(root); setContentView(scroll);

        TextView brand = label("●  KEYSWAP", 13, 0xffa99cff); brand.setTypeface(null, Typeface.BOLD); root.addView(brand);
        TextView title = label("Tu mando.\\nTus reglas.", 34, white); title.setTypeface(null, Typeface.BOLD); root.addView(title, lp(-1,-2,18));
        root.addView(label("Reasigna botones de tu control Bluetooth.", 14, muted), lp(-1,-2,8));

        LinearLayout connection = column(); connection.setPadding(dp(17),dp(17),dp(17),dp(17)); connection.setBackground(shape(panel,20)); root.addView(connection,lp(-1,-2,25));
        TextView cap = label("CONFIGURACIÓN SIN ROOT",12,0xffa99cff); cap.setTypeface(null,Typeface.BOLD); connection.addView(cap);
        shizukuStatus = label("Comprobando Shizuku…",15,white); connection.addView(shizukuStatus,lp(-1,-2,10));
        Button shizuku = button("Configurar Shizuku",0xff30394e); connection.addView(shizuku,lp(-1,dp(50),12));
        shizuku.setOnClickListener(v -> {
            if (!Shizuku.pingBinder()) {
                new AlertDialog.Builder(this).setTitle("Primero inicia Shizuku")
                    .setMessage("Instala Shizuku desde su fuente oficial, inicia el servicio mediante Depuración inalámbrica y vuelve aquí. No necesita root.")
                    .setPositiveButton("Abrir opciones de desarrollador", (d,w) -> startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)))
                    .setNegativeButton("Cerrar",null).show();
            } else if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(SHIZUKU_REQUEST);
            } else refreshShizuku();
        });

        LinearLayout capture = column(); capture.setPadding(dp(17),dp(17),dp(17),dp(17)); capture.setBackground(shape(panel,20)); root.addView(capture,lp(-1,-2,16));
        TextView heading = label("DETECTAR BOTONES",12,muted); heading.setTypeface(null,Typeface.BOLD); capture.addView(heading);
        status = label("Conecta tu mando Bluetooth y empieza.",16,white); capture.addView(status,lp(-1,-2,12));
        captureButton = button("⌖   Detectar acción del control conectado por Bluetooth",purple);
        capture.addView(captureButton,lp(-1,dp(58),16));
        captureButton.setOnClickListener(v -> startCapture());
        TextView tip = label("Pulsa un botón físico. Después pulsa el botón al que quieres cambiarlo.",12,muted);
        capture.addView(tip,lp(-1,-2,10));

        TextView section = label("TUS INTERCAMBIOS",13,muted); section.setTypeface(null,Typeface.BOLD); root.addView(section,lp(-1,-2,26));
        mappingList = label("",15,white); mappingList.setPadding(dp(16),dp(15),dp(16),dp(15)); mappingList.setBackground(shape(panel,18)); root.addView(mappingList,lp(-1,-2,12));
        Button clear = button("Borrar todos los intercambios",0xff30394e); root.addView(clear,lp(-1,dp(48),12));
        clear.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("¿Eliminar todas las reasignaciones?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{mappings.clear();saveMappings();updateMappings();}).show());

        TextView warning = label("IMPORTANTE",12,0xffffc66d); warning.setTypeface(null,Typeface.BOLD); root.addView(warning,lp(-1,-2,24));
        root.addView(label("KeySwap usa Shizuku + Accesibilidad para intentar filtrar y simular eventos globales sin root. Algunos juegos pueden ignorar eventos simulados o no exponer todos los botones. La compatibilidad depende del mando, Android y el juego.",12,muted),lp(-1,-2,7));
        updateMappings();
    }

    private void refreshShizuku() {
        if (shizukuStatus == null) return;
        if (!Shizuku.pingBinder()) {
            inputService = null;
            shizukuStatus.setText("Shizuku desconectado · inicia el servicio ADB");
            return;
        }
        if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            shizukuStatus.setText("Shizuku detectado · falta conceder permiso");
            return;
        }
        if (inputService != null) {
            shizukuStatus.setText("● Shizuku conectado · servicio shell listo (sin root)");
            return;
        }
        shizukuStatus.setText("Shizuku autorizado · iniciando servicio shell…");
        if (!userServiceBinding) {
            try {
                userServiceArgs = new Shizuku.UserServiceArgs(
                        new ComponentName(getApplicationContext(), PrivilegedInputService.class))
                        .daemon(false)
                        .processNameSuffix("keyswitch")
                        .version(1);
                userServiceBinding = true;
                Shizuku.bindUserService(userServiceArgs, userServiceConnection);
            } catch (Exception e) {
                userServiceBinding = false;
                shizukuStatus.setText("No se pudo iniciar UserService: " + e.getMessage());
            }
        }
    }

        private void startCapture() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this,"Configura y autoriza Shizuku primero.",Toast.LENGTH_LONG).show(); return;
        }
        captureMode = MODE_FIRST; firstCode = -1;
        status.setText("PASO 1/2 · Pulsa el botón que quieres cambiar…");
        captureButton.setText("ESPERANDO BOTÓN…");
    }

    private void onDetected(int code) {
        detected.put(code, KeyCodes.name(code));
        if (captureMode == MODE_FIRST) {
            firstCode = code; captureMode = MODE_SECOND;
            status.setText("Detectado " + KeyCodes.name(code) + ". Ahora pulsa el botón de destino…");
            captureButton.setText("ESPERANDO EL SEGUNDO BOTÓN…");
        } else if (captureMode == MODE_SECOND) {
            if (code == firstCode) { status.setText("Ese es el mismo botón. Pulsa otro distinto."); return; }
            mappings.put(firstCode, code);
            mappings.put(code, firstCode);
            saveMappings();
            captureMode = MODE_NONE;
            status.setText("Intercambio creado: " + KeyCodes.name(firstCode) + " ⇄ " + KeyCodes.name(code));
            captureButton.setText("⌖   Detectar acción del control conectado por Bluetooth");
            updateMappings();
            Toast.makeText(this,"Intercambio bidireccional guardado",Toast.LENGTH_SHORT).show();
        }
    }

    private void updateMappings() {
        if (mappingList == null) return;
        if (mappings.isEmpty()) { mappingList.setText("Aún no tienes intercambios.\n\nPulsa «Detectar acción» para crear el primero."); return; }
        StringBuilder out = new StringBuilder();
        Set<String> seen = new HashSet<>();
        for (Map.Entry<Integer,Integer> e : mappings.entrySet()) {
            int a=e.getKey(), b=e.getValue(); String pair=Math.min(a,b)+":"+Math.max(a,b);
            if (seen.add(pair)) out.append("●   ").append(KeyCodes.name(a)).append("     ⇄     ").append(KeyCodes.name(b)).append("\n");
        }
        mappingList.setText(out.toString());
    }

    private void saveMappings() {
        android.content.SharedPreferences.Editor edit = getSharedPreferences("keys",MODE_PRIVATE).edit().clear();
        for (Map.Entry<Integer,Integer> e : mappings.entrySet()) edit.putInt("map_"+e.getKey(),e.getValue());
        edit.apply();
    }
    private void loadMappings() {
        Map<String,?> all=getSharedPreferences("keys",MODE_PRIVATE).getAll();
        for (Map.Entry<String,?> e:all.entrySet()) if(e.getKey().startsWith("map_") && e.getValue() instanceof Integer) {
            try { mappings.put(Integer.parseInt(e.getKey().substring(4)),(Integer)e.getValue()); } catch(Exception ignored) {}
        }
    }

    @Override protected void onResume() { super.onResume(); refreshShizuku(); }
    @Override protected void onDestroy() {
        if (receiver != null) unregisterReceiver(receiver);
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }
}
