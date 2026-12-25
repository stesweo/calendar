package app.qincalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * A compact date tile. TextClock is rendered by Android and refreshes itself
 * when the date changes, without a polling service or scheduled background work.
 */
public final class CalendarWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        PendingIntent click = launch == null ? null : PendingIntent.getActivity(
                context, 4201, launch,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        for (int id : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar);
            if (click != null) views.setOnClickPendingIntent(R.id.calendar_widget_root, click);
            manager.updateAppWidget(id, views);
        }
    }
}
