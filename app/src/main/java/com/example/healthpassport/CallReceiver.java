package com.example.healthpassport;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.telephony.SmsManager;
import android.widget.Toast;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.os.Build;
import androidx.core.app.NotificationCompat;

public class CallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction().equals(Intent.ACTION_NEW_OUTGOING_CALL)) {
            String dialedNumber = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);

            // Check for our magic code "111*"
            if (dialedNumber != null && dialedNumber.startsWith("111*")) {
                // 1. Stop the actual phone call
                setResultData(null);

                // 2. Extract the Doctor's/Target Number (remove the "111*" prefix)
                String docNumber = dialedNumber.substring(4);
                // 3. Get User Data
                SharedPreferences prefs = context.getSharedPreferences("HealthInfo", Context.MODE_PRIVATE);
                String name = prefs.getString("name", "Unknown");
                String age = prefs.getString("age", "N/A");
                String gender = prefs.getString("gender", "N/A"); // NEW
                String blood = prefs.getString("blood", "N/A");
                String allergies = prefs.getString("allergies", "None");
                String meds = prefs.getString("meds", "None");
                String lat = prefs.getString("lat", "0.0");
                String lng = prefs.getString("long", "0.0");

                // 4. Send SMS to Emergency Contact
                String emergencyContact = prefs.getString("emergency_contact", "");
                String smsBody = "🚨 MEDICAL EMERGENCY! 🚨\nName: " + name + "\nAge: " + age + " (" + gender + ")\nBlood: " + blood +
                                 "\nAllergies: " + allergies + "\nMeds: " + meds +
                                 "\nLoc: http://maps.google.com/?q=" + lat + "," + lng;
                
                android.util.Log.d("HealthPassport", "Intercepted: " + dialedNumber);
                android.util.Log.d("HealthPassport", "Target Number: " + docNumber);

                if (docNumber.isEmpty()) {
                    Toast.makeText(context, "Health Passport: No number provided!", Toast.LENGTH_SHORT).show();
                    return;
                }

                // 3. Launch AI Voice Assistant
                // We pass the target number to the Activity, which will handle the "AI Call",
                // listen to the user, and THEN send the data.
                
                Intent aiIntent = new Intent(context, AiVoiceActivity.class);
                aiIntent.putExtra("target_number", docNumber);
                aiIntent.putExtra("alert_data", smsBody); // Pass the Data!
                aiIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                context.startActivity(aiIntent);
                
                Toast.makeText(context, "Health Passport AI Activated...", Toast.LENGTH_SHORT).show();
            }
        }
    }
}


