package vn.iotstar.btth;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.pm.PackageManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import java.io.IOException;
import java.util.UUID;

public class ControlActivity extends AppCompatActivity {

    Button btnOn, btnOff;
    // 1. CẤU HÌNH ĐỊA CHỈ MAC Ở ĐÂY
    // Nếu bạn có thiết bị thật (HC-05), hãy thay đổi chuỗi này thành địa chỉ MAC của nó.
    // Ví dụ: "98:D3:31:F6:42:D1". Nếu chưa có, cứ để null, code bên dưới sẽ xử lý để không bị crash.
    String address = null;

    BluetoothAdapter myBluetooth = null;
    BluetoothSocket btSocket = null;
    private boolean isBtConnected = false;
    static final UUID myUUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_control);

        // Bạn có thể nhận địa chỉ từ Intent nếu có Activity quét Bluetooth trước đó
        // if (getIntent().hasExtra("device_address")) {
        //     address = getIntent().getStringExtra("device_address");
        // }

        btnOn = findViewById(R.id.btnOn);
        btnOff = findViewById(R.id.btnOff);

        // Bắt đầu kết nối
        new ConnectBT().execute();

        btnOn.setOnClickListener(v -> sendSignal("1"));
        btnOff.setOnClickListener(v -> sendSignal("0"));
    }

    private void sendSignal(String number) {
        if (btSocket != null) {
            try {
                btSocket.getOutputStream().write(number.getBytes());
                Toast.makeText(this, "Đã gửi: " + number, Toast.LENGTH_SHORT).show();
            } catch (IOException e) {
                Toast.makeText(this, "Lỗi gửi dữ liệu", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Chưa kết nối thiết bị", Toast.LENGTH_SHORT).show();
        }
    }

    private class ConnectBT extends AsyncTask<Void, Void, Void> {
        private boolean ConnectSuccess = true;

        @Override
        protected Void doInBackground(Void... devices) {
            try {
                // 2. QUAN TRỌNG: KIỂM TRA ĐỊA CHỈ TRƯỚC KHI KẾT NỐI
                // Đoạn này giúp app không bị Crash nếu address đang là null
                if (address == null || address.isEmpty()) {
                    ConnectSuccess = false;
                    return null;
                }

                if (btSocket == null || !isBtConnected) {
                    myBluetooth = BluetoothAdapter.getDefaultAdapter();
                    BluetoothDevice dispositivo = myBluetooth.getRemoteDevice(address);

                    if (ActivityCompat.checkSelfPermission(ControlActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        return null;
                    }

                    btSocket = dispositivo.createInsecureRfcommSocketToServiceRecord(myUUID);
                    BluetoothAdapter.getDefaultAdapter().cancelDiscovery();
                    btSocket.connect();
                }
            } catch (IOException e) {
                ConnectSuccess = false;
            } catch (IllegalArgumentException e) {
                // Bắt thêm lỗi sai định dạng địa chỉ MAC
                ConnectSuccess = false;
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void result) {
            super.onPostExecute(result);
            if (!ConnectSuccess) {
                // Nếu không có địa chỉ hoặc kết nối lỗi, thông báo nhẹ nhàng thay vì sập app
                Toast.makeText(ControlActivity.this, "Kết nối thất bại (Chưa có địa chỉ MAC)", Toast.LENGTH_LONG).show();
                // finish(); // Bạn có thể comment dòng này lại để giữ màn hình không bị đóng
            } else {
                Toast.makeText(ControlActivity.this, "Đã kết nối thành công", Toast.LENGTH_SHORT).show();
                isBtConnected = true;
            }
        }
    }
}