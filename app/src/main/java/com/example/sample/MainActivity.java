
package com.example.sample;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends ComponentActivity {

    // Layout containers
    private LinearLayout emptyContainer, reminderContainer;
    private ScrollView dashboardContainer, formContainer;

    // TextViews
    private TextView txtServiceName, txtDueDate;
    private TextView txtStatus, txtNotes, txtFormTitle;

    // Input fields
    private Spinner spinnerService;
    private EditText edtNotes;

    // Buttons
    private Button btnAdd, btnEdit, btnDelete;
    private Button btnChooseDate, btnSave, btnCancel;

    // Reminder information
    private String serviceName = "";
    private String notes = "";
    private long dueDate = -1;

    private long selectedDate = -1;
    private boolean editing = false;

    // SharedPreferences
    private static final String PREF_NAME = "VehoraData";
    private static final String KEY_SERVICE = "service";
    private static final String KEY_DATE = "date";
    private static final String KEY_NOTES = "notes";

    // Notification permission
    private static final int NOTIFICATION_PERMISSION_CODE = 101;

    // Maintenance service options
    private final String[] services = {
            "Select Maintenance Type",
            "Engine Oil Replacement",
            "Vehicle Servicing",
            "Brake Inspection",
            "Battery Maintenance",
            "Air Filter Replacement"
    };

    // Receiver for dashboard updates
    private final BroadcastReceiver reminderUpdateReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {

                    loadReminder();

                    if (formContainer.getVisibility() != View.VISIBLE) {
                        displayReminder();
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        initializeViews();

        // Handle Android back button
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {

                        if (formContainer.getVisibility() == View.VISIBLE) {
                            showDashboard();
                        } else {
                            finish();
                        }
                    }
                }
        );

        // Create notification channel
        ReminderReceiver.createNotificationChannel(this);

        // Load previously saved reminder
        loadReminder();

        showDashboard();

        // Restore alarm for an existing reminder
        if (!serviceName.isEmpty() && dueDate >= 0) {
            ReminderReceiver.scheduleReminder(this, dueDate);
        }

        displayReminder();

        // Request notification permission
        requestNotificationPermission();

        // Button click listeners
        btnAdd.setOnClickListener(v -> openForm(false));

        btnEdit.setOnClickListener(v -> openForm(true));

        btnDelete.setOnClickListener(v -> confirmDelete());

        btnChooseDate.setOnClickListener(v -> openDatePicker());

        btnSave.setOnClickListener(v -> saveReminder());

        btnCancel.setOnClickListener(v -> showDashboard());
    }

    // Initialize XML views
    private void initializeViews() {

        dashboardContainer = findViewById(R.id.dashboardContainer);
        formContainer = findViewById(R.id.formContainer);

        emptyContainer = findViewById(R.id.emptyContainer);
        reminderContainer = findViewById(R.id.reminderContainer);

        txtServiceName = findViewById(R.id.txtServiceName);
        txtDueDate = findViewById(R.id.txtDueDate);
        txtStatus = findViewById(R.id.txtStatus);
        txtNotes = findViewById(R.id.txtNotes);
        txtFormTitle = findViewById(R.id.txtFormTitle);

        edtNotes = findViewById(R.id.edtNotes);

        btnAdd = findViewById(R.id.btnAdd);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);

        btnChooseDate = findViewById(R.id.btnChooseDate);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);

        // Initialize maintenance dropdown
        spinnerService = findViewById(R.id.spinnerService);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                services
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerService.setAdapter(adapter);
    }

    // Request notification permission on Android 13+
    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (checkSelfPermission(
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{
                                android.Manifest.permission.POST_NOTIFICATIONS
                        },
                        NOTIFICATION_PERMISSION_CODE
                );
            }
        }
    }

    // Load reminder from SharedPreferences
    private void loadReminder() {

        android.content.SharedPreferences preferences =
                getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        serviceName = preferences.getString(KEY_SERVICE, "");
        dueDate = preferences.getLong(KEY_DATE, -1);
        notes = preferences.getString(KEY_NOTES, "");

        if (serviceName.isEmpty() || dueDate < 0) {

            serviceName = "";
            dueDate = -1;
            notes = "";
        }
    }

    // Save reminder in SharedPreferences
    private void storeReminder() {

        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_SERVICE, serviceName)
                .putLong(KEY_DATE, dueDate)
                .putString(KEY_NOTES, notes)
                .apply();
    }

    // Display dashboard
    private void showDashboard() {

        dashboardContainer.setVisibility(View.VISIBLE);
        formContainer.setVisibility(View.GONE);

        displayReminder();
    }

    // Open add or edit form
    private void openForm(boolean isEdit) {

        editing = isEdit;

        txtFormTitle.setText(
                isEdit ? "Edit Reminder" : "Add Reminder"
        );

        // Select saved service when editing
        if (isEdit) {
            selectSavedService(serviceName);
        } else {
            spinnerService.setSelection(0);
        }

        // Load saved notes when editing
        edtNotes.setText(
                isEdit ? notes : ""
        );

        // Load selected date
        selectedDate = isEdit ? dueDate : -1;

        if (selectedDate >= 0) {

            btnChooseDate.setText(
                    "Due date: " + formatDate(selectedDate)
            );

        } else {

            btnChooseDate.setText("Select due date");
        }

        dashboardContainer.setVisibility(View.GONE);
        formContainer.setVisibility(View.VISIBLE);
    }

    // Select previously saved service in dropdown
    private void selectSavedService(String savedService) {

        for (int i = 1; i < spinnerService.getCount(); i++) {

            if (spinnerService.getItemAtPosition(i)
                    .toString().equals(savedService)) {

                spinnerService.setSelection(i);
                return;
            }
        }

        spinnerService.setSelection(0);
    }

    // Open date picker
    private void openDatePicker() {

        Calendar calendar = Calendar.getInstance();

        if (selectedDate >= 0) {
            calendar.setTimeInMillis(selectedDate);
        }

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    Calendar selected = Calendar.getInstance();

                    selected.set(
                            year,
                            month,
                            day,
                            0,
                            0,
                            0
                    );

                    selected.set(Calendar.MILLISECOND, 0);

                    selectedDate = selected.getTimeInMillis();

                    btnChooseDate.setText(
                            "Due date: " + formatDate(selectedDate)
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        // Past dates are allowed
        picker.show();
    }

    // Validate and save reminder
    private void saveReminder() {

        // Check maintenance selection
        if (spinnerService.getSelectedItemPosition() == 0) {

            Toast.makeText(
                    this,
                    "Please select a maintenance type",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Get selected maintenance type
        String enteredService =
                spinnerService.getSelectedItem().toString();

        // Get optional notes
        String enteredNotes =
                edtNotes.getText().toString().trim();

        // Validate due date
        if (selectedDate < 0) {

            Toast.makeText(
                    this,
                    "Please select a due date",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Store reminder information
        serviceName = enteredService;
        notes = enteredNotes;
        dueDate = selectedDate;

        storeReminder();

        // Reschedule notification
        ReminderReceiver.cancelReminder(this);
        ReminderReceiver.scheduleReminder(this, dueDate);

        Toast.makeText(
                this,
                "Reminder saved successfully",
                Toast.LENGTH_SHORT
        ).show();

        showDashboard();
    }

    // Display saved reminder
    private void displayReminder() {

        boolean hasReminder =
                !serviceName.isEmpty() && dueDate >= 0;

        if (hasReminder) {

            emptyContainer.setVisibility(View.GONE);
            reminderContainer.setVisibility(View.VISIBLE);
            btnAdd.setVisibility(View.GONE);

            txtServiceName.setText(serviceName);

            txtDueDate.setText(formatDate(dueDate));

            txtNotes.setText(
                    notes.isEmpty()
                            ? "No additional notes"
                            : notes
            );

            updateStatus();

        } else {

            emptyContainer.setVisibility(View.VISIBLE);
            reminderContainer.setVisibility(View.GONE);
            btnAdd.setVisibility(View.VISIBLE);
        }
    }

    // Update status according to due date
    // Green = Upcoming, Orange = Due Today, Red = Overdue
    private void updateStatus() {

        ReminderStatus.Status status =
                ReminderStatus.getStatus(
                        dueDate,
                        System.currentTimeMillis()
                );

        int statusColor;

        switch (status) {

            case OVERDUE:

                txtStatus.setText("OVERDUE");
                statusColor = Color.rgb(220, 38, 38);
                break;

            case DUE_TODAY:

                txtStatus.setText("DUE TODAY");
                statusColor = Color.rgb(249, 115, 22);
                break;

            default:

                txtStatus.setText("UPCOMING");
                statusColor = Color.rgb(22, 163, 74);
                break;
        }

        txtStatus.setTextColor(Color.WHITE);

        GradientDrawable background = new GradientDrawable();

        background.setColor(statusColor);
        background.setCornerRadius(20f);

        txtStatus.setBackground(background);
    }

    // Clear time from Calendar
    private void clearTime(Calendar calendar) {

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    // Convert date into readable format
    private String formatDate(long millis) {

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "dd MMM yyyy",
                        Locale.getDefault()
                );

        return format.format(new Date(millis));
    }

    // Confirm before deleting reminder
    private void confirmDelete() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Reminder?")
                .setMessage(
                        "Are you sure you want to delete this reminder?"
                )
                .setNegativeButton(
                        "Cancel",
                        (dialog, which) -> dialog.dismiss()
                )
                .setPositiveButton(
                        "Delete",
                        (dialog, which) -> {

                            serviceName = "";
                            notes = "";
                            dueDate = -1;
                            selectedDate = -1;

                            // Clear saved reminder
                            getSharedPreferences(
                                    PREF_NAME,
                                    MODE_PRIVATE
                            ).edit().clear().apply();

                            // Cancel scheduled alarm and notification
                            ReminderReceiver.cancelReminder(this);

                            Toast.makeText(
                                    this,
                                    "Reminder deleted",
                                    Toast.LENGTH_SHORT
                            ).show();

                            showDashboard();
                        }
                )
                .show();
    }

    // Refresh reminder when Activity resumes
    @Override
    protected void onResume() {
        super.onResume();

        if (dashboardContainer != null) {

            loadReminder();

            if (formContainer.getVisibility() == View.VISIBLE) {
                return;
            }

            displayReminder();
        }
    }

    // Register reminder update receiver
    @Override
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    protected void onStart() {
        super.onStart();

        IntentFilter filter = new IntentFilter(
                ReminderReceiver.ACTION_REMINDER_UPDATED
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            registerReceiver(
                    reminderUpdateReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED
            );

        } else {

            registerReceiver(
                    reminderUpdateReceiver,
                    filter
            );
        }
    }

    // Unregister receiver
    @Override
    protected void onStop() {
        unregisterReceiver(reminderUpdateReceiver);
        super.onStop();
    }
}
