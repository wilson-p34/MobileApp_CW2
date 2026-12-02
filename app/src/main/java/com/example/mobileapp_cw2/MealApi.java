package com.example.mobileapp_cw2;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class MealApi {

    private static final String SEARCH_URL =
            "https://www.themealdb.com/api/json/v1/1/search.php?s=";

    /**
     * Returns the meal whose name exactly matches the input
     * (ignoring case and leading/trailing whitespace), or null if none matches.
     */
    public static Meal findExactMeal(String input) throws IOException, JSONException {
        String wanted = input.trim();
        URL url = new URL(SEARCH_URL + URLEncoder.encode(wanted, "UTF-8"));

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        try {
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Server returned HTTP " + conn.getResponseCode());
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }

            JSONObject root = new JSONObject(sb.toString());

            // API returns {"meals": null} when nothing is found
            if (root.isNull("meals")) {
                return null;
            }

            JSONArray meals = root.getJSONArray("meals");
            for (int i = 0; i < meals.length(); i++) {
                JSONObject m = meals.getJSONObject(i);
                String name = m.optString("strMeal", "");

                // The API does partial matching, so check for an exact match ourselves
                if (name.trim().equalsIgnoreCase(wanted)) {
                    return new Meal(
                            name.trim(),
                            str(m, "strCategory"),
                            str(m, "strArea"),
                            str(m, "strMealThumb"),
                            str(m, "strTags"),
                            str(m, "strYoutube"),
                            str(m, "strIngredient1"),
                            str(m, "strIngredient2"),
                            str(m, "strIngredient3"),
                            str(m, "strIngredient4"));
                }
            }
            return null;
        } finally {
            conn.disconnect();
        }
    }

    // JSON null / missing / blank -> Java null (optString would give the text "null")
    private static String str(JSONObject obj, String key) {
        if (obj.isNull(key)) return null;
        String value = obj.optString(key, "").trim();
        return value.isEmpty() ? null : value;
    }

    /**
     * Returns up to `limit` meals whose title contains the input (API-side substring match),
     * in the order the API returned them. Empty list if there are none.
     */
    public static List<MealSummary> searchMeals(String input, int limit)
            throws IOException, JSONException {

        URL url = new URL(SEARCH_URL + URLEncoder.encode(input.trim(), "UTF-8"));
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        List<MealSummary> results = new ArrayList<>();
        try {
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Server returned HTTP " + conn.getResponseCode());
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }

            JSONObject root = new JSONObject(sb.toString());
            if (root.isNull("meals")) {
                return results;                     // {"meals": null} -> no matches
            }

            JSONArray meals = root.getJSONArray("meals");
            int count = Math.min(meals.length(), limit);   // keep only the first five
            for (int i = 0; i < count; i++) {
                JSONObject m = meals.getJSONObject(i);
                results.add(new MealSummary(
                        m.optString("strMeal", "").trim(),
                        str(m, "strMealThumb")));
            }
            return results;
        } finally {
            conn.disconnect();
        }
    }
}