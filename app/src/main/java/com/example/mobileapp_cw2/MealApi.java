package com.example.mobileapp_cw2;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.ImageView;

import com.android.volley.NoConnectionError;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class MealApi {

    private static final String SEARCH_URL =
            "https://www.themealdb.com/api/json/v1/1/search.php?s=";

    /** Result delivered on the main thread. */
    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    // ---------------- Task 2: exact match (Volley StringRequest) ----------------

    /** Delivers the exactly matching Meal, or null if there is none. */
    public static void findExactMeal(Context context, String input, Callback<Meal> callback) {
        final String wanted = input.trim();

        StringRequest request = new StringRequest(
                com.android.volley.Request.Method.GET,
                SEARCH_URL + encode(wanted),
                response -> {
                    try {
                        callback.onSuccess(parseExactMeal(response, wanted));
                    } catch (JSONException e) {
                        callback.onError("The server sent a response the app could not read.");
                    }
                },
                error -> callback.onError(describeError(error)));

        VolleySingleton.getInstance(context).add(request);
    }

    // ---------------- Task 4: all matches, first N (Volley StringRequest) ----------------

    /** Delivers up to `limit` meals in the order the API returned them. */
    public static void searchMeals(Context context, String input, int limit,
                                   Callback<List<MealSummary>> callback) {
        StringRequest request = new StringRequest(
                com.android.volley.Request.Method.GET,
                SEARCH_URL + encode(input.trim()),
                response -> {
                    try {
                        callback.onSuccess(parseSummaries(response, limit));
                    } catch (JSONException e) {
                        callback.onError("The server sent a response the app could not read.");
                    }
                },
                error -> callback.onError(describeError(error)));

        VolleySingleton.getInstance(context).add(request);
    }

    // ---------------- Images (Volley ImageRequest) ----------------

    /** Downloads and decodes an image, scaled down to at most 800 x 800. */
    public static void loadImage(Context context, String url, Callback<Bitmap> callback) {
        ImageRequest request = new ImageRequest(
                url,
                bitmap -> callback.onSuccess(bitmap),
                800, 800,
                ImageView.ScaleType.CENTER_INSIDE,
                Bitmap.Config.ARGB_8888,
                error -> callback.onError(describeError(error)));

        VolleySingleton.getInstance(context).add(request);
    }

    // ---------------- Parsing (pure Java, unit-testable) ----------------

    /** Returns the meal whose name exactly matches `wanted`, or null. */
    public static Meal parseExactMeal(String json, String wanted) throws JSONException {
        JSONArray meals = mealsArray(json);
        if (meals == null) return null;

        for (int i = 0; i < meals.length(); i++) {
            JSONObject m = meals.getJSONObject(i);
            String name = m.optString("strMeal", "");

            // The API does partial matching, so check for an exact match ourselves
            if (isExactMatch(name, wanted)) {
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
    }

    /** First `limit` meals as title + thumbnail. Empty list if none. */
    public static List<MealSummary> parseSummaries(String json, int limit) throws JSONException {
        List<MealSummary> results = new ArrayList<>();
        JSONArray meals = mealsArray(json);
        if (meals == null) return results;

        int count = Math.min(meals.length(), limit);       // the "first five" rule
        for (int i = 0; i < count; i++) {
            JSONObject m = meals.getJSONObject(i);
            results.add(new MealSummary(
                    m.optString("strMeal", "").trim(),
                    str(m, "strMealThumb")));
        }
        return results;
    }

    /** Case-insensitive match ignoring leading/trailing whitespace. */
    public static boolean isExactMatch(String apiName, String input) {
        if (apiName == null || input == null) return false;
        return apiName.trim().equalsIgnoreCase(input.trim());
    }

    // API returns {"meals": null} (or an empty body) when nothing is found
    private static JSONArray mealsArray(String json) throws JSONException {
        if (json == null || json.trim().isEmpty()) return null;
        JSONObject root = new JSONObject(json);
        if (root.isNull("meals")) return null;
        return root.getJSONArray("meals");
    }

    // JSON null / missing / blank -> Java null (optString would give the text "null")
    private static String str(JSONObject obj, String key) {
        if (obj.isNull(key)) return null;
        String value = obj.optString(key, "").trim();
        return value.isEmpty() ? null : value;
    }

    private static String encode(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s;   // UTF-8 is always supported
        }
    }

    // ---------------- Error handling (Task 5) ----------------

    public static String describeError(VolleyError error) {
        if (error instanceof NoConnectionError) {
            return "No internet connection. Check your network and try again.";
        }
        if (error instanceof TimeoutError) {
            return "The request timed out. Please try again.";
        }
        if (error.networkResponse != null) {
            return "Server error (HTTP " + error.networkResponse.statusCode + ").";
        }
        return "Could not reach the Meal API. Please try again.";
    }
}