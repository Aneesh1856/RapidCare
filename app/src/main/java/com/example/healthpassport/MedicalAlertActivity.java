package com.example.healthpassport;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MedicalAlertActivity extends Activity {

    private String emergencyContactNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medical_alert);

        TextView tvAlertInfo = findViewById(R.id.tvAlertInfo);
        Button btnCallContact = findViewById(R.id.btnCallContact);
        Button btnCallHelpline = findViewById(R.id.btnCallHelpline);
        Button btnClose = findViewById(R.id.btnClose);

        // Get data from Intent (The constructed SMS body)
        String alertInfo = getIntent().getStringExtra("alert_data");
        if (alertInfo != null) {
            tvAlertInfo.setText(alertInfo);
        } else {
            tvAlertInfo.setText("No medical data received.");
        }
        
        // SharedPreferences
        SharedPreferences prefs = getSharedPreferences("HealthInfo", MODE_PRIVATE);
        emergencyContactNumber = prefs.getString("emergency_contact", "");

        // 1. Call Emergency Contact Listener
        btnCallContact.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (emergencyContactNumber.isEmpty()) {
                     Toast.makeText(MedicalAlertActivity.this, "No Contact Saved!", Toast.LENGTH_SHORT).show();
                } else {
                     makeEmergencyCall(emergencyContactNumber);
                }
            }
        });

        // 2. Call Helpline Listener
        btnCallHelpline.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                makeEmergencyCall("9880948780");
            }
        });

        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void makeEmergencyCall(String phoneNumber) {
        if (checkSelfPermission(android.Manifest.permission.CALL_PHONE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        } else {
            Toast.makeText(this, "Call Permission Missing", Toast.LENGTH_LONG).show();
            requestPermissions(new String[]{android.Manifest.permission.CALL_PHONE}, 101);
        }
    }
}
