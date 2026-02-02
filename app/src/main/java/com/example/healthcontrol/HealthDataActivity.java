package com.example.healthcontrol;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HealthDataActivity extends AppCompatActivity {

    private EditText etHeartRate, etSystolic, etDiastolic, etSleepHours, etSteps;
    private Button btnSave;
    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_data);

        initializeViews();
        dbHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        btnSave.setOnClickListener(v -> saveHealthData());
    }

    private void initializeViews() {
        etHeartRate = findViewById(R.id.etHeartRate);
        etSystolic = findViewById(R.id.etSystolic);
        etDiastolic = findViewById(R.id.etDiastolic);
        etSleepHours = findViewById(R.id.etSleepHours);
        etSteps = findViewById(R.id.etSteps);
        btnSave = findViewById(R.id.btnSave);
    }

    private void saveHealthData() {
        String heartRateStr = etHeartRate.getText().toString();
        String systolicStr = etSystolic.getText().toString();
        String diastolicStr = etDiastolic.getText().toString();
        String sleepHoursStr = etSleepHours.getText().toString();
        String stepsStr = etSteps.getText().toString();

        if (heartRateStr.isEmpty() || systolicStr.isEmpty() || diastolicStr.isEmpty() ||
                sleepHoursStr.isEmpty() || stepsStr.isEmpty()) {
            showToast("Заполните все поля");
            return;
        }

        try {
            int heartRate = Integer.parseInt(heartRateStr);
            int systolic = Integer.parseInt(systolicStr);
            int diastolic = Integer.parseInt(diastolicStr);
            double sleepHours = Double.parseDouble(sleepHoursStr);
            int steps = Integer.parseInt(stepsStr);

            // Сохраняем данные
            saveToDatabase(heartRate, systolic, diastolic, sleepHours, steps);

        } catch (NumberFormatException e) {
            showToast("Введите корректные числа");
        }
    }

    private void saveToDatabase(int heartRate, int systolic, int diastolic,
                                double sleepHours, int steps) {
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
        int userId = sessionManager.getUserId();

        btnSave.setEnabled(false);
        btnSave.setText("Сохранение...");

        dbHelper.saveHealthData(userId, currentDate, heartRate, systolic,
                diastolic, sleepHours, steps, new DatabaseHelper.DataCallback() {
                    @Override
                    public void onSuccess(ResultSet resultSet) {
                        runOnUiThread(() -> {
                            showToast("Данные успешно сохранены!");
                            clearFields();
                            btnSave.setEnabled(true);
                            btnSave.setText("Сохранить данные");
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            showToast("Ошибка: " + error);
                            btnSave.setEnabled(true);
                            btnSave.setText("Сохранить данные");
                        });
                    }
                });
    }

    private void clearFields() {
        etHeartRate.setText("");
        etSystolic.setText("");
        etDiastolic.setText("");
        etSleepHours.setText("");
        etSteps.setText("");
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}