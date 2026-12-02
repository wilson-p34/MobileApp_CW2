package com.example.mobileapp_cw2;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(); // Room only

    // Task 2
    private EditText etMealName;
    private TextView tvMessage, tvResult, tvMeals;
    private ImageView ivThumb;
    private Button btnSearch;

    // Task 3
    private EditText etLocalSearch;
    private TextView tvLocalResults;

    // Task 4
    private EditText etWebSearch;
    private TextView tvWebMessage;
    private LinearLayout llWebResults;
    private ImageView ivWebImage;
    private Button btnWebSearch;

    // ---- state that must survive rotation ----
    private String thumbUrl;                                  // Task 2 image currently shown
    private List<MealSummary> webMeals = new ArrayList<>();   // Task 4 titles currently shown
    private MealSummary selectedWebMeal;                      // Task 4 row last tapped
    private boolean apiPending, webPending;                   // requests still in flight

    private static final String K_MSG = "msg";
    private static final String K_RESULT = "result";
    private static final String K_THUMB = "thumb";
    private static final String K_LOCAL = "local";
    private static final String K_WEB_MSG = "webMsg";
    private static final String K_WEB_TITLES = "webTitles";
    private static final String K_WEB_THUMBS = "webThumbs";
    private static final String K_SELECTED = "selected";
    private static final String K_API_PENDING = "apiPending";
    private static final String K_WEB_PENDING = "webPending";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etMealName = findViewById(R.id.etMealName);
        tvMessage = findViewById(R.id.tvMessage);
        tvResult = findViewById(R.id.tvResult);
        tvMeals = findViewById(R.id.tvMeals);
        ivThumb = findViewById(R.id.ivThumb);
        btnSearch = findViewById(R.id.btnSearch);

        etLocalSearch = findViewById(R.id.etLocalSearch);
        tvLocalResults = findViewById(R.id.tvLocalResults);
        Button btnLocalSearch = findViewById(R.id.btnLocalSearch);

        etWebSearch = findViewById(R.id.etWebSearch);
        tvWebMessage = findViewById(R.id.tvWebMessage);
        llWebResults = findViewById(R.id.llWebResults);
        ivWebImage = findViewById(R.id.ivWebImage);
        btnWebSearch = findViewById(R.id.btnWebSearch);

        db = AppDatabase.getInstance(this);

        btnSearch.setOnClickListener(v -> searchMeal());
        btnLocalSearch.setOnClickListener(v -> searchLocal());
        btnWebSearch.setOnClickListener(v -> searchWeb());

        // Seeds on first launch and reloads the saved list after every rotation
        initialiseDatabase();
    }

    // ================= Rotation: save and restore =================

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putString(K_MSG, tvMessage.getText().toString());
        outState.putString(K_RESULT, tvResult.getText().toString());
        outState.putString(K_THUMB, thumbUrl);
        outState.putString(K_LOCAL, tvLocalResults.getText().toString());
        outState.putString(K_WEB_MSG, tvWebMessage.getText().toString());

        ArrayList<String> titles = new ArrayList<>();
        ArrayList<String> thumbs = new ArrayList<>();
        for (MealSummary m : webMeals) {
            titles.add(m.title);
            thumbs.add(m.thumb == null ? "" : m.thumb);      // "" stands in for null
        }
        outState.putStringArrayList(K_WEB_TITLES, titles);
        outState.putStringArrayList(K_WEB_THUMBS, thumbs);
        outState.putInt(K_SELECTED, webMeals.indexOf(selectedWebMeal));   // -1 if none

        outState.putBoolean(K_API_PENDING, apiPending);
        outState.putBoolean(K_WEB_PENDING, webPending);
    }

    // Called after onStart(). The EditTexts have already been restored by super.
    @Override
    protected void onRestoreInstanceState(Bundle s) {
        super.onRestoreInstanceState(s);

        // Task 2
        tvMessage.setText(s.getString(K_MSG, ""));
        tvResult.setText(s.getString(K_RESULT, ""));
        String savedThumb = s.getString(K_THUMB);
        if (savedThumb != null) loadThumb(savedThumb);

        // Task 3
        tvLocalResults.setText(s.getString(K_LOCAL, ""));

        // Task 4: rebuild the list from the saved titles
        tvWebMessage.setText(s.getString(K_WEB_MSG, ""));
        ArrayList<String> titles = s.getStringArrayList(K_WEB_TITLES);
        ArrayList<String> thumbs = s.getStringArrayList(K_WEB_THUMBS);
        webMeals = new ArrayList<>();
        if (titles != null && thumbs != null) {
            for (int i = 0; i < titles.size(); i++) {
                String t = thumbs.get(i);
                webMeals.add(new MealSummary(titles.get(i), t.isEmpty() ? null : t));
            }
        }
        if (!webMeals.isEmpty()) showTitleList(webMeals);

        int sel = s.getInt(K_SELECTED, -1);
        if (sel >= 0 && sel < webMeals.size()) showMealImage(webMeals.get(sel));

        // Requests cancelled by the rotation are simply run again
        if (s.getBoolean(K_API_PENDING)) searchMeal();
        if (s.getBoolean(K_WEB_PENDING)) searchWeb();
    }

    // ================= Task 1: seed the two meals once =================
    private void initialiseDatabase() {
        executor.execute(() -> {
            if (db.mealDao().count() == 0) {
                Meal pork = new Meal(
                        "Sweet and Sour Pork", "Pork", "Chinese",
                        "https://www.themealdb.com/images/media/meals/1529442316.jpg",
                        "Sweet",
                        "https://www.youtube.com/watch?v=mdaBIhgEAMo",
                        "Pork", "Egg", "Water", "Salt");

                Meal chicken = new Meal(
                        "Chicken Marengo", "Chicken", "French",
                        "https://www.themealdb.com/images/media/meals/qpxvuq1511798906.jpg",
                        null,
                        "https://www.youtube.com/watch?v=U33HYUr-0Fw",
                        "Olive Oil", "Mushrooms", "Chicken Legs", "Passata");

                db.mealDao().insertAll(Arrays.asList(pork, chicken));
            }
            loadSavedMeals();
        });
    }

    // ================= Task 2: exact match via Volley, then save =================
    private void searchMeal() {
        String input = etMealName.getText().toString().trim();

        if (input.isEmpty()) {
            etMealName.setError("Please enter a meal name");
            return;
        }
        if (input.length() > 100) {
            etMealName.setError("Meal name is too long");
            return;
        }

        clearResult();
        tvMessage.setText("Searching...");
        btnSearch.setEnabled(false);
        apiPending = true;

        MealApi.findExactMeal(this, input, new MealApi.Callback<Meal>() {
            @Override
            public void onSuccess(Meal meal) {          // main thread
                apiPending = false;

                if (meal == null) {
                    tvMessage.setText("No exact match found for \"" + input + "\".");
                    btnSearch.setEnabled(true);
                    return;
                }

                tvResult.setText(formatMeal(meal));

                // Room must not run on the main thread
                executor.execute(() -> {
                    long rowId = db.mealDao().insert(meal);   // -1 = already saved
                    String status = (rowId == -1)
                            ? "Meal already saved in the database."
                            : "Meal saved to the database.";
                    runOnUiThread(() -> {
                        tvMessage.setText(status);
                        btnSearch.setEnabled(true);
                    });
                    loadSavedMeals();
                });

                if (meal.meal_thumb != null) loadThumb(meal.meal_thumb);
            }

            @Override
            public void onError(String message) {       // main thread
                apiPending = false;
                tvMessage.setText(message);
                btnSearch.setEnabled(true);
            }
        });
    }

    // Thumbnail through Volley's ImageRequest. Also used to rebuild the image after rotation.
    private void loadThumb(String url) {
        thumbUrl = url;
        MealApi.loadImage(this, url, new MealApi.Callback<Bitmap>() {
            @Override
            public void onSuccess(Bitmap bitmap) {
                ivThumb.setImageBitmap(bitmap);
                ivThumb.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                // the details are still shown, just no picture
            }
        });
    }

    private String formatMeal(Meal m) {
        return "Meal: " + m.meal_name + "\n"
                + "Category: " + orNone(m.category) + "\n"
                + "Area: " + orNone(m.area) + "\n"
                + "MealThumb: " + orNone(m.meal_thumb) + "\n"
                + "Tags: " + orNone(m.tags) + "\n"
                + "YouTube: " + orNone(m.youtube) + "\n"
                + "Ingredient1: " + orNone(m.ingredient1) + "\n"
                + "Ingredient2: " + orNone(m.ingredient2) + "\n"
                + "Ingredient3: " + orNone(m.ingredient3) + "\n"
                + "Ingredient4: " + orNone(m.ingredient4);
    }

    private String orNone(String s) {
        return (s == null || s.isEmpty()) ? "None" : s;
    }

    private void clearResult() {
        tvResult.setText("");
        thumbUrl = null;
        ivThumb.setImageDrawable(null);
        ivThumb.setVisibility(View.GONE);
    }

    // Runs on the Room executor thread, posts to the UI
    private void loadSavedMeals() {
        List<Meal> meals = db.mealDao().getAll();

        StringBuilder sb = new StringBuilder();
        for (Meal m : meals) {
            sb.append(m.id).append(". ").append(m.meal_name)
                    .append(" (").append(orNone(m.category)).append(", ")
                    .append(orNone(m.area)).append(")\n");
        }
        runOnUiThread(() -> tvMeals.setText(sb.toString()));
    }

    // ================= Task 3: local substring search (Room, no Volley) =================
    private void searchLocal() {
        String input = etLocalSearch.getText().toString().trim();

        if (input.isEmpty()) {
            etLocalSearch.setError("Please enter a meal or ingredient name");
            return;
        }

        String term = escapeLike(input);

        executor.execute(() -> {
            List<Meal> results = db.mealDao().search(term);

            String text;
            if (results.isEmpty()) {
                text = "No saved meals match \"" + input + "\".";
            } else {
                StringBuilder sb = new StringBuilder();
                sb.append(results.size()).append(" meal(s) found:\n\n");
                for (Meal m : results) {
                    sb.append(formatMeal(m)).append("\n\n");
                }
                text = sb.toString();
            }
            runOnUiThread(() -> tvLocalResults.setText(text));
        });
    }

    // Make user-typed % and _ behave as plain characters inside LIKE
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    // ================= Task 4: web search via Volley, first five =================
    private void searchWeb() {
        String input = etWebSearch.getText().toString().trim();

        if (input.isEmpty()) {
            etWebSearch.setError("Please enter part of a meal title");
            return;
        }

        llWebResults.removeAllViews();
        ivWebImage.setImageDrawable(null);
        ivWebImage.setVisibility(View.GONE);
        webMeals = new ArrayList<>();
        selectedWebMeal = null;
        tvWebMessage.setText("Searching...");
        btnWebSearch.setEnabled(false);
        webPending = true;

        MealApi.searchMeals(this, input, 5, new MealApi.Callback<List<MealSummary>>() {
            @Override
            public void onSuccess(List<MealSummary> meals) {   // main thread
                webPending = false;
                btnWebSearch.setEnabled(true);
                if (meals.isEmpty()) {
                    tvWebMessage.setText("No meals found matching \"" + input + "\".");
                } else {
                    webMeals = meals;
                    tvWebMessage.setText("Tap a meal to see its image:");
                    showTitleList(meals);
                }
            }

            @Override
            public void onError(String message) {
                webPending = false;
                btnWebSearch.setEnabled(true);
                tvWebMessage.setText(message);
            }
        });
    }

    // One clickable row per meal, built at runtime
    private void showTitleList(List<MealSummary> meals) {
        llWebResults.removeAllViews();

        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        float d = getResources().getDisplayMetrics().density;

        for (MealSummary meal : meals) {
            TextView row = new TextView(this);
            row.setText(meal.title);
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            row.setTextColor(Color.parseColor("#005F5F"));
            row.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
            row.setBackgroundResource(tv.resourceId);      // ripple on tap
            row.setClickable(true);
            row.setOnClickListener(v -> showMealImage(meal));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (4 * d);
            llWebResults.addView(row, lp);
        }
    }

    // Volley ImageRequest downloads and decodes off the main thread
    private void showMealImage(MealSummary meal) {
        selectedWebMeal = meal;                 // remembered for rotation

        if (meal.thumb == null) {
            ivWebImage.setVisibility(View.GONE);
            tvWebMessage.setText("No image available for " + meal.title + ".");
            return;
        }

        tvWebMessage.setText("Loading image for " + meal.title + "...");

        MealApi.loadImage(this, meal.thumb, new MealApi.Callback<Bitmap>() {
            @Override
            public void onSuccess(Bitmap bitmap) {
                ivWebImage.setImageBitmap(bitmap);
                ivWebImage.setVisibility(View.VISIBLE);
                tvWebMessage.setText(meal.title);
            }

            @Override
            public void onError(String message) {
                ivWebImage.setVisibility(View.GONE);
                tvWebMessage.setText("Could not load the image for " + meal.title + ". " + message);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        VolleySingleton.getInstance(this).cancelAll();   // stop callbacks into a dead screen
        executor.shutdown();
    }
}