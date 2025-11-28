package com.example.lidoapps.models;

import com.google.gson.annotations.SerializedName;

public class UploadResponse {

    /**
     * For Supabase Storage PUT upload, the response contains "Key" which is the path.
     * The public URL is constructed as: https://[project-ref].storage.supabase.co/storage/v1/object/public/[bucket]/[path]
     */
    @SerializedName("Key")
    private String key;

    public String getKey() {
        return key;
    }

    public String getPublicUrl() {
        if (key != null) {
            return "https://vmrysfgpzktimqbgdshx.storage.supabase.co/storage/v1/object/public/KTP/" + key;
        }
        return null;
    }
}
