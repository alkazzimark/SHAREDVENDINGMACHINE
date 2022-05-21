package com.xpm.serialport;

import android.util.Log;

import com.xpm.serialport.data.ICommandParse;
import com.xpm.serialport.data.MotorRequestInfo;

import java.util.ArrayList;
import java.util.List;


/**
 * Created by Administrator on 2017/3/28 0028.
 */
public class SerialPortManager {
    private static final String TAG = SerialPortManager.class.getSimpleName();

    private volatile static SerialPortManager instance;

    //串口
    private RealSerialPort mRealSerialPort;


    private SerialPortManager() {
        mRequestInfos = new ArrayList<>();
        mLoggerProvider = new LoggerProvider() {
            @Override
            public void w(String tag, String msg) {
                Log.w(tag, msg);
            }

            @Override
            public void e(String tag, String msg) {
                Log.w(tag, msg);
            }

            @Override
            public void d(String tag, String msg) {
                Log.w(tag, msg);
            }
        };
    }

    //取货指令集合
    private List<MotorRequestInfo> mRequestInfos;
    private int requestCount = 0;
    //外部获取详细日志的接口
    private LoggerProvider mLoggerProvider;

    public static SerialPortManager getInstance() {
        if (instance == null) {
            synchronized (SerialPortManager.class) {
                if (instance == null) {
                    instance = new SerialPortManager();
                }
            }
        }
        return instance;
    }

    /**
     * 获取指定的串口，如果不存在则新建，如果已存在则重新设置回调方法
     *
     * @param path           串口id
     * @param baudrateString 串口波特率
     * @param iCommandParse  回调接口
     * @return 串口
     */
    public void connectSerialPort(String path, String baudrateString, ICommandParse iCommandParse, RealSerialPort.ConnectCallback connectCallback) {
        WriteLogUtil.write("====mRealSerialPort != null=====" + (mRealSerialPort != null));
        if (mRealSerialPort != null) {
            mRealSerialPort.close();
        }
        mRealSerialPort = new RealSerialPort(path, baudrateString, iCommandParse, connectCallback);
    }

    //根据CRC校验工具获取校验码再与指令拼接成完整指令
    private String getCommand(String str) {
        return str + CRCUtils.getCRC(str);
    }

    /**
     * 发送指令
     */
    private void sendCommand(String command) {
        mRealSerialPort.sendCommand(command);
    }

    public void closeSerialPort() {
        this.mRealSerialPort.close();
    }

    /**
     * 开启轮询指令，该指令轮询查询出货指令的执行情况
     * 当确认出货已经成功且检测到货物掉落后将执行ACK指令来清空数据
     * ACK指令执行成功后才可以执行下一个出货指令
     */
    public void checkStatus() {
        String command = getCommand(DeviceKey.getBoardAddress() + Constant.POLL_STSTUS);
        sendCommand(command);
    }

    public void TestDeviceState() {
        String command = getCommand(DeviceKey.BOARD_ADDRESS + Constant.TEST_ACK_DEVICE_CONFIRM);
        sendCommand(command);
    }

    /**
     * 发送ack确认指令
     */
    public void sendAckCommand() {
        String command = getCommand(DeviceKey.getBoardAddress() + Constant.ACK_CONFIRM);
        sendCommand(command);
    }

    public void startMotor(MotorRequestInfo requestInfo) {
        String command;
        WriteLogUtil.write("启动电机  DeviceKey.BOARD_ADDRESS:" + DeviceKey.getBoardAddress());
        if (requestInfo.getType() == 0) {
            command = getCommand(DeviceKey.getBoardAddress() + Constant.START_MOTOR + ByteUtil.decimal2fitHex(requestInfo.getId(), 2));
        } else {
            command = getCommand(DeviceKey.getBoardAddress() + Constant.START_MULTIPLE_MOTOR + ByteUtil.decimal2fitHex(requestInfo.getId(), 2) + ByteUtil.decimal2fitHex(requestInfo.getCount(), 2));
        }
        sendCommand(command);
    }

    private void reset() {
        mRequestInfos.clear();
        requestCount = 0;
    }

    //********************************暴露给外部的API****************************//

    /**
     * 连接所有串口
     * 该方法在application中调用进行初始化
     */
    public void openAllSerial() {

    }

    public void setLoggerProvider(LoggerProvider loggerProvider) {
        mLoggerProvider = loggerProvider;
    }

    public LoggerProvider getLoggerProvider() {
        return mLoggerProvider;
    }

    /**
     * 检查主板状态
     */
    public void checkConnect() {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS + Constant.SEARCH_STATE);
        sendCommand(command);
    }


    /**
     * 温度湿度控制指令
     *
     * @param tempreture 设置温度值
     * @param humidity   设置湿度值
     */
    public void tempControl(int tempreture, int humidity) {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS + Constant.SET_TEMPRETOR + ByteUtil.decimal2fitHex(tempreture, 2) + ByteUtil.decimal2fitHex(humidity, 2));
        sendCommand(command);
    }


    /**
     * 制冷控制
     *
     * @param type 01:制冷开  00：制冷关
     */
    public void refrigerationControl(int type) {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS + Constant.REFRIGERATION_CONTROL + ByteUtil.decimal2fitHex(type, 2));
        sendCommand(command);
    }

    /**
     * 投币器开关
     *
     * @param type 01:制冷开  00：制冷关
     */
    public void cashControl(int type) {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS + Constant.CASH_CONTROL + ByteUtil.decimal2fitHex(type, 2));
        sendCommand(command);
    }

    /**
     * 投币器开关
     *
     * @param
     */
    public void cashRefund(int money) {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS + Constant.CASH_REFUND + ByteUtil.decimal2fitHex(money, 2));
        sendCommand(command);
    }

    /**
     * 药柜内照明灯控制
     *
     * @param type 01:开  00：关
     */
    public void machineLightControl(int type) {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS+ Constant.MACHINE_LIGHT + ByteUtil.decimal2fitHex(type, 2));
        sendCommand(command);
    }


    /**
     * 灯箱控制
     *
     * @param type 01:开  00：关
     */
    public void lightBoxControl(int type) {
        String command = getCommand(DeviceKey.SEARCH_BOARD_ADDRESS + Constant.LIGHT_BOX_CONTROL + ByteUtil.decimal2fitHex(type, 2));
        sendCommand(command);
    }


    /**
     * 日志打印接口
     */
    public interface LoggerProvider {
        void w(String tag, String msg);

        void e(String tag, String msg);

        void d(String tag, String msg);
    }
}
