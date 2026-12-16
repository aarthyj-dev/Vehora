
package com.example.sample;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private LinearLayout emptyContainer, reminderContainer;
    private ScrollView dashboardContainer, formContainer;

    private TextView txtServiceName, txtDueDate;
    private TextView txtStatus, txtNotes, txtFormTitle;

    private EditText edtServiceName, edtNotes;

    private Button btnAdd, btnEdit, btnDelete;
    private Button btnChooseDate, btnSave, btnCancel;

    private String serviceName = "";
    private String notes = "";
    private long dueDate = -1;

    private long selectedDate = -1;
    private boolean editing = false;

    private static final String PREF_NAME = "AutoCareData";
    private static final String KEY_SERVICE = "service";
    private static final String KEY_DATE = "date";
    private static final String KEY_NOTES = "notes";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        loadReminder();
        showDashboard();
        displayReminder();

        btnAdd.setOnClickListener(v -> openForm(false));
        btnEdit.setOnClickListener(v -> openForm(true));
        btnDelete.setOnClickListener(v -> confirmDelete());

        btnChooseDate.setOnClickListener(v -> openDatePicker());

        btnSave.setOnClickListener(v -> saveReminder());

        btnCancel.setOnClickListener(v -> showDashboard());
    }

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

        edtServiceName = findViewById(R.id.edtServiceName);
        edtNotes = findViewById(R.id.edtNotes);

        btnAdd = findViewById(R.id.btnAdd);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);

        btnChooseDate = findViewById(R.id.btnChooseDate);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);
    }

    // Load saved reminder from local storage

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

    // Save reminder locally

    private void storeReminder() {

        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_SERVICE, serviceName)
                .putLong(KEY_DATE, dueDate)
                .putString(KEY_NOTES, notes)
                .apply();
    }

    // Show dashboard

    private void showDashboard() {

        dashboardContainer.setVisibility(View.VISIBLE);
        formContainer.setVisibility(View.GONE);

        displayReminder();
    }

    // Show add or edit form

    private void openForm(boolean isEdit) {

        editing = isEdit;

        txtFormTitle.setText(
                isEdit ? "Edit Reminder" : "Add Reminder"
        );

        edtServiceName.setText(
                isEdit ? serviceName : ""
        );

        edtNotes.setText(
                isEdit ? notes : ""
        );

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

    // Select date using Android DatePicker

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
                            year, month, day,
                            0, 0, 0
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

        // Past dates are intentionally allowed.
        picker.show();
    }

    // Validate and save reminder

    private void saveReminder() {

        String enteredService =
                edtServiceName.getText().toString().trim();

        String enteredNotes =
                edtNotes.getText().toString().trim();

        if (enteredService.isEmpty()) {

            edtServiceName.setError(
                    "Service name is required"
            );

            edtServiceName.requestFocus();
            return;
        }

        if (selectedDate < 0) {

            Toast.makeText(
                    this,
                    "Please select a due date",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        serviceName = enteredService;
        notes = enteredNotes;
        dueDate = selectedDate;

        storeReminder();

        Toast.makeText(
                this,
                "Reminder saved successfully",
                Toast.LENGTH_SHORT
        ).show();

        showDashboard();
    }

    // Display reminder or empty state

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

    // Determine status using device local date

    private void updateStatus() {

        Calendar due = Calendar.getInstance();
        due.setTimeInMillis(dueDate);
        clearTime(due);

        Calendar today = Calendar.getInstance();
        clearTime(today);

        if (due.before(today)) {

            txtStatus.setText("OVERDUE");
            txtStatus.setTextColor(0xFFD93025);

        } else if (due.equals(today)) {

            txtStatus.setText("DUE TODAY");
            txtStatus.setTextColor(0xFFEF8500);

        } else {

            txtStatus.setText("UPCOMING");
            txtStatus.setTextColor(0xFF23864B);
        }
    }

    private void clearTime(Calendar calendar) {

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private String formatDate(long millis) {

        SimpleDateFormat format =
                new SimpleDateFormat(
                        "dd MMM yyyy",
                        Locale.getDefault()
                );

        return format.format(new Date(millis));
    }

    // Delete confirmation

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

                            getSharedPreferences(
                                    PREF_NAME,
                                    MODE_PRIVATE
                            ).edit().clear().apply();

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

    @Override
    protected void onResume() {
        super.onResume();

        if (dashboardContainer != null) {
            loadReminder();

            if (formContainer.getVisibility() == View.VISIBLE) {
                // Keep the form open while editing.
                return;
            }

            displayReminder();
        }
    }
}
