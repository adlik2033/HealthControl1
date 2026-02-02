package com.example.healthcontrol;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername, etEmail, etPassword, etConfirmPassword,
            etFullName, etAge, etWeight, etHeight;
    private Button btnRegister;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        initializeViews();
        dbHelper = new DatabaseHelper(this);

        setupListeners();
    }

    private void initializeViews() {
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        etFullName = findViewById(R.id.etFullName);
        etAge = findViewById(R.id.etAge);
        etWeight = findViewById(R.id.etWeight);
        etHeight = findViewById(R.id.etHeight);
        btnRegister = findViewById(R.id.btnRegister);

        TextView tvLoginLink = findViewById(R.id.tvLoginLink);
        tvLoginLink.setOnClickListener(v -> finish());
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();
        String fullName = etFullName.getText().toString().trim();

        String ageStr = etAge.getText().toString().trim();
        String weightStr = etWeight.getText().toString().trim();
        String heightStr = etHeight.getText().toString().trim();

        // Валидация
        if (username.isEmpty() || email.isEmpty() || password.isEmpty() ||
                confirmPassword.isEmpty() || fullName.isEmpty()) {
            showToast("Заполните все обязательные поля");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showToast("Пароли не совпадают");
            return;
        }

        if (password.length() < 6) {
            showToast("Пароль должен быть не менее 6 символов");
            return;
        }

        Integer age = null;
        Double weight = null;
        Double height = null;

        try {
            if (!ageStr.isEmpty()) age = Integer.parseInt(ageStr);
            if (!weightStr.isEmpty()) weight = Double.parseDouble(weightStr);
            if (!heightStr.isEmpty()) height = Double.parseDouble(heightStr);
        } catch (NumberFormatException e) {
            showToast("Проверьте числовые поля");
            return;
        }

        btnRegister.setEnabled(false);
        btnRegister.setText("Регистрация...");

        dbHelper.registerUser(username, email, password, fullName, age, weight, height,
                new DatabaseHelper.AuthCallback() {
                    @Override
                    public void onSuccess(int userId, String username, String email, String fullName) {
                        runOnUiThread(() -> {
                            showToast("Регистрация успешна! Теперь войдите в систему.");
                            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                            intent.putExtra("username", username);
                            startActivity(intent);
                            finish();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            showToast("Ошибка: " + error);
                            btnRegister.setEnabled(true);
                            btnRegister.setText("Зарегистрироваться");
                        });
                    }
                });
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}