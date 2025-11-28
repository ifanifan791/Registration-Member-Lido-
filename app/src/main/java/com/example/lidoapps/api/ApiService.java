package com.example.lidoapps.api;

import com.example.lidoapps.models.RegisterRequest;
import com.example.lidoapps.models.RegisterResponse;
import com.example.lidoapps.models.LoginRequest;
import com.example.lidoapps.models.LoginResponse;
import com.example.lidoapps.models.Location;

import java.util.List;
import java.util.Map;

import okhttp3.RequestBody;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.Query;
import retrofit2.http.Part;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Url;

public interface ApiService {

    // REGISTER MEMBER
    @POST("rest/v1/members")
    Call<List<RegisterResponse>> registerMember(@Body RegisterRequest request);

    // LOGIN
    @POST("rest/v1/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    // GET MASTER DATA
    @GET("rest/v1/locations")
    Call<List<Location>> getLocations();


    // ===============================
    // UPLOAD FOTO KE SUPABASE STORAGE
    // ===============================
// Ini adalah overload yang sekarang digunakan
    @PUT("storage/v1/object/{bucket}/{path}")
    Call<ResponseBody> uploadImageRaw(
            @Header("x-upsert") String upsert,
            @Path("bucket") String bucket,
            @Path("path") String path,
            @Body RequestBody fileBody
    );
    @PUT("storage/v1/object/public/{path}")
    Call<ResponseBody> uploadImageRaw(
            @Path(value = "path", encoded = true) String path,
            @Body RequestBody file
    );

}

