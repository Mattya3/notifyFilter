package com.example.notifyfilter.demo;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class NotificationSenderActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "verification_demo_channel";

    private Spinner templateSpinner;
    private EditText appNameInput;
    private EditText titleInput;
    private EditText textInput;
    private EditText bigTextInput;
    private EditText idInput;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (!isGranted) {
                    showToast("Notification permission is required to send demo notifications.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_sender);

        templateSpinner = findViewById(R.id.spinner_template);
        appNameInput = findViewById(R.id.edit_app_name);
        titleInput = findViewById(R.id.edit_title);
        textInput = findViewById(R.id.edit_text);
        bigTextInput = findViewById(R.id.edit_big_text);
        idInput = findViewById(R.id.edit_notification_id);
        Button sendButton = findViewById(R.id.button_send_notification);

        setupTemplateSpinner();
        createNotificationChannel();
        requestNotificationPermissionIfNeeded();

        sendButton.setOnClickListener(v -> sendNotification());
    }

    private void setupTemplateSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.template_names,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        templateSpinner.setAdapter(adapter);
        templateSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyTemplate(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // no-op
            }
        });
        applyTemplate(0);
    }

    private void applyTemplate(int position) {
        NotificationTemplate template = NotificationTemplate.fromPosition(position);
        appNameInput.setText(template.appName);
        titleInput.setText(template.title);
        textInput.setText(template.text);
        bigTextInput.setText(template.bigText);
        idInput.setText(String.valueOf(template.defaultId));
    }

    private void sendNotification() {
        if (!hasNotificationPermission()) {
            requestNotificationPermissionIfNeeded();
            showToast("Grant notification permission and tap send again.");
            return;
        }

        String appName = appNameInput.getText().toString().trim();
        String title = titleInput.getText().toString().trim();
        String text = textInput.getText().toString().trim();
        String bigText = bigTextInput.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(text)) {
            showToast("Title and text are required.");
            return;
        }

        int notificationId = parseNotificationId(idInput.getText().toString().trim());

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setSubText(appName)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        if (!TextUtils.isEmpty(bigText)) {
            builder.setStyle(new NotificationCompat.BigTextStyle().bigText(bigText));
        }

        NotificationManagerCompat.from(this).notify(notificationId, builder.build());
        showToast("Notification sent.");
    }

    private int parseNotificationId(@NonNull String idText) {
        try {
            return Integer.parseInt(idText);
        } catch (NumberFormatException e) {
            return (int) (System.currentTimeMillis() & 0x0FFFFFFF);
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(getString(R.string.channel_description));

        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private enum NotificationTemplate {
        LINE("LINE", "Taro", "Message: Are you free tonight?", "Let's meet at 19:00 near the station.", 1001),
        SLACK("Slack", "#project-mobile", "Ayaka: Build passed on CI.", "Please review PR #42 before standup.", 1002),
        GMAIL("Gmail", "noreply@service.example", "[Action Required] Verify your account", "Click the verification link within 24 hours.", 1003);

        final String appName;
        final String title;
        final String text;
        final String bigText;
        final int defaultId;

        NotificationTemplate(String appName, String title, String text, String bigText, int defaultId) {
            this.appName = appName;
            this.title = title;
            this.text = text;
            this.bigText = bigText;
            this.defaultId = defaultId;
        }

        static NotificationTemplate fromPosition(int position) {
            NotificationTemplate[] templates = values();
            if (position < 0 || position >= templates.length) {
                return templates[0];
            }
            return templates[position];
        }
    }
}
