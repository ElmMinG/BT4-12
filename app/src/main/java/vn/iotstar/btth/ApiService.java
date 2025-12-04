package vn.iotstar.btth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {

    // 1. Khởi tạo Retrofit
    Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm:ss").create();

    ApiService apiService = new Retrofit.Builder()
            .baseUrl("http://app.iotstar.vn/appfoods/") // Base URL của trường
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService.class);

    // 2. Định nghĩa API Upload
    // Dùng @Multipart vì chúng ta gửi File và Text cùng lúc
    @Multipart
    @POST("updateimages.php")
    Call<Object> uploadImage(
            @Part("id") RequestBody id,        // Gửi ID user
            @Part MultipartBody.Part image     // Gửi file ảnh
    );
}