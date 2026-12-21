package dev.sunmeat.myapplication;

import android.os.Bundle;
import android.net.Uri;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

public class MainActivity extends AppCompatActivity {

    // Replace with the actual production URL after deploying server/ to Vercel.
    private static final String SERVER_URL =
            "https://weather-ai.vercel.app/api/weather-ai";

    private EditText editCity;
    private TextView textSummary, textWish, textPrediction, textJoke;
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

        textSummary = findViewById(R.id.textSummary);
        textWish = findViewById(R.id.textWish);
        textPrediction = findViewById(R.id.textPrediction);
        textJoke = findViewById(R.id.textJoke);
        queue = Volley.newRequestQueue(this);

        buttonWeather.setOnClickListener(v -> {
            String city = editCity.getText().toString().trim();

            if (city.isEmpty()) {
                editCity.setError("Введіть назву міста");
                return;
            }

            buttonWeather.setEnabled(false);
            textWeather.setText("Завантаження...");
            setAIStatus("Очікування...");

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
                + "wind_speed_10m,weather_code,precipitation"
                + "&daily=temperature_2m_max,"
                + "temperature_2m_min,"
                + "precipitation_probability_max,weather_code"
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

                        JSONArray chances = daily.getJSONArray("precipitation_probability_max");
                        String rainToday = probability(chances, 0);
                        String rainTomorrow = probability(chances, 1);
                        String currentCondition = weatherDescription(current.getInt("weather_code"));
                        String tomorrowCondition = weatherDescription(daily.getJSONArray("weather_code").getInt(1));
                        double precipitationNow = current.getDouble("precipitation");

                        String tomorrowDate = daily
                                .getJSONArray("time")
                                .getString(1);

                        String result =
                                "📍 " + city + ", " + country
                                        + "\n\n☀ ПОГОДА ЗАРАЗ"
                                        + "\n\n🌤 " + currentCondition
                                        + "\n🌡 Температура: " + temperature + " °C"
                                        + "\n🤗 Відчувається як: " + feelsLike + " °C"
                                        + "\n💧 Вологість: " + humidity + "%"
                                        + "\n💨 Вітер: " + wind + " км/год"
                                        + "\n🌧 Поточні опади: " + precipitationNow + " мм"
                                        + "\n☔ Імовірність опадів сьогодні: " + rainToday
                                        + "\n\n📅 ПРОГНОЗ НА ЗАВТРА"
                                        + "\n" + tomorrowDate
                                        + "\n\n🌤 " + tomorrowCondition
                                        + "\n🌡 Мінімум: " + tomorrowMin + " °C"
                                        + "\n🌡 Максимум: " + tomorrowMax + " °C"
                                        + "\n🌧 Ймовірність опадів: "
                                        + rainTomorrow;

                        textWeather.setText(result);
                        getAIWeather(city + ", " + country, result);

                    } catch (JSONException e) {
                        showError("Помилка обробки прогнозу");
                    }
                },

                error -> showError("Не вдалося отримати прогноз")
        );

        request.setShouldCache(false);
        queue.add(request);
    }

    // Запит №3: надсилаємо прогноз на власний сервер, а не API-ключ.
    private void getAIWeather(String city, String weather) {
        textSummary.setText("ШІ аналізує погоду...");
        textWish.setText("ШІ вигадує комплімент...");
        textPrediction.setText("ШІ готує передбачення...");
        textJoke.setText("ШІ вигадує жарт...");

        JSONObject body = new JSONObject();
        try {
            body.put("city", city);
            body.put("weather", weather);
        } catch (JSONException e) {
            showAIError();
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST, SERVER_URL, body,
                response -> {
                    try {
                        String summary = response.getString("summary");
                        String wish = response.getString("wish");
                        String prediction = response.getString("prediction");
                        String joke = response.getString("joke");

                        textSummary.setText(summary);
                        textWish.setText(wish);
                        textPrediction.setText(prediction);
                        textJoke.setText(joke);
                        buttonWeather.setEnabled(true);
                    } catch (JSONException e) {
                        showAIError();
                    }
                },
                error -> showAIError()
        );
        request.setRetryPolicy(new DefaultRetryPolicy(100000, 0, 1.0f));
        request.setShouldCache(false);
        queue.add(request);
    }

    private static String probability(JSONArray array, int index) {
        return array.isNull(index) ? "невідомо" : array.optInt(index) + "%";
    }

    // Коди погодних умов WMO, які використовує Open-Meteo.
    private static String weatherDescription(int code) {
        switch (code) {
            case 0: return "Ясно";
            case 1: return "Переважно ясно";
            case 2: return "Мінлива хмарність";
            case 3: return "Хмарно";
            case 45: case 48: return "Туман";
            case 51: case 53: case 55: return "Мряка";
            case 56: case 57: return "Крижана мряка";
            case 61: case 63: case 65: return "Дощ";
            case 66: case 67: return "Крижаний дощ";
            case 71: case 73: case 75: case 77: return "Сніг";
            case 80: case 81: case 82: return "Злива";
            case 85: case 86: return "Снігопад";
            case 95: case 96: case 99: return "Гроза";
            default: return "Невідомі погодні умови";
        }
    }

    private void setAIStatus(String message) {
        textSummary.setText(message);
        textWish.setText(message);
        textPrediction.setText(message);
        textJoke.setText(message);
    }

    private void showAIError() {
        setAIStatus("—");
        textSummary.setText("ШІ тимчасово недоступний. Спробуйте ще раз.");
        buttonWeather.setEnabled(true);
    }

    @Override
    protected void onDestroy() {
        queue.stop();
        super.onDestroy();
    }

    private void showError(String message) {
        textWeather.setText(message);
        setAIStatus("—");
        buttonWeather.setEnabled(true);
    }
}