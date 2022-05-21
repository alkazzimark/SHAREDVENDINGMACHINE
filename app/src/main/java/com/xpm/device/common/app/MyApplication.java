package com.xpm.device.common.app;

import android.app.Application;
import android.util.Log;
import android.widget.Toast;

import com.decard.NDKMethod.BasicOper;
import com.xpm.serialport.WriteLogUtil;

public class MyApplication extends Application {
    private static MyApplication instance;
    private BasicOper oper;
    private int reqPermission = 0;
    private int isStart = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        initOper();
    }

    private void initOper() {
        WriteLogUtil.write("====initOper======");
        oper = new BasicOper();
        reqPermission = oper.dc_AUSB_ReqPermission(this);
        WriteLogUtil.write("====reqPermission：" + reqPermission);
        if (reqPermission == -1) {
            Log.e("##", "--身份证识别usb---USB初始化错误！-----");
            Toast.makeText(this, "USB初始化错误！", Toast.LENGTH_SHORT).show();
        } else if (reqPermission == -1) {
            Log.e("##", "--身份证识别usb---未寻找到符合指定VID,PID的设备！-----");
            Toast.makeText(this, "未寻找到符合指定VID,PID的设备！", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        oper.dc_exit();
    }

    public BasicOper getOper() {
        return oper;
    }

    public int Open(int i, String port) {
        Log.e("##", "-------Open-----");
        if (i == 0) {
            isStart = oper.dc_open("COM", this, port, 115200);
        } else {
            while (true) {
                if (oper.dc_open("AUSB", this, null, 0) > 0) {
                    isStart = 1;
                    break;
                }
            }
        }
        if (isStart > 0) {
            Log.e("##", "--身份证识别usb---打开设备成功！-----");
            Toast.makeText(this, "打开设备成功！", Toast.LENGTH_SHORT).show();
            return 1;
        } else {
            Log.e("##", "---身份证识别usb--打开设备失败！-----");
            Toast.makeText(this, "打开设备失败！", Toast.LENGTH_SHORT).show();
        }
        return 0;
    }

    public static MyApplication getInstance() {
        return instance;
    }
}

