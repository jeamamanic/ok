package com.example.mivolumen;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final String[] names = {"Multimedia", "Llamadas", "Timbre", "Notificaciones", "Alarma"};
    private final int[] streams = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_VOICE_CALL,
            AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM};
    private final SeekBar[] bars = new SeekBar[5];
    private AudioManager audio;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        prefs = getSharedPreferences("perfiles", MODE_PRIVATE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad * 2, pad, pad);

        TextView title = new TextView(this);
        title.setText("Mi Volumen");
        title.setTextSize(28);
        title.setPadding(0, 0, 0, pad);
        box.addView(title);

        for (int i = 0; i < streams.length; i++) {
            final int stream = streams[i];
            TextView label = new TextView(this);
            label.setText(names[i]);
            label.setTextSize(18);
            box.addView(label);
            bars[i] = new SeekBar(this);
            bars[i].setMax(audio.getStreamMaxVolume(stream));
            bars[i].setPadding(pad, pad / 2, pad, pad);
            bars[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                    if (fromUser) setVolume(stream, value);
                }
                public void onStartTrackingTouch(SeekBar s) { }
                public void onStopTrackingTouch(SeekBar s) { refresh(); }
            });
            box.addView(bars[i]);
        }

        TextView help = new TextView(this);
        help.setText("Toca un perfil para aplicarlo. Mantén presionado para guardar los volúmenes actuales.");
        box.addView(help);

        for (final String profile : new String[]{"Casa", "Trabajo", "Noche"}) {
            Button b = new Button(this);
            b.setText(profile);
            b.setOnClickListener(v -> apply(profile));
            b.setOnLongClickListener(v -> { save(profile); return true; });
            box.addView(b);
        }

        Button permission = new Button(this);
        permission.setText("Permitir acceso a No molestar");
        permission.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
        box.addView(permission);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < streams.length; i++) {
            bars[i].setProgress(audio.getStreamVolume(streams[i]));
        }
    }

    private boolean setVolume(int stream, int value) {
        try {
            audio.setStreamVolume(stream, value, 0);
            return true;
        } catch (SecurityException e) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            toast(nm.isNotificationPolicyAccessGranted()
                    ? "El sistema no permite este cambio"
                    : "Activa el acceso a No molestar");
            return false;
        }
    }

    private void save(String profile) {
        SharedPreferences.Editor editor = prefs.edit();
        for (int stream : streams) {
            editor.putInt(profile + stream, audio.getStreamVolume(stream));
        }
        editor.apply();
        toast("Perfil " + profile + " guardado");
    }

    private void apply(String profile) {
        if (!prefs.contains(profile + streams[0])) {
            toast("Primero mantén presionado para guardar");
            return;
        }
        boolean ok = true;
        for (int stream : streams) {
            ok &= setVolume(stream, prefs.getInt(profile + stream, 0));
        }
        refresh();
        if (ok) toast("Perfil " + profile + " aplicado");
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
