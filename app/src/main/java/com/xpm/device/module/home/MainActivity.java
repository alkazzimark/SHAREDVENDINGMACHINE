package com.xpm.device.module.home;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.xpm.device.R;
import com.xpm.device.common.utils.ToastUtils;
import com.xpm.serialport.DeviceKey;
import com.xpm.serialport.SerialPortManager;
import com.xpm.serialport.VendingSerialHelper;
import com.xpm.serialport.callback.DeviceStateCallBack;
import com.xpm.serialport.callback.MachineLightCallback;
import com.xpm.serialport.callback.OnGlobalErrorListener;
import com.xpm.serialport.callback.RefrigerationControlCallback;
import com.xpm.serialport.callback.SerialInitCallback;
import com.xpm.serialport.callback.VendingStoreSerialCallback;
import com.xpm.serialport.data.CheckStatusInfo;
import com.xpm.serialport.data.MotorRequestInfo;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private TextView tvId;
    private Button btnClear;           //清空日志
    private Button btnOther;
    private VendingSerialHelper mDrugSellSerialHelper;
    private TextView tvTemp;

    private EditText mEtSingle;
    private Button mBtnRun;

    private EditText mEtStart;
    private EditText mEtEnd;
    private Button mBtnRunBetween;
    private EditText mAddress;

    private EditText mEtLimit;
    private Button mBtnRunLimit;
    private Button mBtnStopLimit;

    private RecyclerView recyclerView;
    private List<MotorRequestInfo> requestMotors;
    private StringBuilder mLogBuilder;
    private List<LogInfo> logInfos;
    private LogAdapter adapter;

    private Handler mLogHangler;
    private SharedPreferences sharedPreferences;

    private Button btn_open_door_light, btn_close_door_light;
    private Button btn_open_code, btn_close_code;
    private Button btn_device;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE}, 200);
            } else {
                initLocalLog();
            }
        } else {
            initLocalLog();
        }
        initView();
        initData();
    }

    private void initLocalLog() {
        File dir = new File(Environment
                .getExternalStorageDirectory() + File.separator + "Test" + File.separator + "log");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        SimpleDateFormat formater = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        final File logFile = new File(dir, formater.format(new Date()) + ".txt");
        HandlerThread handlerThread = new HandlerThread("log");
        handlerThread.start();
        mLogHangler = new Handler(handlerThread.getLooper()) {
            @Override
            public void handleMessage(Message msg) {
                if (null != logFile) {
                    String message = msg.obj.toString();
                    BufferedWriter writer = null;
                    try {
                        writer = new BufferedWriter(new FileWriter(logFile, true), 1024);
                        writer.write(message);
                        writer.newLine();
                    } catch (IOException e) {

                    } finally {
                        if (writer != null) {
                            try {
                                writer.close();
                            } catch (IOException e) {

                            }
                        }
                    }
                }
            }
        };
    }

    private void initView() {
        tvId = findViewById(R.id.tv_id);
        tvTemp = findViewById(R.id.tv_temp);
        btn_device = findViewById(R.id.btn_device);
        mEtLimit = findViewById(R.id.et_limit);
        mBtnRunLimit = findViewById(R.id.btn_run_et_limit);
        mBtnStopLimit = findViewById(R.id.btn_stop_et_limit);
        mAddress = findViewById(R.id.et_address);

        mEtSingle = findViewById(R.id.et_single);
        mBtnRun = findViewById(R.id.btn_run_monitor_single);
        requestMotors = new ArrayList<>();
        logInfos = new ArrayList<>();

        mBtnStopLimit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                requestMotors.clear();
                mDrugSellSerialHelper.stopMotor();
            }
        });

        mBtnRunLimit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startLimit();
            }
        });

        btn_device.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.startDevice();
            }
        });

        mBtnRun.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (TextUtils.isEmpty(mEtSingle.getText())) {
                    ToastUtils.show("请输入电机号");
                    return;
                }
                hideInput();
                int id = Integer.valueOf(mEtSingle.getText().toString());
                String cargoBoard = "1";
                if (!TextUtils.isEmpty(mAddress.getText().toString().trim())) {
                    cargoBoard = mAddress.getText().toString().trim();
                }

                int cargo = Integer.valueOf(cargoBoard);

                requestMotors.clear();
                requestMotors.add(new MotorRequestInfo(0, cargo, id,1));
                MainActivity.this.startMotors(false);
            }
        });

        mEtStart = findViewById(R.id.et_start);
        mEtEnd = findViewById(R.id.et_end);
        mBtnRunBetween = findViewById(R.id.btn_run_monitor_between);
        mBtnRunBetween.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestMotors.clear();
                if (TextUtils.isEmpty(mEtStart.getText()) || TextUtils.isEmpty(mEtEnd.getText())) {
                    ToastUtils.show("请输入起始机号以及结束机号");
                    return;
                }
                try {
                    hideInput();
                    int start = Integer.valueOf(mEtStart.getText().toString());
                    int end = Integer.valueOf(mEtEnd.getText().toString());
                    String cargoBoard = "1";
                    if (!TextUtils.isEmpty(mAddress.getText().toString().trim())) {
                        cargoBoard = mAddress.getText().toString().trim();
                    }

                    int cargo = Integer.valueOf(cargoBoard);

                    for (int i = start; i <= end; i++) {
                        MotorRequestInfo info = new MotorRequestInfo(0, cargo, i, 1);
                        requestMotors.add(info);
                    }
                    MainActivity.this.startMotors(false);
                } catch (Exception e) {
                    ToastUtils.show("输入格式不正确");
                }
            }
        });

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LogAdapter();
        recyclerView.setAdapter(adapter);


        mLogBuilder = new StringBuilder();

        mDrugSellSerialHelper = VendingSerialHelper.getInstance();
        mDrugSellSerialHelper.connectSerialPortAndGetId(new SerialInitCallback() {
            @Override
            public void onConnectSuccess(String id) {
                tvId.setTextColor(Color.parseColor("#ff333333"));
                tvId.setText("已连接");
            }

            @Override
            public void onConnectError(int errCode, String errMsg) {
                tvId.setTextColor(Color.parseColor("#ffFF0000"));
                tvId.setText(errMsg);
            }

            @Override
            public void onPollCommandResponse(CheckStatusInfo checkStatusInfo) {
                tvTemp.setText(String.format("温度：%d℃  湿度：%d", checkStatusInfo.getCurrentTemp(), checkStatusInfo.getCurrentHumidity()));
                SimpleDateFormat formater = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String s = formater.format(new Date()) + "    " + tvTemp.getText();
                mLogHangler.sendMessage(mLogHangler.obtainMessage(0, s));
                addLog(tvTemp.getText().toString(), 0);
            }
        });
        mDrugSellSerialHelper.setOnGlobalErrorListener(new OnGlobalErrorListener() {
            @Override
            public void onError(int type, String errorMsg) {
                addLog("错误码：" + type + "   " + errorMsg, 1);
            }
        });

        btnClear = findViewById(R.id.btn_clear);
        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                logInfos.clear();
                adapter.notifyDataSetChanged();
            }
        });
        btnOther = findViewById(R.id.btn_other);
        btnOther.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(MainActivity.this, OtherTestActivity.class);
                startActivity(intent);
            }
        });
        requestMotors = new ArrayList<>();
        btn_open_door_light = findViewById(R.id.btn_open_door_light);
        btn_open_door_light.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                machineLightControl(1);
            }
        });
        btn_close_door_light = findViewById(R.id.btn_close_door_light);
        btn_close_door_light.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                machineLightControl(0);
            }
        });
        btn_open_code = findViewById(R.id.btn_open_code);
        btn_open_code.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                refrigerationControl(1);
            }
        });
        btn_close_code = findViewById(R.id.btn_close_code);
        btn_close_code.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                refrigerationControl(0);
            }
        });
    }

    private void startDevice() {
        this.mDrugSellSerialHelper.deviceState(new DeviceStateCallBack() {
            @Override
            public void onsuccess(String code) {
                String regex = "(.{2})";
                code = code.replaceAll(regex, "$1 ");
                addLog(code, 0);
            }
        });
    }

    private void startLimit() {
        if (TextUtils.isEmpty(mEtLimit.getText())) {
            ToastUtils.show("请输入货道总数");
            return;
        }
        requestMotors.clear();
        try {
            hideInput();
            int limit = Integer.valueOf(mEtLimit.getText().toString().trim());
            String cargoBoard = "1";
            if (!TextUtils.isEmpty(mAddress.getText().toString().trim())) {
                cargoBoard = mAddress.getText().toString().trim();
            }

            int cargo = Integer.valueOf(cargoBoard);
            for (int i = 1; i <= limit; i++) {
                MotorRequestInfo info = new MotorRequestInfo(0, cargo, i, 1);
                requestMotors.add(info);
            }
            MainActivity.this.startMotors(true);
        } catch (Exception e) {
            ToastUtils.show("输入格式不正确");
        }
    }

    private void startMotors(final boolean limit) {
        this.mDrugSellSerialHelper.startMotor(requestMotors, new VendingStoreSerialCallback() {
            @Override
            public void onGoodDropSuccess(MotorRequestInfo info, int index) {
                addLog("第" + (100 - info.getId()) + "号货道掉货检测成功", 0);
                if (requestMotors.size() - 1 == index) {
                    if (limit) {
                        startLimit();
                    }
                }
            }

            @Override
            public void onGoodDropError(MotorRequestInfo info, int index, String errMsg) {
                addLog("第" + (100 - info.getId()) + "号货道掉货光眼未检查到物体", 1);
                if (requestMotors.size() - 1 == index) {
                    if (limit) {
                        startLimit();
                    }
                }
            }

            @Override
            public void onDoorOpen() {
                addLog("开门", 0);
            }

            @Override
            public void onDoorError() {
                addLog("门控制失败", 0);
            }

            @Override
            public void onDoorClose() {
                addLog("关门", 0);
            }

            @Override
            public void onGoodTakeOver() {
                addLog("传送带控制", 0);
            }

            @Override
            public void onOtherError(int errCode, String errMsg) {
                addLog(errMsg, 1);
            }

            @Override
            public void onConnectError() {
                addLog("串口连接失败", 0);
            }
        });
    }

    private void refrigerationControl(final int type) {
        mDrugSellSerialHelper.refrigerationControl(type, new RefrigerationControlCallback() {
            @Override
            public void onConnectError() {

            }

            @Override
            public void onOtherError(int code, String msg) {

            }

            @Override
            public void onRefrigerationControlSuccess() {
                addLog("制冷控制" + (type == 0 ? "关闭成功" : "打开成功"), 0);
            }
        });
    }

    private void machineLightControl(final int type) {
        this.mDrugSellSerialHelper.machineLightControl(type, new MachineLightCallback() {
            @Override
            public void onsuccess() {
                addLog("药柜内照明灯" + (type == 0 ? "关闭成功" : "打开成功"), 0);
            }

            @Override
            public void onError(int errCode, String errMsg) {
                addLog(errMsg, 1);
            }
        });
    }

    class LogAdapter extends RecyclerView.Adapter<LogAdapter.ViewHolder> {


        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_log, null);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            LogInfo info = logInfos.get(position);
            if (info.getType() == 1) {
                holder.textView.setTextColor(Color.RED);
            } else {
                holder.textView.setTextColor(Color.parseColor("#ff555555"));
            }
            holder.textView.setText(info.getMsg());
        }

        @Override
        public int getItemCount() {
            return logInfos.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView textView;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                textView = itemView.findViewById(R.id.text);
            }
        }
    }

    /**
     * 打印日志
     */
    private void initData() {
        sharedPreferences = getSharedPreferences("demo", Context.MODE_PRIVATE);
        String boardId = sharedPreferences.getString("boardId", DeviceKey.BOARD_ADDRESS);
        DeviceKey.BOARD_ADDRESS = boardId;
        SerialPortManager.getInstance().setLoggerProvider(new SerialPortManager.LoggerProvider() {
            @Override
            public void w(String tag, String msg) {
                Log.e(tag, msg);
                addLog(msg, 0);
            }

            @Override
            public void e(String tag, String msg) {
                Log.e(tag, msg);
                addLog(msg, 1);
            }

            @Override
            public void d(String tag, String msg) {
                Log.e(tag, msg);
                addLog(msg, 0);
            }
        });
    }

    private void addLog(String log, int type) {
        logInfos.add(new LogInfo(log, type));
        adapter.notifyDataSetChanged();
        recyclerView.smoothScrollToPosition(adapter.getItemCount() - 1);
    }

    protected void hideInput() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View v = getWindow().peekDecorView();
        if (null != v) {
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == 200) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initLocalLog();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mLogHangler.getLooper().quit();
    }
}
