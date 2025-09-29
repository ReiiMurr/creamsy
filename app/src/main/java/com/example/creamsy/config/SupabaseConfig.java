package com.example.creamsy.config;

import okhttp3.OkHttpClient;

public class SupabaseConfig {
    public static final String SUPABASE_URL = "https://eazgolpbfjmwjgyyzyol.supabase.co";
    public static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImVhemdvbHBiZmptd2pneXl6eW9sIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NTQ5ODA5NTYsImV4cCI6MjA3MDU1Njk1Nn0.ULszukusqbgpLHP0DlQYylFbM_4MExFnbmbPpcnjrJ8";
    
    private static OkHttpClient httpClient;
    
    public static OkHttpClient getHttpClient() {
        if (httpClient == null) {
            httpClient = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {
                        okhttp3.Request original = chain.request();
                        okhttp3.Request.Builder requestBuilder = original.newBuilder()
                                .header("apikey", SUPABASE_ANON_KEY)
                                .header("Authorization", "Bearer " + SUPABASE_ANON_KEY)
                                .header("Content-Type", "application/json")
                                .header("Accept", "application/json")
                                .header("Prefer", "return=representation");
                        okhttp3.Request request = requestBuilder.build();
                        
                        // Add logging for debugging
                        android.util.Log.d("SupabaseConfig", "Making request to: " + request.url());
                        android.util.Log.d("SupabaseConfig", "Headers: " + request.headers());
                        
                        return chain.proceed(request);
                    })
                    .build();
        }
        return httpClient;
    }
}
