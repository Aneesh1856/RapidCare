package com.example.healthpassport;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import java.util.Locale;

public class HelplineCommunicationService extends Service implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private String messageToSpeak;
    private Handler handler = new Handler();
    private AudioManager audioManager;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            messageToSpeak = intent.getStringExtra("speech_data");
        }
        
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        tts = new TextToSpeech(this, this);
        
        return START_NOT_STICKY;
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setLanguage(Locale.US);
            tts.setPitch(1.0f);
            
            // Standard Audio for clear Demo
            android.os.Bundle params = new android.os.Bundle();
            params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC);
            
            // Start immediately
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    speakRoutine();
                }
            }, 1000); 
        }
    }

    private void speakRoutine() {
        Log.d("HealthPassport", "HelplineService injecting into VOICE_CALL stream...");
        
        try {
            // 1. Attempt to inject audio directly into the Uplink/Downlink
            // STREAM_VOICE_CALL is the stream for phone calls.
            int maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL);
            audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, maxVol, 0);
            
            // 2. Set Mode
            audioManager.setMode(AudioManager.MODE_IN_CALL);
            
            // 3. Ensure Speakerphone is OFF (User Request)
            audioManager.setSpeakerphoneOn(false);
            
        } catch (Exception e) {
            Log.e("HealthPassport", "Audio Setup Error: " + e.getMessage());
        }

        // Speak Message
        speak(messageToSpeak);
        
        // Repeat
        handler.postDelayed(() -> speak("Repeating Data. " + messageToSpeak), 12000); 
        
        // Stop service
        handler.postDelayed(this::stopSelf, 35000);
    }
    
    private void speak(String text) {
        if (tts != null && text != null) {
             android.os.Bundle params = new android.os.Bundle();
             // CRITICAL: Play on VOICE_CALL stream
             params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_VOICE_CALL);
             params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
             tts.speak(text, TextToSpeech.QUEUE_ADD, params, null);
        }
    }

    @Override
    public void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
