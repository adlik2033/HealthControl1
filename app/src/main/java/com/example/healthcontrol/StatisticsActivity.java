package com.example.healthcontrol;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class StatisticsActivity extends AppCompatActivity {

    private TextView tvAvgHeartRate, tvAvgBloodPressure, tvAvgSleep, tvTotalSteps;
    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        initializeViews();
        dbHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            finish();
            return;
        }

        loadStatistics();
    }

    private void initializeViews() {
        tvAvgHeartRate = findViewById(R.id.tvAvgHeartRate);
        tvAvgBloodPressure = findViewById(R.id.tvAvgBloodPressure);
        tvAvgSleep = findViewById(R.id.tvAvgSleep);
        tvTotalSteps = findViewById(R.id.tvTotalSteps);
    }

    private void loadStatistics() {
        int userId = sessionManager.getUserId();

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -7);
        String weekAgo = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(calendar.getTime());

        dbHelper.getStatistics(userId, weekAgo, new DatabaseHelper.DataCallback() {
            @Override
            public void onSuccess(ResultSet resultSet) {
                try {
                    if (resultSet != null && resultSet.next()) {
                        // Получаем значения
                        double avgHR = resultSet.getDouble("avgHR");
                        double avgSys = resultSet.getDouble("avgSys");
                        double avgDia = resultSet.getDouble("avgDia");
                        double avgSleep = resultSet.getDouble("avgSleep");
                        int totalSteps = resultSet.getInt("totalSteps");

                        // Закрываем ResultSet после чтения
                        try {
                            resultSet.close();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                        runOnUiThread(() -> {
                            if (!Double.isNaN(avgHR) && avgHR > 0) {
                                tvAvgHeartRate.setText(String.format(Locale.getDefault(),
                                        "%.1f уд/мин", avgHR));
                            } else {
                                tvAvgHeartRate.setText("Нет данных");
                            }

                            if (!Double.isNaN(avgSys) && !Double.isNaN(avgDia) &&
                                    avgSys > 0 && avgDia > 0) {
                                tvAvgBloodPressure.setText(String.format(Locale.getDefault(),
                                        "%.0f/%.0f", avgSys, avgDia));
                            } else {
                                tvAvgBloodPressure.setText("Нет данных");
                            }

                            if (!Double.isNaN(avgSleep) && avgSleep > 0) {
                                tvAvgSleep.setText(String.format(Locale.getDefault(),
                                        "%.1f часов", avgSleep));
                            } else {
                                tvAvgSleep.setText("Нет данных");
                            }

                            tvTotalSteps.setText(totalSteps + " шагов");
                        });

                    } else {
                        // Закрываем ResultSet если он пустой
                        if (resultSet != null) {
                            try {
                                resultSet.close();
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }

                        runOnUiThread(() -> {
                            setDefaultStatistics();
                            Toast.makeText(StatisticsActivity.this,
                                    "Нет данных за последнюю неделю", Toast.LENGTH_SHORT).show();
                        });
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    runOnUiThread(() -> {
                        setDefaultStatistics();
                        Toast.makeText(StatisticsActivity.this,
                                "Ошибка загрузки статистики: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    setDefaultStatistics();
                    Toast.makeText(StatisticsActivity.this,
                            "Ошибка: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setDefaultStatistics() {
        tvAvgHeartRate.setText("Нет данных");
        tvAvgBloodPressure.setText("Нет данных");
        tvAvgSleep.setText("Нет данных");
        tvTotalSteps.setText("Нет данных");
    }
}