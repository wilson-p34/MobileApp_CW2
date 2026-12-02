package com.example.mobileapp_cw2;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

public class VolleySingleton {

    public static final String TAG = "MealRequests";

    private static VolleySingleton instance;
    private final RequestQueue queue;

    private VolleySingleton(Context context) {
        queue = Volley.newRequestQueue(context.getApplicationContext());
    }

    public static synchronized VolleySingleton getInstance(Context context) {
        if (instance == null) {
            instance = new VolleySingleton(context);
        }
        return instance;
    }

    public <T> void add(Request<T> request) {
        request.setTag(TAG);
        // 10 s timeout, 1 retry
        request.setRetryPolicy(new DefaultRetryPolicy(10000, 1, 1.0f));
        queue.add(request);
    }

    // Cancel everything still in flight (called when the screen closes)
    public void cancelAll() {
        queue.cancelAll(TAG);
    }
}