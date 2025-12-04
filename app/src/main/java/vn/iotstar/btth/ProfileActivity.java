package vn.iotstar.btth;

import android.Manifest;
import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.bumptech.glide.Glide;

import java.io.File;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_PERMISSION = 10;
    private ImageView imgProfile;
    private Button btnUpload;
    private Uri mUri; // Lưu đường dẫn ảnh tạm thời
    private ProgressDialog progressDialog;

    // Bộ lắng nghe kết quả khi chọn ảnh từ thư viện (Thay cho startActivityForResult cũ)
    private final ActivityResultLauncher<Intent> mActivityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    mUri = result.getData().getData();
                    // Hiển thị ảnh vừa chọn lên ImageView bằng Glide
                    Glide.with(this).load(mUri).into(imgProfile);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Ánh xạ View
        imgProfile = findViewById(R.id.img_profile);
        btnUpload = findViewById(R.id.btn_upload);
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang upload...");

        // 1. Bắt sự kiện click vào ảnh
        imgProfile.setOnClickListener(v -> onClickRequestPermission());

        // 2. Bắt sự kiện click nút Upload
        btnUpload.setOnClickListener(v -> {
            if (mUri != null) {
                uploadImageToServer();
            } else {
                Toast.makeText(this, "Vui lòng chọn ảnh trước!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- XỬ LÝ QUYỀN TRUY CẬP ---
    private void onClickRequestPermission() {
        // Android 13 (API 33) trở lên dùng quyền READ_MEDIA_IMAGES
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                String[] permissions = {Manifest.permission.READ_MEDIA_IMAGES};
                requestPermissions(permissions, REQUEST_CODE_PERMISSION);
            }
        }
        // Android dưới 13 dùng quyền READ_EXTERNAL_STORAGE
        else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                String[] permissions = {Manifest.permission.READ_EXTERNAL_STORAGE};
                requestPermissions(permissions, REQUEST_CODE_PERMISSION);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                Toast.makeText(this, "Bạn cần cấp quyền để chọn ảnh", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // --- MỞ THƯ VIỆN ẢNH ---
    private void openGallery() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        mActivityResultLauncher.launch(Intent.createChooser(intent, "Chọn ảnh"));
    }

    // --- GỌI API UPLOAD ---
    private void uploadImageToServer() {
        progressDialog.show();

        // 1. Lấy đường dẫn file thật từ Uri (Sử dụng class RealPathUtil bạn đã tạo)
        String strRealPath = RealPathUtil.getRealPath(this, mUri);

        if (strRealPath == null) {
            Toast.makeText(this, "Không lấy được đường dẫn ảnh!", Toast.LENGTH_SHORT).show();
            progressDialog.dismiss();
            return;
        }

        File file = new File(strRealPath);

        // 2. Tạo RequestBody cho file ảnh
        // "multipart/form-data" là chuẩn bắt buộc để gửi file
        RequestBody requestBodyImg = RequestBody.create(MediaType.parse("multipart/form-data"), file);
        MultipartBody.Part multipartBodyImg = MultipartBody.Part.createFormData("images", file.getName(), requestBodyImg);

        // 3. Tạo RequestBody cho ID (Ví dụ ID user là 5)
        RequestBody requestId = RequestBody.create(MediaType.parse("multipart/form-data"), "5");

        // 4. Gọi API
        ApiService.apiService.uploadImage(requestId, multipartBodyImg).enqueue(new Callback<Object>() {
            @Override
            public void onResponse(Call<Object> call, Response<Object> response) {
                progressDialog.dismiss();
                if (response.isSuccessful()) {
                    Toast.makeText(ProfileActivity.this, "Upload thành công!", Toast.LENGTH_LONG).show();
                    // Bạn có thể log ra kết quả để xem server trả về gì
                    Log.d("Upload", "Success: " + response.body());
                } else {
                    Toast.makeText(ProfileActivity.this, "Lỗi Server: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Object> call, Throwable t) {
                progressDialog.dismiss();
                Toast.makeText(ProfileActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("UploadError", t.getMessage());
            }
        });
    }
}