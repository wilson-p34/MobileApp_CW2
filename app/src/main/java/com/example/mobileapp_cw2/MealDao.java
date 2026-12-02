package com.example.mobileapp_cw2;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface MealDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)   // skip duplicates silently
    void insertAll(List<Meal> meals);

    @Query("SELECT * FROM meals")
    List<Meal> getAll();

    @Query("SELECT COUNT(*) FROM meals")
    int count();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Meal meal);

    @Query("SELECT * FROM meals WHERE " +
            "meal_name   LIKE '%' || :term || '%' ESCAPE '\\' OR " +
            "ingredient1 LIKE '%' || :term || '%' ESCAPE '\\' OR " +
            "ingredient2 LIKE '%' || :term || '%' ESCAPE '\\' OR " +
            "ingredient3 LIKE '%' || :term || '%' ESCAPE '\\' OR " +
            "ingredient4 LIKE '%' || :term || '%' ESCAPE '\\' " +
            "ORDER BY meal_name")
    List<Meal> search(String term);
}