package com.example.healthpassport;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private EditText etName, etAge, etGender, etBloodGroup, etAllergies, etMeds, etEmergency;
    private ImageView imgProfile;
    private Button btnSave;

    private static final int PERMISSION_REQUEST_CODE = 123;
    private static final int PICK_IMAGE_REQUEST = 1001;
    
    private Uri profileImageUri = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        imgProfile = findViewById(R.id.imgProfile);
        etName = findViewById(R.id.etName);
        etAge = findViewById(R.id.etAge);
        etGender = findViewById(R.id.etGender); // Init Gender
        etBloodGroup = findViewById(R.id.etBlood);
        etAllergies = findViewById(R.id.etAllergies);
        etMeds = findViewById(R.id.etMeds);
        etEmergency = findViewById(R.id.etContact);
        btnSave = findViewById(R.id.btnSave);

        // Load existing data if any
        loadData();

        // Permissions
        if (!checkPermissions()) {
            requestPermissions();
        } else {
            updateLocationHelper();
        }

        // Image Picker Listener - Disabled for Rapid Care (Static Logo)
        /*
        imgProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openImagePicker();
            }
        });
        */

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveData();
            }
        });
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            profileImageUri = data.getData();
            
            // Persist permission for the URI (crucial for accessing it later/reboots)
            try {
                getContentResolver().takePersistableUriPermission(
                        profileImageUri, 
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            imgProfile.setImageURI(profileImageUri);
            imgProfile.setBackground(null); // Remove placeholder bg if any
        }
    }

    private void saveData() {
        SharedPreferences sharedPreferences = getSharedPreferences("HealthInfo", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putString("name", etName.getText().toString());
        editor.putString("age", etAge.getText().toString());
        editor.putString("gender", etGender.getText().toString()); // Save Gender
        editor.putString("blood", etBloodGroup.getText().toString());
        editor.putString("allergies", etAllergies.getText().toString());
        editor.putString("meds", etMeds.getText().toString());
        editor.putString("emergency_contact", etEmergency.getText().toString());
        
        if (profileImageUri != null) {
            editor.putString("profile_image_uri", profileImageUri.toString());
        }
        
        editor.apply();
        
        updateLocationHelper();

        Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show();
    }

    private void loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences("HealthInfo", MODE_PRIVATE);
        etName.setText(sharedPreferences.getString("name", ""));
        etAge.setText(sharedPreferences.getString("age", ""));
        etGender.setText(sharedPreferences.getString("gender", "")); // Load Gender
        etBloodGroup.setText(sharedPreferences.getString("blood", ""));
        etAllergies.setText(sharedPreferences.getString("allergies", ""));
        etMeds.setText(sharedPreferences.getString("meds", ""));
        etEmergency.setText(sharedPreferences.getString("emergency_contact", ""));
        
        String uriString = sharedPreferences.getString("profile_image_uri", null);
        if (uriString != null) {
            try {
                profileImageUri = Uri.parse(uriString);
                imgProfile.setImageURI(profileImageUri);
                imgProfile.setBackground(null);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private boolean checkPermissions() {
        int sms = ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS);
        int call = ContextCompat.checkSelfPermission(this, Manifest.permission.PROCESS_OUTGOING_CALLS);
        int phoneRequest = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE);
        int loc = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION);
        return sms == PackageManager.PERMISSION_GRANTED && 
               call == PackageManager.PERMISSION_GRANTED &&
               phoneRequest == PackageManager.PERMISSION_GRANTED &&
               loc == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        ActivityCompat.requestPermissions(this, 
            new String[]{
                Manifest.permission.SEND_SMS, 
                Manifest.permission.PROCESS_OUTGOING_CALLS,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }, 
            PERMISSION_REQUEST_CODE);
    }

    private void updateLocationHelper() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            try {
                android.location.LocationManager locationManager = (android.location.LocationManager) getSystemService(android.content.Context.LOCATION_SERVICE);
                if (locationManager != null) {
                    android.location.Location location = locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                    if (location == null) {
                         location = locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                    }
                    if (location != null) {
                        SharedPreferences sharedPreferences = getSharedPreferences("HealthInfo", MODE_PRIVATE);
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putString("lat", String.valueOf(location.getLatitude()));
                        editor.putString("long", String.valueOf(location.getLongitude()));
                        editor.apply();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
