package com.example.lidoapps.api;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    // BASE_URL HARUS DIUBAH KE AKAR PROJECT
    public static final String BASE_URL = "https://vmrysfgpzktimqbgdshx.supabase.co/";
    
    public static final String API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZtcnlzZmdwemt0aW1xYmdkc2h4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQxMzY0NjEsImV4cCI6MjA3OTcxMjQ2MX0.ooK6hihR8YAU8H7xApmHZolvXjvXaKERP2pD2NpphSE";
    
    public static Retrofit retrofit = null;

    public static Retrofit getClient() {
        if (retrofit == null) {
            
            // 1. BUAT HTTP CLIENT UNTUK MENYISIPKAN HEADER
            OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    okhttp3.Request original = chain.request();
                    okhttp3.Request.Builder builder = original.newBuilder()
                        .addHeader("apikey", API_KEY)
                        .addHeader("Authorization", "Bearer " + API_KEY);

                    // Logic ini sudah benar, akan berfungsi untuk membedakan PostgREST dan Storage
                    if (!original.url().toString().contains("/storage/")) {
                        builder.addHeader("Prefer", "return=representation");
                    }

                    return chain.proceed(builder.build());
                })
                .addInterceptor(new HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
                .build();

            // 2. BUAT OBJEK RETROFIT
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL) // Menggunakan BASE_URL yang baru (root)
                    .client(client) 
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}