package com.example.mobileapp_cw2;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "meals",
        indices = {@Index(value = {"meal_name"}, unique = true)})
public class Meal {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String meal_name;
    public String category;
    public String area;
    public String meal_thumb;
    public String tags;        // may be null (Chicken Marengo)
    public String youtube;
    public String ingredient1;
    public String ingredient2;
    public String ingredient3;
    public String ingredient4;

    public Meal(String meal_name, String category, String area, String meal_thumb,
                String tags, String youtube, String ingredient1, String ingredient2,
                String ingredient3, String ingredient4) {
        this.meal_name = meal_name;
        this.category = category;
        this.area = area;
        this.meal_thumb = meal_thumb;
        this.tags = tags;
        this.youtube = youtube;
        this.ingredient1 = ingredient1;
        this.ingredient2 = ingredient2;
        this.ingredient3 = ingredient3;
        this.ingredient4 = ingredient4;
    }
}