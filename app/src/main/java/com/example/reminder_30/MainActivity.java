package com.example.reminder_30;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import android.os.Build;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.ExistingPeriodicWorkPolicy;

public class MainActivity extends AppCompatActivity {

    private EditText etReminderTitle, etReminderDescription;
    private TextView tvSelectedTime, tvLocation;
    private Spinner spinnerPriority;
    private Button btnSelectTime, btnGetLocation, btnAddReminder, btnViewReminders;
    private DatabaseHelper databaseHelper;
    private FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize UI Elements
        databaseHelper = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        
        // Android 13+ Notification Prompt handling 
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // 1. Show how to cancel previous workers before scheduling new ones
        WorkManager.getInstance(this).cancelUniqueWork("ReminderWork");

        // 2. Provide a OneTimeWorkRequest setup for testing immediate execution independently
        OneTimeWorkRequest testRequest = new OneTimeWorkRequest.Builder(ReminderWorker.class).build();
        WorkManager.getInstance(this).enqueue(testRequest);

        // 3. Provide correct setup for PeriodicWorkRequest (15 min min)
        PeriodicWorkRequest reminderWorkRequest =
                new PeriodicWorkRequest.Builder(ReminderWorker.class, 15, TimeUnit.MINUTES)
                        .addTag("ReminderWorkTag")
                        .build();

        // 4. Ensure exactly one instance executes using REPLACE overriding ENQUEUED dead-locking
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "ReminderWork",
                ExistingPeriodicWorkPolicy.REPLACE,
                reminderWorkRequest
        );

        etReminderTitle = findViewById(R.id.etReminderTitle);
        etReminderDescription = findViewById(R.id.etReminderDescription);
        tvSelectedTime = findViewById(R.id.tvSelectedTime);
        tvLocation = findViewById(R.id.tvLocation);
        spinnerPriority = findViewById(R.id.spinnerPriority);
        btnSelectTime = findViewById(R.id.btnSelectTime);
        btnGetLocation = findViewById(R.id.btnGetLocation);
        btnAddReminder = findViewById(R.id.btnAddReminder);
        btnViewReminders = findViewById(R.id.btnViewReminders);

        // Populate Spinner with Priority choices
        String[] priorities = {"High", "Medium", "Low"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, priorities);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPriority.setAdapter(adapter);

        // 1. Select Time Button logic
        btnSelectTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(this, (view, hourOfDay, minuteOfHour) -> {
                String timeText = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
                tvSelectedTime.setText(timeText);
            }, hour, minute, true);
            timePickerDialog.show();
        });

        // 2. Get Location Button logic
        btnGetLocation.setOnClickListener(v -> {
            getCurrentLocation();
        });

        // 3. Add Reminder Button logic
        btnAddReminder.setOnClickListener(v -> {
            String title = etReminderTitle.getText().toString().trim();
            String description = etReminderDescription.getText().toString().trim();
            String time = tvSelectedTime.getText().toString();
            String location = tvLocation.getText().toString();
            String priority = spinnerPriority.getSelectedItem() != null ? spinnerPriority.getSelectedItem().toString() : "Not Selected";

            if (title.isEmpty()) {
                Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }
            if (description.isEmpty()) {
                Toast.makeText(this, "Description cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }
            if (time.equals("No time selected")) {
                Toast.makeText(this, "Please select a time", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean isInserted = databaseHelper.insertReminder(title, description, time, location, priority);

            if (isInserted) {
                Toast.makeText(this, "Reminder saved successfully!", Toast.LENGTH_SHORT).show();
                // Clear inputs
                etReminderTitle.setText("");
                etReminderDescription.setText("");
                tvSelectedTime.setText("No time selected");
                tvLocation.setText("Location not fetched");
                spinnerPriority.setSelection(0);
            } else {
                Toast.makeText(this, "Failed to save reminder", Toast.LENGTH_SHORT).show();
            }
        });

        // 4. View Reminders Button logic
        btnViewReminders.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ViewRemindersActivity.class);
            startActivity(intent);
        });
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                double lat = location.getLatitude();
                double lon = location.getLongitude();
                String fallbackText = String.format(Locale.getDefault(), "Lat: %.4f, Lon: %.4f", lat, lon);
                
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                try {
                    List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        String readableAddress = address.getAddressLine(0);
                        if (readableAddress != null) {
                            tvLocation.setText(readableAddress);
                        } else {
                            tvLocation.setText(fallbackText);
                        }
                    } else {
                        tvLocation.setText(fallbackText);
                    }
                } catch (IOException e) {
                    tvLocation.setText(fallbackText);
                    e.printStackTrace();
                }
            } else {
                Toast.makeText(this, "Unable to fetch location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation();
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}