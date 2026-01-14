package com.example.healthpassport;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class AiVoiceActivity extends Activity {

    private TextToSpeech tts;
    private SpeechRecognizer speechRecognizer;
    private TextView tvStatus, tvLiveText;
    private Button btnCancel;
    private String targetNumber = "";
    private boolean isListening = false;

    // Timer implementation
    private TextView tvTimer;
    private android.os.Handler timerHandler = new android.os.Handler();
    private long startTime = 0;
    private Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            long millis = System.currentTimeMillis() - startTime;
            int seconds = (int) (millis / 1000);
            int minutes = seconds / 60;
            seconds = seconds % 60;
            tvTimer.setText(String.format("%02d:%02d", minutes, seconds));
            timerHandler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_voice);

        tvStatus = findViewById(R.id.tvStatus);
        tvLiveText = findViewById(R.id.tvLiveText);
        tvTimer = findViewById(R.id.tvTimer); // Need to add this to XML
        btnCancel = findViewById(R.id.btnCancel);

        // Get target number from Intent
        targetNumber = getIntent().getStringExtra("target_number");

        // Start Call Timer
        startTime = System.currentTimeMillis();
        timerHandler.postDelayed(timerRunnable, 0);

        // Initialize TTS
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(Locale.US);
                    // Add small delay to let the "Call" connect visually
                    new android.os.Handler().postDelayed(() -> startAiInteraction(), 1000);
                } else {
                    Toast.makeText(AiVoiceActivity.this, "TTS Init Failed", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                endCall();
            }
        });
    }

    private void endCall() {
        if (speechRecognizer != null) speechRecognizer.destroy();
        if (tts != null) tts.stop();
        timerHandler.removeCallbacks(timerRunnable);
        finish();
    }

    private void startAiInteraction() {
        speak("Health Passport Emergency. Please state your condition.");
        
        tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {}

            @Override
            public void onDone(String utteranceId) {
                runOnUiThread(() -> startListening());
            }

            @Override
            public void onError(String utteranceId) {}
        });
    }

    private void speak(String text) {
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "AI_PROMPT");
        }
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 100);
            return;
        }

        runOnUiThread(() -> tvStatus.setText("Listening..."));
        
        if (speechRecognizer == null) {
             speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
             initSpeechListener();
        }
        
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

        speechRecognizer.startListening(intent);
    }

    private void initSpeechListener() {
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {}
            @Override
            public void onBeginningOfSpeech() {
                tvStatus.setText("Listening...");
            }
            @Override
            public void onRmsChanged(float rmsdB) {}
            @Override
            public void onBufferReceived(byte[] buffer) {}
            @Override
            public void onEndOfSpeech() {
                tvStatus.setText("Processing...");
            }
            @Override
            public void onError(int error) {
                // Handle Error 7 (No Match) and 6 (Timeout) by retrying
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    tvStatus.setText("Listening...");
                    speechRecognizer.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH));
                } else {
                    tvStatus.setText("Error: " + error);
                    // Optional: Auto-retry even on other errors after a delay?
                }
            }
            @Override
            public void onResults(Bundle results) {
                ArrayList<String> data = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (data != null && !data.isEmpty()) {
                    String spokenText = data.get(0);
                    tvLiveText.setText(spokenText);
                    processAndSend(spokenText);
                }
            }
            @Override
            public void onPartialResults(Bundle partialResults) {
                ArrayList<String> data = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (data != null && !data.isEmpty()) {
                    tvLiveText.setText(data.get(0));
                }
            }
            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
             startListening();
        } else {
             Toast.makeText(this, "Permission Required for AI", Toast.LENGTH_SHORT).show();
             endCall();
        }
    }
    
    private void processAndSend(String spokenEmergency) {
        // 1. STOP LISTENING IMMEDIATELY (Release Module)
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }

        tvStatus.setText("Sending Help...");
        speak("Dispatching units. Ending call."); // Short confirmation

        // FETCH DATA (Copied from CallReceiver Logic)
        SharedPreferences prefs = getSharedPreferences("HealthInfo", MODE_PRIVATE);
        String name = prefs.getString("name", "Unknown");
        String age = prefs.getString("age", "N/A");
        String gender = prefs.getString("gender", "N/A"); // NEW
        String blood = prefs.getString("blood", "Unknown");
        String allergies = prefs.getString("allergies", "None");
        String meds = prefs.getString("meds", "None");
        String emergencyContact = prefs.getString("emergency_contact", "");
        String lat = prefs.getString("lat", "");
        String lng = prefs.getString("long", "");

        String locationStr = "";
        if (!lat.isEmpty() && !lng.isEmpty()) {
             locationStr = "Loc: https://maps.google.com/?q=" + lat + "," + lng;
        }

        // Construct Message with AI TRANSCRIPT
        String smsBody = "Condition: " + spokenEmergency + "\n" +
                "Patient: " + name + "\n" +
                "Age: " + age + " (" + gender.trim() + ")\n" + // Trimmed Gender
                "Blood: " + blood + "\n" +
                "Allergies: " + allergies + "\n" +
                "Meds: " + meds + "\n" +
                "SOS Contact: " + emergencyContact + "\n" +
                locationStr;

        // 5. Send Backup SMS
        try {
            SmsManager smsManager = SmsManager.getDefault();
            ArrayList<String> parts = smsManager.divideMessage(smsBody);
            
            if (targetNumber != null && !targetNumber.isEmpty()) {
                smsManager.sendMultipartTextMessage(targetNumber, null, parts, null, null);
            }
            // Helpline SMS backup
            smsManager.sendMultipartTextMessage("9867531323", null, parts, null, null);
            
            // Notify Guardian
            if (!emergencyContact.isEmpty()) {
                 String guardianBody = "ALERT: Handset owner reported emergency: \"" + spokenEmergency + "\". Sent to " + targetNumber + ".\n" + locationStr;
                 ArrayList<String> gParts = smsManager.divideMessage(guardianBody);
                 smsManager.sendMultipartTextMessage(emergencyContact, null, gParts, null, null);
            }

            Toast.makeText(this, "Emergency Protocol Initiated", Toast.LENGTH_SHORT).show();
            
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 6. SERVERLESS PROTOCOL (Direct to Twilio)
        // No Laptop Server needed. The App talks directly to the Twilio API.
        
        tvStatus.setText("Contacting Cloud API...");
        
        final String debugGender = gender; // Capture for lambda
        runOnUiThread(() -> Toast.makeText(AiVoiceActivity.this, "AI Detects Gender: " + debugGender, Toast.LENGTH_SHORT).show());
        
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String TWILIO_SID = "YOUR_TWILIO_SID";
                    String TWILIO_TOKEN = "YOUR_TWILIO_AUTH_TOKEN";
                    String TWILIO_NUMBER = "+17179707491"; 
                    String TARGET_NUMBER = "+919867531323";
                    
                    String urlStr = "https://api.twilio.com/2010-04-01/Accounts/" + TWILIO_SID + "/Calls.json";
                    
                    // Construct Voice XML (TwiML)
                    // Determine Pronouns
                    String pSub = "he"; // Subject
                    String pPos = "his"; // Possessive
                    
                    // Robust check: trim whitespace, check for F/Female/Woman/Girl
                    if (gender != null) {
                        String g = gender.trim().toLowerCase();
                        if (g.equals("f") || g.equals("female") || g.contains("woman") || g.contains("girl") || g.equals("she")) {
                            pSub = "she";
                            pPos = "her";
                        }
                    }
                    
                    android.util.Log.d("HealthPassport", "AI Pronouns: " + pSub + "/" + pPos + " (Raw: " + gender + ")");

                    // Construct Voice XML (TwiML) - Humanized
                    String twimlResponse = "<Response><Say voice=\"Polly.Joanna\" language=\"en-US\">" +
                            "Hello. This is a priority emergency report from the Health Passport System. " +
                            "We have a patient requiring immediate assistance. " +
                            "The patient's name is " + name + ", and " + pSub + " is " + age + " years old. " +
                            pSub + " has reported the following condition: " + spokenEmergency + ". " +
                            "Please note the following critical medical context. " +
                            pPos + " blood group is " + blood + ". " +
                            pSub + " has known allergies to " + allergies + ". " +
                            pSub + " is currently taking " + meds + ". " +
                            "Exact GPS coordinates have been synced to your dashboard via text message. " +
                            "Please dispatch an ambulance to the location immediately. Thank you." +
                            "</Say></Response>";
                    
                    // Encode Payload
                    String postData = "To=" + java.net.URLEncoder.encode(TARGET_NUMBER, "UTF-8") +
                            "&From=" + java.net.URLEncoder.encode(TWILIO_NUMBER, "UTF-8") +
                            "&Twiml=" + java.net.URLEncoder.encode(twimlResponse, "UTF-8");

                    java.net.URL url = new java.net.URL(urlStr);
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    
                    // Basic Auth Header
                    String authString = TWILIO_SID + ":" + TWILIO_TOKEN;
                    String authHeader = "Basic " + android.util.Base64.encodeToString(authString.getBytes(), android.util.Base64.NO_WRAP);
                    conn.setRequestProperty("Authorization", authHeader);
                    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

                    try(java.io.OutputStream os = conn.getOutputStream()) {
                        byte[] input = postData.getBytes("utf-8");
                        os.write(input, 0, input.length);
                    }

                    int code = conn.getResponseCode();
                    
                    runOnUiThread(() -> {
                        if (code >= 200 && code < 300) {
                             tvStatus.setText("Cloud: Call Dispatched!");
                             Toast.makeText(AiVoiceActivity.this, "Emergency Call Sent!", Toast.LENGTH_LONG).show();
                        } else {
                             tvStatus.setText("API Error: " + code);
                             Toast.makeText(AiVoiceActivity.this, "Check Credentials/Verification", Toast.LENGTH_LONG).show();
                        }
                    });

                } catch (Exception e) {
                    e.printStackTrace();
                    runOnUiThread(() -> {
                         tvStatus.setText("Connection Failed");
                         Toast.makeText(AiVoiceActivity.this, "No Internet Access", Toast.LENGTH_LONG).show();
                    });
                }
            }
        }).start();

        // --- EXIT IMMEDIATELY (Disconnect Patient Call) ---
        new android.os.Handler().postDelayed(() -> {
            Intent alertIntent = new Intent(AiVoiceActivity.this, MedicalAlertActivity.class);
            alertIntent.putExtra("alert_data", smsBody);
            startActivity(alertIntent);
            finish();
        }, 4000); // Reduced from 15s to 4s 
    }
    
    // Legacy Code Removed
    
    private void sendSmsPayload(String numbers, String body) {
         try {
            SmsManager smsManager = SmsManager.getDefault();
            ArrayList<String> parts = smsManager.divideMessage(body);
            smsManager.sendMultipartTextMessage(numbers, null, parts, null, null);
         } catch (Exception e) {
             e.printStackTrace();
         }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        super.onDestroy();
    }
}
