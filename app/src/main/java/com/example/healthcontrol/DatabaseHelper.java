package com.example.healthcontrol;

import android.content.Context;
import android.os.AsyncTask;
import android.util.Log;
import java.sql.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class DatabaseHelper {

    public static final String DB_URL = "jdbc:jtds:sqlserver://192.168.147.54:1433/HealthDB;encrypt=false";
    public static final String DB_USER = "is";
    public static final String DB_PASSWORD = "1";

    private Context context;
    private static final String TAG = "DatabaseHelper";

    public DatabaseHelper(Context context) {
        this.context = context;
    }

    public interface AuthCallback {
        void onSuccess(int userId, String username, String email, String fullName);
        void onError(String error);
    }

    public interface DataCallback {
        void onSuccess(ResultSet resultSet);
        void onError(String error);
    }

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return password;
        }
    }

    public void registerUser(String username, String email, String password,
                             String fullName, Integer age, Double weight,
                             Double height, AuthCallback callback) {

        new AsyncTask<Void, Void, String>() {
            private int userId = -1;

            @Override
            protected String doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Регистрация пользователя: " + username);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

                    String hashedPassword = hashPassword(password);
                    String query = "INSERT INTO Users (Username, Email, Password, FullName, Age, Weight, Height) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?)";

                    PreparedStatement stmt = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
                    stmt.setString(1, username);
                    stmt.setString(2, email);
                    stmt.setString(3, hashedPassword);
                    stmt.setString(4, fullName);

                    if (age != null) {
                        stmt.setInt(5, age);
                    } else {
                        stmt.setNull(5, Types.INTEGER);
                    }

                    if (weight != null) {
                        stmt.setDouble(6, weight);
                    } else {
                        stmt.setNull(6, Types.DECIMAL);
                    }

                    if (height != null) {
                        stmt.setDouble(7, height);
                    } else {
                        stmt.setNull(7, Types.DECIMAL);
                    }

                    int rows = stmt.executeUpdate();

                    if (rows > 0) {
                        ResultSet generatedKeys = stmt.getGeneratedKeys();
                        if (generatedKeys.next()) {
                            userId = generatedKeys.getInt(1);
                            Log.d(TAG, "Пользователь создан с ID: " + userId);
                            return "SUCCESS";
                        }
                    }

                    return "Ошибка при создании пользователя";

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка регистрации: " + e.getMessage());
                    return "Ошибка базы данных: " + e.getMessage();
                } finally {
                    try {
                        if (connection != null) connection.close();
                    } catch (SQLException e) {
                        Log.e(TAG, "Ошибка закрытия соединения", e);
                    }
                }
            }

            @Override
            protected void onPostExecute(String result) {
                if (result.equals("SUCCESS")) {
                    callback.onSuccess(userId, username, email, fullName);
                } else {
                    callback.onError(result);
                }
            }
        }.execute();
    }

    public void loginUser(String username, String password, AuthCallback callback) {
        new AsyncTask<Void, Void, String>() {
            private int userId = -1;
            private String resultEmail = "";
            private String resultFullName = "";

            @Override
            protected String doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Вход пользователя: " + username);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

                    String query = "SELECT Id, Email, FullName, Password FROM Users WHERE Username = ?";
                    PreparedStatement stmt = connection.prepareStatement(query);
                    stmt.setString(1, username);

                    ResultSet rs = stmt.executeQuery();

                    if (rs.next()) {
                        String storedPassword = rs.getString("Password");
                        String hashedInputPassword = hashPassword(password);

                        if (storedPassword.equals(hashedInputPassword)) {
                            userId = rs.getInt("Id");
                            resultEmail = rs.getString("Email");
                            resultFullName = rs.getString("FullName");
                            Log.d(TAG, "Успешный вход, ID: " + userId);
                            return "SUCCESS";
                        } else {
                            return "Неверный пароль";
                        }
                    } else {
                        return "Пользователь не найден";
                    }

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка входа: " + e.getMessage());
                    return "Ошибка базы данных: " + e.getMessage();
                } finally {
                    try {
                        if (connection != null) connection.close();
                    } catch (SQLException e) {
                        Log.e(TAG, "Ошибка закрытия соединения", e);
                    }
                }
            }

            @Override
            protected void onPostExecute(String result) {
                if (result.equals("SUCCESS")) {
                    callback.onSuccess(userId, username, resultEmail, resultFullName);
                } else {
                    callback.onError(result);
                }
            }
        }.execute();
    }

    public void getUserData(int userId, DataCallback callback) {
        new AsyncTask<Void, Void, ResultSet>() {
            private String error = null;

            @Override
            protected ResultSet doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Получение данных пользователя ID: " + userId);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

                    String query = "SELECT Age, Weight, Height, FullName FROM Users WHERE Id = ?";
                    PreparedStatement stmt = connection.prepareStatement(query);
                    stmt.setInt(1, userId);

                    // ВАЖНО: Не закрываем соединение здесь!
                    return stmt.executeQuery();

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка получения данных пользователя: " + e.getMessage());
                    error = "Ошибка: " + e.getMessage();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(ResultSet resultSet) {
                if (error != null) {
                    callback.onError(error);
                } else {
                    callback.onSuccess(resultSet);
                }
            }
        }.execute();
    }

    public void saveHealthData(int userId, String date, int heartRate, int systolic,
                               int diastolic, double sleepHours, int steps, DataCallback callback) {

        new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Сохранение данных для userId=" + userId);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

                    String query = "INSERT INTO HealthData (UserId, Date, HeartRate, Systolic, Diastolic, SleepHours, Steps) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?)";

                    PreparedStatement stmt = connection.prepareStatement(query);
                    stmt.setInt(1, userId);
                    stmt.setString(2, date);
                    stmt.setInt(3, heartRate);
                    stmt.setInt(4, systolic);
                    stmt.setInt(5, diastolic);
                    stmt.setDouble(6, sleepHours);
                    stmt.setInt(7, steps);

                    int rows = stmt.executeUpdate();
                    Log.d(TAG, "Данные сохранены, затронуто строк: " + rows);

                    return "SUCCESS";

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка сохранения данных: " + e.getMessage());
                    return "Ошибка: " + e.getMessage();
                } finally {
                    try {
                        if (connection != null) connection.close();
                    } catch (SQLException e) {
                        Log.e(TAG, "Ошибка закрытия соединения", e);
                    }
                }
            }

            @Override
            protected void onPostExecute(String result) {
                if (result.equals("SUCCESS")) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(result);
                }
            }
        }.execute();
    }

    public void getTodayHealthData(int userId, String date, DataCallback callback) {
        new AsyncTask<Void, Void, ResultSet>() {
            private String error = null;

            @Override
            protected ResultSet doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Получение сегодняшних данных для userId=" + userId);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

                    String query = "SELECT TOP 1 * FROM HealthData WHERE UserId = ? AND Date = ? ORDER BY Id DESC";
                    PreparedStatement stmt = connection.prepareStatement(query);
                    stmt.setInt(1, userId);
                    stmt.setString(2, date);

                    return stmt.executeQuery();

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка получения сегодняшних данных: " + e.getMessage());
                    error = "Ошибка: " + e.getMessage();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(ResultSet resultSet) {
                if (error != null) {
                    callback.onError(error);
                } else {
                    callback.onSuccess(resultSet);
                }
            }
        }.execute();
    }

    public void getStatistics(int userId, String fromDate, DataCallback callback) {
        new AsyncTask<Void, Void, ResultSet>() {
            private String error = null;

            @Override
            protected ResultSet doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Получение статистики для userId=" + userId + " с даты: " + fromDate);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

                    String query = "SELECT " +
                            "AVG(CAST(HeartRate AS FLOAT)) as avgHR, " +
                            "AVG(CAST(Systolic AS FLOAT)) as avgSys, " +
                            "AVG(CAST(Diastolic AS FLOAT)) as avgDia, " +
                            "AVG(CAST(SleepHours AS FLOAT)) as avgSleep, " +
                            "SUM(Steps) as totalSteps " +
                            "FROM HealthData " +
                            "WHERE UserId = ? AND Date >= ?";

                    PreparedStatement stmt = connection.prepareStatement(query);
                    stmt.setInt(1, userId);
                    stmt.setString(2, fromDate);

                    return stmt.executeQuery();

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка получения статистики: " + e.getMessage());
                    error = "Ошибка: " + e.getMessage();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(ResultSet resultSet) {
                if (error != null) {
                    callback.onError(error);
                } else {
                    callback.onSuccess(resultSet);
                }
            }
        }.execute();
    }

    public void executeQuery(String query, DataCallback callback) {
        new AsyncTask<Void, Void, ResultSet>() {
            private String error = null;

            @Override
            protected ResultSet doInBackground(Void... voids) {
                Connection connection = null;
                try {
                    Log.d(TAG, "Выполнение запроса: " + query);
                    Class.forName("net.sourceforge.jtds.jdbc.Driver");
                    connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                    Statement stmt = connection.createStatement();

                    // ВАЖНО: Не закрываем соединение здесь!
                    return stmt.executeQuery(query);

                } catch (Exception e) {
                    Log.e(TAG, "Ошибка выполнения запроса: " + e.getMessage());
                    error = "Ошибка запроса: " + e.getMessage();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(ResultSet resultSet) {
                if (error != null) {
                    callback.onError(error);
                } else {
                    callback.onSuccess(resultSet);
                }
            }
        }.execute();
    }
}