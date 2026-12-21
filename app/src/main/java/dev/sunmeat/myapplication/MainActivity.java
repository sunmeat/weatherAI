package dev.sunmeat.myapplication;

import android.os.Bundle;
import android.net.Uri;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

public class MainActivity extends AppCompatActivity {

    private EditText editCity;
    private TextView textWeather;
    private Button buttonWeather;
    private RequestQueue queue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editCity = findViewById(R.id.editCity);
        textWeather = findViewById(R.id.textWeather);
        buttonWeather = findViewById(R.id.buttonWeather);

        queue = Volley.newRequestQueue(this);

        buttonWeather.setOnClickListener(v -> {
            String city = editCity.getText().toString().trim();

            if (city.isEmpty()) {
                editCity.setError("Введіть назву міста");
                return;
            }

            buttonWeather.setEnabled(false);
            textWeather.setText("Завантаження...");

            findCity(city);
        });
    }

    // Отримання географічних координат міста
    private void findCity(String city) {

        String url = "https://geocoding-api.open-meteo.com/v1/search"
                + "?name=" + Uri.encode(city)
                + "&count=1&language=uk&format=json";

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,

                response -> {
                    try {
                        JSONArray results =
                                response.optJSONArray("results");

                        if (results == null || results.length() == 0) {
                            showError("Місто не знайдено");
                            return;
                        }

                        JSONObject location =
                                results.getJSONObject(0);

                        double latitude =
                                location.getDouble("latitude");

                        double longitude =
                                location.getDouble("longitude");

                        String name =
                                location.getString("name");

                        String country =
                                location.optString("country");

                        getWeather(latitude, longitude, name, country);

                    } catch (JSONException e) {
                        showError("Помилка обробки JSON");
                    }
                },

                error -> showError("Помилка пошуку міста")
        );

        queue.add(request);
    }

    // Отримання прогнозу за координатами
    private void getWeather(double latitude,
                            double longitude,
                            String city,
                            String country) {

        String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + latitude
                + "&longitude=" + longitude
                + "&current=temperature_2m,"
                + "relative_humidity_2m,"
                + "apparent_temperature,"
                + "wind_speed_10m"
                + "&daily=temperature_2m_max,"
                + "temperature_2m_min,"
                + "precipitation_probability_max"
                + "&timezone=auto"
                + "&forecast_days=2";

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,

                response -> {
                    try {
                        JSONObject current =
                                response.getJSONObject("current");

                        JSONObject daily =
                                response.getJSONObject("daily");

                        double temperature =
                                current.getDouble("temperature_2m");

                        double feelsLike =
                                current.getDouble("apparent_temperature");

                        int humidity =
                                current.getInt("relative_humidity_2m");

                        double wind =
                                current.getDouble("wind_speed_10m");

                        double tomorrowMin = daily
                                .getJSONArray("temperature_2m_min")
                                .getDouble(1);

                        double tomorrowMax = daily
                                .getJSONArray("temperature_2m_max")
                                .getDouble(1);

                        int precipitation = daily
                                .getJSONArray("precipitation_probability_max")
                                .getInt(1);

                        String tomorrowDate = daily
                                .getJSONArray("time")
                                .getString(1);

                        String result =
                                "📍 " + city + ", " + country
                                        + "\n\n☀ ПОГОДА ЗАРАЗ"
                                        + "\n\n🌡 Температура: " + temperature + " °C"
                                        + "\n🤗 Відчувається як: " + feelsLike + " °C"
                                        + "\n💧 Вологість: " + humidity + "%"
                                        + "\n💨 Вітер: " + wind + " км/год"
                                        + "\n\n📅 ПРОГНОЗ НА ЗАВТРА"
                                        + "\n" + tomorrowDate
                                        + "\n\n🌡 Мінімум: " + tomorrowMin + " °C"
                                        + "\n🌡 Максимум: " + tomorrowMax + " °C"
                                        + "\n🌧 Ймовірність опадів: "
                                        + precipitation + "%";

                        textWeather.setText(result);
                        buttonWeather.setEnabled(true);

                    } catch (JSONException e) {
                        showError("Помилка обробки прогнозу");
                    }
                },

                error -> showError("Не вдалося отримати прогноз")
        );

        queue.add(request);
    }

    private void showError(String message) {
        textWeather.setText(message);
        buttonWeather.setEnabled(true);
    }
}