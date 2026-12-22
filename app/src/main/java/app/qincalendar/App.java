package app.qincalendar;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Reminders.createChannel(this); // Android 13+ offers the permission once a channel exists
    }
}
