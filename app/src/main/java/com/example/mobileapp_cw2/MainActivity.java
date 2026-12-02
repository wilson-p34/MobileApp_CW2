package com.example.mobileapp_cw2;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.InputStream;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.util.TypedValue;
import android.widget.LinearLayout;

public class MainActivity extends AppCompatActivity {

    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private EditText etMealName;
    private TextView tvMessage, tvResult, tvMeals;
    private ImageView ivThumb;
    private Button btnSearch;
    private EditText etLocalSearch;
    private TextView tvLocalResults;
    private Button btnLocalSearch;
    private EditText etWebSearch;
    private TextView tvWebMessage;
    private LinearLayout llWebResults;
    private ImageView ivWebImage;
    private Button btnWebSearch;

    //future pushes
    //git add .
    //git commit -m "Updated app features"
    //git push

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
        btnLocalSearch = findViewById(R.id.btnLocalSearch);
        etWebSearch = findViewById(R.id.etWebSearch);
        tvWebMessage = findViewById(R.id.tvWebMessage);
        llWebResults = findViewById(R.id.llWebResults);
        ivWebImage = findViewById(R.id.ivWebImage);
        btnWebSearch = findViewById(R.id.btnWebSearch);

        btnWebSearch.setOnClickListener(v -> searchWeb());

        btnLocalSearch.setOnClickListener(v -> searchLocal());

        db = AppDatabase.getInstance(this);

        btnSearch.setOnClickListener(v -> searchMeal());

        initialiseDatabase();
    }

    // ---------- Task 1: seed the two meals once ----------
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

    // ---------- Task 2: validate, call API, display, save ----------
    private void searchMeal() {
        String input = etMealName.getText().toString().trim();

        // Input validation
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

        executor.execute(() -> {
            try {
                Meal meal = MealApi.findExactMeal(input);   // network, background thread

                if (meal == null) {
                    runOnUiThread(() -> {
                        tvMessage.setText("No exact match found for \"" + input + "\".");
                        btnSearch.setEnabled(true);
                    });
                    return;
                }

                // Save to Room (-1 means it was already in the database)
                long rowId = db.mealDao().insert(meal);
                String status = (rowId == -1)
                        ? "Meal already saved in the database."
                        : "Meal saved to the database.";

                Bitmap bitmap = loadBitmap(meal.meal_thumb);

                runOnUiThread(() -> {
                    tvMessage.setText(status);
                    tvResult.setText(formatMeal(meal));
                    if (bitmap != null) {
                        ivThumb.setImageBitmap(bitmap);
                        ivThumb.setVisibility(View.VISIBLE);
                    }
                    btnSearch.setEnabled(true);
                });

                loadSavedMeals();

            } catch (Exception e) {
                runOnUiThread(() -> {
                    tvMessage.setText("Could not retrieve meal. Check your internet connection and try again.");
                    btnSearch.setEnabled(true);
                });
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

    // ---------- Task 3: local substring search ----------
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
    private String escapeLike(String s) {
        return s.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private String orNone(String s) {
        return (s == null || s.isEmpty()) ? "None" : s;
    }

    private Bitmap loadBitmap(String urlString) {
        if (urlString == null) return null;
        try (InputStream in = new URL(urlString).openStream()) {
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }

    private void clearResult() {
        tvResult.setText("");
        ivThumb.setImageDrawable(null);
        ivThumb.setVisibility(View.GONE);
    }

    // Runs on the background thread, posts to the UI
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
    // ---------- Task 4: substring search on the web service ----------
    private void searchWeb() {
        String input = etWebSearch.getText().toString().trim();

        if (input.isEmpty()) {
            etWebSearch.setError("Please enter part of a meal title");
            return;
        }

        // Reset previous results
        llWebResults.removeAllViews();
        ivWebImage.setImageDrawable(null);
        ivWebImage.setVisibility(View.GONE);
        tvWebMessage.setText("Searching...");
        btnWebSearch.setEnabled(false);

        executor.execute(() -> {
            try {
                List<MealSummary> meals = MealApi.searchMeals(input, 5);

                runOnUiThread(() -> {
                    btnWebSearch.setEnabled(true);
                    if (meals.isEmpty()) {
                        tvWebMessage.setText("No meals found matching \"" + input + "\".");
                    } else {
                        tvWebMessage.setText("Tap a meal to see its image:");
                        showTitleList(meals);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnWebSearch.setEnabled(true);
                    tvWebMessage.setText("Could not reach the Meal API. Check your connection and try again.");
                });
            }
        });
    }

    // Build one clickable row per meal, dynamically
    private void showTitleList(List<MealSummary> meals) {
        llWebResults.removeAllViews();

        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);

        for (MealSummary meal : meals) {
            TextView row = new TextView(this);
            row.setText(meal.title);
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            row.setPadding(16, 24, 16, 24);
            row.setBackgroundResource(tv.resourceId);   // ripple feedback on tap
            row.setClickable(true);
            row.setOnClickListener(v -> showMealImage(meal));
            llWebResults.addView(row);
        }
    }

    // Download the thumbnail on the background thread, show it on the UI thread
    private void showMealImage(MealSummary meal) {
        if (meal.thumb == null) {
            ivWebImage.setVisibility(View.GONE);
            tvWebMessage.setText("No image available for " + meal.title + ".");
            return;
        }

        tvWebMessage.setText("Loading image for " + meal.title + "...");

        executor.execute(() -> {
            Bitmap bitmap = loadBitmap(meal.thumb);

            runOnUiThread(() -> {
                if (bitmap != null) {
                    ivWebImage.setImageBitmap(bitmap);
                    ivWebImage.setVisibility(View.VISIBLE);
                    tvWebMessage.setText(meal.title);
                } else {
                    ivWebImage.setVisibility(View.GONE);
                    tvWebMessage.setText("Could not load the image for " + meal.title + ".");
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}