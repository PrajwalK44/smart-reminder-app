package com.example.reminder_30;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ViewRemindersActivity extends AppCompatActivity {

    private RecyclerView rvReminders;
    private TextView tvEmptyState;
    private DatabaseHelper databaseHelper;
    private ReminderAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_reminders);

        rvReminders = findViewById(R.id.rvReminders);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        
        databaseHelper = new DatabaseHelper(this);
        
        // 1. Fetching logic method invocation
        List<Reminder> reminders = fetchRemindersFromDB();
        
        // Setup UI state depending on cursor extraction list
        if (reminders.isEmpty()) {
            rvReminders.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvReminders.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
            
            adapter = new ReminderAdapter(this, reminders);
            rvReminders.setLayoutManager(new LinearLayoutManager(this));
            rvReminders.setAdapter(adapter);
        }
    }

    /**
     * Java method to fetch all reminders from SQLite database using Cursor
     * and convert them into a List of Reminder objects.
     */
    private List<Reminder> fetchRemindersFromDB() {
        List<Reminder> reminderList = new ArrayList<>();
        
        // 1. Call getAllReminders() which returns a Cursor
        Cursor cursor = databaseHelper.getAllReminders();
        
        if (cursor != null) {
            try {
                // Determine column indexes early 
                int titleIndex = cursor.getColumnIndex("title");
                int descriptionIndex = cursor.getColumnIndex("description");
                int timeIndex = cursor.getColumnIndex("time");
                int locationIndex = cursor.getColumnIndex("location");
                int priorityIndex = cursor.getColumnIndex("priority");
                
                // 2. Loop through Cursor using while(cursor.moveToNext())
                while (cursor.moveToNext()) {
                    // 3. Extract each column using getString securely
                    String title = titleIndex != -1 ? cursor.getString(titleIndex) : "";
                    String description = descriptionIndex != -1 ? cursor.getString(descriptionIndex) : "";
                    String time = timeIndex != -1 ? cursor.getString(timeIndex) : "";
                    String location = locationIndex != -1 ? cursor.getString(locationIndex) : "";
                    String priority = priorityIndex != -1 ? cursor.getString(priorityIndex) : "";
                    
                    // 4. Create a Reminder object for each row
                    Reminder reminder = new Reminder(title, description, time, location, priority);
                    
                    // 5. Add each Reminder to a List<Reminder>
                    reminderList.add(reminder);
                }
            } finally {
                // 6. Close the Cursor after use
                cursor.close();
            }
        }
        
        // 7. Return the List<Reminder>
        return reminderList;
    }
}
