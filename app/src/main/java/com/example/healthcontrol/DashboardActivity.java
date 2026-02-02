package com.example.healthcontrol;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private TextView tvWelcome, tvAge, tvWeight, tvHeight;
    private TextView tvHeartRate, tvBloodPressure, tvSleep, tvSteps;
    private Button btnHealthData, btnStatistics;
    private SessionManager sessionManager;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        try {
            initializeViews();
            sessionManager = new SessionManager(this);
            dbHelper = new DatabaseHelper(this);

            // Проверяем авторизацию
            if (!sessionManager.isLoggedIn()) {
                redirectToLogin();
                return;
            }

            setupUI();
            setupListeners();
            loadUserData();
            loadTodayHealthData();

        } catch (Exception e) {
            Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void initializeViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvAge = findViewById(R.id.tvAge);
        tvWeight = findViewById(R.id.tvWeight);
        tvHeight = findViewById(R.id.tvHeight);
        tvHeartRate = findViewById(R.id.tvHeartRate);
        tvBloodPressure = findViewById(R.id.tvBloodPressure);
        tvSleep = findViewById(R.id.tvSleep);
        tvSteps = findViewById(R.id.tvSteps);

        btnHealthData = findViewById(R.id.btnHealthData);
        btnStatistics = findViewById(R.id.btnStatistics);
    }

    private void setupUI() {
        // Устанавливаем приветствие из сессии
        String fullName = sessionManager.getFullName();
        String username = sessionManager.getUsername();

        if (fullName != null && !fullName.isEmpty()) {
            tvWelcome.setText("Добро пожаловать, " + fullName + "!");
        } else if (username != null && !username.isEmpty()) {
            tvWelcome.setText("Добро пожаловать, " + username + "!");
        } else {
            tvWelcome.setText("Добро пожаловать!");
        }
    }

    private void setupListeners() {
        btnHealthData.setOnClickListener(v -> {
            startActivity(new Intent(this, HealthDataActivity.class));
        });

        btnStatistics.setOnClickListener(v -> {
            startActivity(new Intent(this, StatisticsActivity.class));
        });
    }

    private void loadUserData() {
        int userId = sessionManager.getUserId();

        dbHelper.getUserData(userId, new DatabaseHelper.DataCallback() {
            @Override
            public void onSuccess(ResultSet resultSet) {
                try {
                    // ВАЖНО: Обрабатываем ResultSet сразу в этом потоке
                    if (resultSet != null && resultSet.next()) {
                        // Читаем данные
                        int age = resultSet.getInt("Age");
                        double weight = resultSet.getDouble("Weight");
                        double height = resultSet.getDouble("Height");
                        String fullName = resultSet.getString("FullName");

                        // Закрываем ResultSet после чтения
                        try {
                            resultSet.close();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                        // Обновляем UI в основном потоке
                        runOnUiThread(() -> {
                            if (age > 0) {
                                tvAge.setText("Возраст: " + age + " лет");
                            } else {
                                tvAge.setText("Возраст: не указан");
                            }

                            if (weight > 0) {
                                tvWeight.setText("Вес: " + weight + " кг");
                            } else {
                                tvWeight.setText("Вес: не указан");
                            }

                            if (height > 0) {
                                tvHeight.setText("Рост: " + height + " см");
                            } else {
                                tvHeight.setText("Рост: не указан");
                            }

                            // Обновляем приветствие, если есть полное имя
                            if (fullName != null && !fullName.isEmpty()) {
                                tvWelcome.setText("Добро пожаловать, " + fullName + "!");
                            }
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
                            tvAge.setText("Возраст: не указан");
                            tvWeight.setText("Вес: не указан");
                            tvHeight.setText("Рост: не указан");
                        });
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    runOnUiThread(() -> {
                        tvAge.setText("Возраст: ошибка");
                        tvWeight.setText("Вес: ошибка");
                        tvHeight.setText("Рост: ошибка");
                    });
                }
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(DashboardActivity.this,
                            "Не удалось загрузить данные: " + error, Toast.LENGTH_SHORT).show();
                    tvAge.setText("Возраст: ошибка");
                    tvWeight.setText("Вес: ошибка");
                    tvHeight.setText("Рост: ошибка");
                });
            }
        });
    }

    private void loadTodayHealthData() {
        int userId = sessionManager.getUserId();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        dbHelper.getTodayHealthData(userId, today, new DatabaseHelper.DataCallback() {
            @Override
            public void onSuccess(ResultSet resultSet) {
                try {
                    if (resultSet != null && resultSet.next()) {
                        int heartRate = resultSet.getInt("HeartRate");
                        int systolic = resultSet.getInt("Systolic");
                        int diastolic = resultSet.getInt("Diastolic");
                        double sleepHours = resultSet.getDouble("SleepHours");
                        int steps = resultSet.getInt("Steps");

                        // Закрываем ResultSet после чтения
                        try {
                            resultSet.close();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                        runOnUiThread(() -> {
                            if (heartRate > 0) {
                                tvHeartRate.setText(heartRate + " уд/мин");
                            } else {
                                tvHeartRate.setText("-- уд/мин");
                            }

                            if (systolic > 0 && diastolic > 0) {
                                tvBloodPressure.setText(systolic + "/" + diastolic);
                            } else {
                                tvBloodPressure.setText("--/--");
                            }

                            if (sleepHours > 0) {
                                tvSleep.setText(sleepHours + " часов");
                            } else {
                                tvSleep.setText("-- часов");
                            }

                            if (steps > 0) {
                                tvSteps.setText(steps + " шагов");
                            } else {
                                tvSteps.setText("-- шагов");
                            }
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
                            tvHeartRate.setText("-- уд/мин");
                            tvBloodPressure.setText("--/--");
                            tvSleep.setText("-- часов");
                            tvSteps.setText("-- шагов");
                        });
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    runOnUiThread(() -> {
                        tvHeartRate.setText("-- уд/мин");
                        tvBloodPressure.setText("--/--");
                        tvSleep.setText("-- часов");
                        tvSteps.setText("-- шагов");
                    });
                }
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    tvHeartRate.setText("-- уд/мин");
                    tvBloodPressure.setText("--/--");
                    tvSleep.setText("-- часов");
                    tvSteps.setText("-- шагов");
                });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Обновляем данные при возвращении на экран
        if (sessionManager != null && sessionManager.isLoggedIn()) {
            loadTodayHealthData();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_logout) {
            logout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void redirectToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void logout() {
        sessionManager.logout();
        Toast.makeText(this, "Вы вышли из системы", Toast.LENGTH_SHORT).show();
        redirectToLogin();
    }
}