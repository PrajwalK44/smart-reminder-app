package com.example.reminder_30;

public class Reminder {
    private String title;
    private String description;
    private String time;
    private String location;
    private String priority;

    public Reminder(String title, String description, String time, String location, String priority) {
        this.title = title;
        this.description = description;
        this.time = time;
        this.location = location;
        this.priority = priority;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getTime() {
        return time;
    }

    public String getLocation() {
        return location;
    }

    public String getPriority() {
        return priority;
    }
}
