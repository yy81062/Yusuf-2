package com.yusuf.kuranikerim;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.Locale;
import java.util.Set;

@CapacitorPlugin(name = "HafizPlayer")
public class HafizPlayerPlugin extends Plugin {
    public static HafizPlayerPlugin instance;
    public static volatile boolean playing = false;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private Runnable ttsPending;

    @Override
    public void load() {
        instance = this;
    }

    @PluginMethod
    public void requestNotif(PluginCall call) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(getContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(getActivity(), new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7001);
            }
        } catch (Exception e) {}
        call.resolve();
    }

    @PluginMethod
    public void battery(PluginCall call) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
                String pkg = getContext().getPackageName();
                if (pm != null && !pm.isIgnoringBatteryOptimizations(pkg)) {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + pkg));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    getContext().startActivity(i);
                }
            }
        } catch (Exception e) {}
        call.resolve();
    }

    @PluginMethod
    public void update(PluginCall call) {
        String title = call.getString("title", "Kur'an-ı Kerim");
        String text = call.getString("text", "");
        Boolean pl = call.getBoolean("playing", false);
        playing = pl != null && pl;
        Intent i = new Intent(getContext(), HafizPlayerService.class);
        i.setAction(HafizPlayerService.ACTION_UPDATE);
        i.putExtra("title", title);
        i.putExtra("text", text);
        i.putExtra("playing", playing);
        try {
            ContextCompat.startForegroundService(getContext(), i);
        } catch (Exception e) {}
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        playing = false;
        try {
            getContext().stopService(new Intent(getContext(), HafizPlayerService.class));
        } catch (Exception e) {}
        call.resolve();
    }

    private void withTts(final Runnable r) {
        if (tts != null && ttsReady) {
            r.run();
            return;
        }
        ttsPending = r;
        if (tts != null) return;
        tts = new TextToSpeech(getContext().getApplicationContext(), new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                ttsReady = (status == TextToSpeech.SUCCESS);
                if (ttsReady) {
                    try {
                        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                            @Override
                            public void onStart(String utteranceId) {}
                            @Override
                            public void onDone(String utteranceId) {
                                JSObject o = new JSObject();
                                o.put("id", utteranceId);
                                notifyListeners("maleDone", o);
                            }
                            @Override
                            public void onError(String utteranceId) {
                                JSObject o = new JSObject();
                                o.put("id", utteranceId);
                                notifyListeners("maleDone", o);
                            }
                        });
                    } catch (Exception e) {}
                }
                Runnable p = ttsPending;
                ttsPending = null;
                if (p != null) p.run();
            }
        });
    }

    private void selectFixedMaleVoice() {
        try {
            tts.setLanguage(new Locale("tr", "TR"));
            Set<Voice> voices = tts.getVoices();
            if (voices != null) {
                Voice best = null;
                for (Voice v : voices) {
                    if (v.getLocale() != null && "tr".equalsIgnoreCase(v.getLocale().getLanguage())) {
                        String n = v.getName().toLowerCase();
                        if (n.contains("male") || n.contains("erkek") || n.contains("b")) {
                            best = v;
                            break;
                        }
                        if (best == null) best = v;
                    }
                }
                if (best != null) tts.setVoice(best);
            }
        } catch (Exception e) {}
    }

    @PluginMethod
    public void speakMale(PluginCall call) {
        final String text = call.getString("text", "");
        final String id = call.getString("id", "m:0");
        Float rf = call.getFloat("rate", 1f);
        final float rate = rf == null ? 1f : rf;
        call.resolve();
        getBridge().executeOnMainThread(new Runnable() {
            @Override
            public void run() {
                withTts(new Runnable() {
                    @Override
                    public void run() {
                        if (!ttsReady || text == null || text.isEmpty()) return;
                        try {
                            selectFixedMaleVoice();
                            tts.setSpeechRate(rate);
                            tts.setPitch(0.78f);
                            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id);
                        } catch (Exception e) {}
                    }
                });
            }
        });
    }

    @PluginMethod
    public void ttsStop(PluginCall call) {
        try {
            if (tts != null) tts.stop();
        } catch (Exception e) {}
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
            }
        } catch (Exception e) {}
    }

    public void emit(String action) {
        JSObject o = new JSObject();
        o.put("a", action);
        notifyListeners("action", o);
    }
}
