package com.cybrdelic.opportunity;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight background JobService that checks top US tech boards hourly for
 * brand-new high-comp SWE roles and fires a quiet notification when one drops.
 */
public class RadarAlertJobService extends JobService {
    private static final int JOB_ID = 43210;
    private static final String CHANNEL_ID = "radar_fresh_alerts";

    public static void schedule(Context ctx, boolean enable) {
        JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        if (!enable) {
            js.cancel(JOB_ID);
            return;
        }
        JobInfo info = new JobInfo.Builder(JOB_ID, new ComponentName(ctx, RadarAlertJobService.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(60L * 60L * 1000L) // every 60 minutes
            .setPersisted(true)
            .build();
        try { js.schedule(info); } catch (Exception ignored) {}
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    checkFreshMatches();
                } catch (Exception ignored) {
                } finally {
                    jobFinished(params, false);
                }
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }

    private void checkFreshMatches() {
        SharedPreferences prefs = getSharedPreferences("opportunity-radar", MODE_PRIVATE);
        if (!prefs.getBoolean("alertsEnabled", true)) return;
        Set<String> alerted = new HashSet<>(prefs.getStringSet("alertedUrls", new HashSet<String>()));
        Set<String> known = prefs.getStringSet("known", new HashSet<String>());

        String[][] watch = {
            {"openai", "OpenAI"}, {"anthropic", "Anthropic"}, {"stripe", "Stripe"},
            {"ramp", "Ramp"}, {"linear", "Linear"}, {"databricks", "Databricks"}
        };
        int found = 0;
        String firstTitle = "";
        String firstCo = "";
        for (String[] b : watch) {
            try {
                String body = fetch("https://boards-api.greenhouse.io/v1/boards/" + b[0] + "/jobs?content=false");
                if (body == null) continue;
                JSONArray jobs = new JSONObject(body).optJSONArray("jobs");
                if (jobs == null) continue;
                for (int i = 0; i < Math.min(20, jobs.length()); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String title = j.optString("title", "");
                    String url = j.optString("absolute_url", "");
                    String low = title.toLowerCase(Locale.US);
                    if (url.isEmpty() || alerted.contains(url)) continue;
                    if (!(low.contains("engineer") || low.contains("developer") || low.contains("software"))) continue;
                    alerted.add(url);
                    if (known != null && !known.isEmpty()) {
                        found++;
                        if (firstTitle.isEmpty()) { firstTitle = title; firstCo = b[1]; }
                    }
                }
            } catch (Exception ignored) {}
        }
        prefs.edit().putStringSet("alertedUrls", alerted).apply();
        if (found > 0) {
            postNotification(firstCo + ": " + firstTitle,
                found == 1 ? "New high-match SWE role just dropped" : ("+" + (found - 1) + " more fresh SWE roles just dropped"));
        }
    }

    private String fetch(String u) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestProperty("User-Agent", "OpportunityRadar/4.0");
            if (c.getResponseCode() != 200) return null;
            try (InputStream is = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
                return out.toString("UTF-8");
            }
        } catch (Exception e) { return null; }
    }

    private void postNotification(String title, String body) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Fresh Role Alerts", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
        nb.setSmallIcon(R.drawable.radar_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pi);
        try { nm.notify(43211, nb.build()); } catch (SecurityException ignored) {}
    }
}
