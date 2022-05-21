package com.xpm.serialport;


import androidx.annotation.NonNull;

import com.xpm.serialport.callback.CashControlCallBack;
import com.xpm.serialport.callback.DeviceStateCallBack;
import com.xpm.serialport.callback.LightControlCallback;
import com.xpm.serialport.callback.MachineLightCallback;
import com.xpm.serialport.callback.OnGlobalErrorListener;
import com.xpm.serialport.callback.RefrigerationControlCallback;
import com.xpm.serialport.callback.RefundControlCallBack;
import com.xpm.serialport.callback.SerialInitCallback;
import com.xpm.serialport.callback.TempControlCallBack;
import com.xpm.serialport.callback.TempGetCallBack;
import com.xpm.serialport.callback.VendingStoreSerialCallback;
import com.xpm.serialport.data.CheckStatusInfo;
import com.xpm.serialport.data.ICommandParse;
import com.xpm.serialport.data.MotorRequestInfo;

import java.util.ArrayList;
import java.util.List;

import static com.xpm.serialport.Constant.CASH_CONTROL;
import static com.xpm.serialport.Constant.CASH_REFUND;
import static com.xpm.serialport.Constant.REFRIGERATION_CONTROL;
import static com.xpm.serialport.Constant.SET_TEMPRETOR;
import static com.xpm.serialport.ErrorCode.ERROR_READ_COMMAND_TIMEOUT;


public class VendingSerialHelper {
    private static final int maxPollCommandExceptionTimes = 10;

    private static VendingSerialHelper instance;
    private SerialPortManager mSerialPortManager;

    private VendingStoreSerialCallback mSellCallback;
    private SerialInitCallback mInitCallback;
    private LightControlCallback mLightControlCallback;
    private TempControlCallBack mTempControlCallBack;
    private TempGetCallBack mTempGetCallBack;
    private OnGlobalErrorListener mOnGlobalErrorListener;
    private RefrigerationControlCallback mRefrigerationControlCallback;
    private CashControlCallBack cashControlCallBack;
    private RefundControlCallBack refundControlCallBack;

    private MachineLightCallback mMachineLightCallback;

    private @SerialState
    int mState = SerialState.NONE;
    private boolean isConnect;

    //需要出货列表
    private List<MotorRequestInfo> mMotorRequestInfoList;
    //当前指定的需要出货的position
    private int currentPosition;

    //轮询指令异常重试次数
    private int pollCommandExceptionTimes = 0;

    private int gateTag;
    private Device mDevice;

    private CommonParseImpl mCommonParse;
    private int maxReconnectNum = 0;

    public static VendingSerialHelper getInstance() {
        if (instance == null) {
            synchronized (VendingSerialHelper.class) {
                if (instance == null) {
                    instance = new VendingSerialHelper();
                }
            }
        }
        return instance;
    }

    private VendingSerialHelper() {
        mSerialPortManager = SerialPortManager.getInstance();
        mMotorRequestInfoList = new ArrayList<>();
        mDevice = Device.getSearchInfoDevice();
        mCommonParse = new CommonParseImpl();
    }

    /**
     * 设置串口，不设置默认 Device.getSearchInfoDevice()
     *
     * @param device
     */
    public void setDevice(Device device) {
        mDevice = device;
    }

    /**
     * 连接串口并获取设备信息
     *
     * @param initCallback 回调
     */
    public void connectSerialPortAndGetId(SerialInitCallback initCallback) {
        WriteLogUtil.write("=======连接串口并获取设备信息=======");
        this.mInitCallback = initCallback;
        this.mState = SerialState.INIT;
        mSerialPortManager.connectSerialPort(mDevice.getPort(), mDevice.getDaud(), mCommonParse, new RealSerialPort.ConnectCallback() {
            @Override
            public void onConnectSuccess() {
                WriteLogUtil.write("=======串口连接成功=======");
                isConnect = true;
                mSerialPortManager.checkConnect();
            }

            @Override
            public void onConnectError() {
                WriteLogUtil.write("=======串口连接失败=======");
                isConnect = false;
                mInitCallback.onConnectError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
                mState = SerialState.NONE;
            }
        });
    }

    //开始轮询
    private void startPoll(long milliseconds) {
        WriteLogUtil.write("=======准备轮询=====milliseconds:" + milliseconds);
        RxTimerUtil.timer(milliseconds, new RxTimerUtil.IRxNext() {

            @Override
            public void doNext(long number) {
                WriteLogUtil.write("=======开始轮询===========");
                mSerialPortManager.checkStatus();
            }
        });
    }

    //发送ack指令
    private void sendAck() {
        mSerialPortManager.sendAckCommand();
    }

    /**
     * 投币器开关
     */
    public void cashControl(final int type, CashControlCallBack callBack) {
        if (!isConnect) {
            cashControlCallBack.onError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
            mState = SerialState.NONE;
            return;
        }
        this.mState = SerialState.CASH_CONTROL;
        this.cashControlCallBack = callBack;
        mSerialPortManager.cashControl(type);
    }

    /**
     * 退币
     */
    public void refoundMoney(final int money, RefundControlCallBack callBack) {
        if (!isConnect) {
            refundControlCallBack.onError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
            mState = SerialState.NONE;
            return;
        }
        this.mState = SerialState.CASH_REFUND;
        this.refundControlCallBack = callBack;
        mSerialPortManager.cashRefund(money);
    }

    /**
     * 温湿度控制
     *
     * @param tempreture 温度 单位℃
     * @param humidity   湿度 0-99
     */
    public void tempControl(final int tempreture, final int humidity, TempControlCallBack callBack) {
        if (!isConnect) {
            mTempControlCallBack.onError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
            mState = SerialState.NONE;
            return;
        }
        this.mState = SerialState.TEMP;
        this.mTempControlCallBack = callBack;
        mSerialPortManager.tempControl(tempreture, humidity);
    }

    /**
     * 定时获取温湿度
     */
    public void timingGetTemp(long times, final TempGetCallBack mTempGetCallBack) {
        WriteLogUtil.write("=======定时获取温湿度=======");
        this.mTempGetCallBack = mTempGetCallBack;
        HomeRxTimerUtil.interval(times, new HomeRxTimerUtil.IRxNext() {

            @Override
            public void doNext(long number) {
                WriteLogUtil.write("======= RxTimerUtil.interval===doNext====isConnect:" + isConnect);
                if (!isConnect) {
                    mTempGetCallBack.onError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
                    mState = SerialState.NONE;
                    if (maxReconnectNum < 3) {
                        maxReconnectNum++;
                        WriteLogUtil.write("=====串口连接失败，尝试重连====重连次数：" + maxReconnectNum);
                        mSerialPortManager.connectSerialPort(mDevice.getPort(), mDevice.getDaud(), mCommonParse, new RealSerialPort.ConnectCallback() {
                            @Override
                            public void onConnectSuccess() {
                                isConnect = true;
                                maxReconnectNum = 0;
                                WriteLogUtil.write("====重连串口成功===定时获取温湿度=======");
                                mState = SerialState.GET_TEMP;
                                DeviceKey.setBoardAddress(DeviceKey.SEARCH_BOARD_ADDRESS);
                                startPoll(1000);
                            }

                            @Override
                            public void onConnectError() {
                                isConnect = false;
                                mInitCallback.onConnectError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
                                mState = SerialState.NONE;
                            }
                        });
                    }
                    return;
                }
                WriteLogUtil.write("=======mState=======:" + mState);
                if (mState == SerialState.NONE) {
                    WriteLogUtil.write("=======定时获取温湿度=======");
                    mState = SerialState.GET_TEMP;
                    DeviceKey.setBoardAddress(DeviceKey.SEARCH_BOARD_ADDRESS);
                    startPoll(1000);
                }
            }
        });
    }

    /**
     * 制冷控制
     *
     * @param type 1：制冷开  0：制冷关
     */
    public void refrigerationControl(final int type, RefrigerationControlCallback callBack) {
        if (!isConnect) {
            mRefrigerationControlCallback.onConnectError();
            mState = SerialState.NONE;
            return;
        }
        this.mState = SerialState.REFRIGERATION_CONTROL;
        this.mRefrigerationControlCallback = callBack;
        mSerialPortManager.refrigerationControl(type);
    }

    /**
     * 药柜内照明灯控制
     *
     * @param type     1：开  0：关
     * @param callBack 回调
     */
    public void machineLightControl(final int type, MachineLightCallback callBack) {
        if (!isConnect) {
            mMachineLightCallback.onError(ErrorCode.ERROR_SERIALPORT_OPEN.getErrCode(), ErrorCode.ERROR_SERIALPORT_OPEN.getMsg());
            mState = SerialState.NONE;
            return;
        }
        this.mState = SerialState.MACHINE_LIGHT;
        this.mMachineLightCallback = callBack;
        mSerialPortManager.machineLightControl(type);
    }

    public void setOnGlobalErrorListener(OnGlobalErrorListener onGlobalErrorListener) {
        mOnGlobalErrorListener = onGlobalErrorListener;
    }

    public void stopMotor(){
        mState = SerialState.NONE;
        mMotorRequestInfoList.clear();
    }

    /**
     * 出货
     * 出货正常流程--发送轮训指令-发送ack指令-启动电机-轮询-发送ack-全部掉货成功-轮询-货物取走
     *
     * @param info           出货列表
     * @param serialCallback 回调
     */
    public void startMotor(@NonNull List<MotorRequestInfo> info, VendingStoreSerialCallback serialCallback) {
        WriteLogUtil.write("-------------sdk调用出货方法---------------");
        if (!isConnect) {
            WriteLogUtil.write("--出货----串口连接失败----mState：" + mState);
            mSellCallback.onConnectError();
            mState = SerialState.NONE;
            return;
        }
        RxTimerUtil.cancel();
        this.mSellCallback = serialCallback;
        this.mState = SerialState.SHIPEMENT_INIT;
        mMotorRequestInfoList.clear();
        currentPosition = 0;
        mMotorRequestInfoList.addAll(info);
        WriteLogUtil.write("-------------出货正常流程-启动电机-轮询-发送ack-全部掉货成功-轮询-货物取走---------------");
        DeviceKey.setBoardAddress(info.get(0).getCargoBoard());
        startPoll(1000);
    }

    private class CommonParseImpl extends ICommandParse {
        @Override
        public void parseCommand(String hexStr) {
            WriteLogUtil.write("===CommonParseImpl==接收指令：" + hexStr);
            String type = hexStr.substring(2, 4);
            switch (type) {
                case Constant.SEARCH_STATE:
                    //设备详情返回
                    String hex = hexStr.substring(4, hexStr.length() - 4);
                    if (null != ByteUtil.hexStr2bytes(hex)) {
                        byte[] bytes = ByteUtil.hexStr2bytes(hex);
                        String id = new String(bytes);
                        mInitCallback.onConnectSuccess(id);
                        //获取设备详情后，需要调用一次轮询以获取温湿度
                        startPoll(1000);
                    } else {
                        WriteLogUtil.write("====null != ByteUtil.hexStr2bytes(hex)==");
                    }
                    break;
                case Constant.POLL_STSTUS:
                    //轮询返回
                    checkPollCommandResult(hexStr);
                    break;
                case Constant.START_MOTOR://单路电机
                case Constant.START_MULTIPLE_MOTOR://多路电机
                    WriteLogUtil.write("-----出货单路电机多路电机--------");
                    int state = Integer.parseInt(hexStr.substring(4, 6), 16);
                    WriteLogUtil.write("-----state--------:" + state);
                    switch (state) {
                        case 0:
                        case 2:
                        case 3:
                            startPoll(1000);
                            break;
                        case 1:
                            mSellCallback.onOtherError(ErrorCode.ERROR_INVALID_INDEX.getErrCode(), ErrorCode.ERROR_INVALID_INDEX.getMsg());
                            break;
                        default:
                    }
                    break;
                case Constant.ACK_CONFIRM://ack确认
                    WriteLogUtil.write("----ack确认----mState：" + mState);
                    if (mState == SerialState.SHIPEMENT_INIT) {
                        startPoll(1000);
                    }

                    if (mState == SerialState.SHIPEMENT_UNDER_WAY) {
                        currentPosition++;
                        if (currentPosition < mMotorRequestInfoList.size()) {
                            WriteLogUtil.write("继续出货，第" + currentPosition + "个货品，开始出货");
                            DeviceKey.setBoardAddress(mMotorRequestInfoList.get(currentPosition).getCargoBoard());
                            mSerialPortManager.startMotor(mMotorRequestInfoList.get(currentPosition));
                        } else {
                            //全部出货完毕
                            //0无电动门无传送带 1无传送带有电动门 2有电动门有传送带
                            WriteLogUtil.write("----全部出货完毕，退出整个流程----");
                            endProcess();
                        }
                    }
                    break;
                case SET_TEMPRETOR:
                    //温度湿度
                    if (mTempControlCallBack != null) {
                        mTempControlCallBack.onSuccess();
                        mTempControlCallBack = null;
                    }
                    mState = SerialState.NONE;
                    break;
                case REFRIGERATION_CONTROL:
                    //制冷
                    if (mRefrigerationControlCallback != null) {
                        mRefrigerationControlCallback.onRefrigerationControlSuccess();
                        mRefrigerationControlCallback = null;
                    }
                    mState = SerialState.NONE;
                    break;

                case CASH_CONTROL:
                    //投币器开关
                    if (cashControlCallBack != null) {
                        cashControlCallBack.onSuccess();
                        cashControlCallBack = null;
                    }
                    mState = SerialState.NONE;
                    break;

                case CASH_REFUND:
                    //退币开关
                    if (refundControlCallBack != null) {
                        refundControlCallBack.onSuccess();
                        refundControlCallBack = null;
                    }
                    mState = SerialState.NONE;
                    break;

                default:
            }
        }

        private void checkPollCommandResult(String hexStr) {
            WriteLogUtil.write("=====轮询返回指令：" + hexStr);
            CheckStatusInfo info = CheckStatusInfo.parseCheckStatusInfo(hexStr);
            WriteLogUtil.write("-----info.getOtherState():" + info.getOtherState());
            WriteLogUtil.write("-----mState:" + mState);
            switch (mState) {
                case SerialState.INIT:
                    WriteLogUtil.write("-----SerialState.INIT--------");
                    mInitCallback.onPollCommandResponse(info);
                    mState = SerialState.NONE;
                    break;
                case SerialState.SHIPEMENT_INIT:
                    WriteLogUtil.write("------SerialState.SHIPEMENT_INIT--");
                    WriteLogUtil.write("-----info.getState():" + info.getState());
                    switch (info.getState()) {
                        case 0:
                            WriteLogUtil.write("-----00--------");
                            mState = SerialState.SHIPEMENT_UNDER_WAY;
                            //当前空闲状态，出货
                            WriteLogUtil.write("当前空闲状态，出货");
                            if (currentPosition < mMotorRequestInfoList.size()) {
                                WriteLogUtil.write("第" + currentPosition + "个货品，开始出货");
                                mSerialPortManager.startMotor(mMotorRequestInfoList.get(currentPosition));
                            }
                            break;
                        case 1:
                            WriteLogUtil.write("-----11--------");
                            //当前状态出货中，500ms继续轮询查询
                            WriteLogUtil.write("出货前检测到轮询指令状态为出货中");
                            pollCommandExceptionTimes++;
                            if (pollCommandExceptionTimes > maxPollCommandExceptionTimes) {
                                WriteLogUtil.write("出货电机一直出货中，退出整个流程");
                                //TODO出货电机一直出货中，退出整个流程，上报异常
                                endProcess();
                            } else {
                                startPoll(1000);
                            }
                            break;
                        case 2:
                            WriteLogUtil.write("-----22--------");
                            //当前状态出货结束
                            WriteLogUtil.write("出货前检测到轮询指令状态为出货结束");
                            sendAck();
                            break;
                        default:
                    }
                    break;
                case SerialState.SHIPEMENT_UNDER_WAY:
                    WriteLogUtil.write("===2为出货结束====info.getState()：" + info.getState());
                    WriteLogUtil.write("=======info.getDropLightEyeState()：" + info.getDropLightEyeState());
                    if (info.getState() == 2) {
                        int dropLightEyeState = info.getDropLightEyeState();
                        String bytes1 = "";
                        String bytes2 = "";
                        if (dropLightEyeState < 10) {
                            bytes1 = "0000";
                            bytes2 = ByteUtil.decimalToBinary(dropLightEyeState, 4);
                        } else {
                            bytes1 = ByteUtil.decimalToBinary(dropLightEyeState / 10, 4);
                            bytes2 = ByteUtil.decimalToBinary(dropLightEyeState % 10, 4);
                        }

                        String dropState = bytes1 + bytes2;
                        WriteLogUtil.write("dropState:" + dropState);

                        int first = Integer.valueOf(dropState.substring(dropState.length() - 2));
                        int second = Integer.valueOf(dropState.substring(dropState.length() - 3, dropState.length() - 2));
                        WriteLogUtil.write("电机结果:" + first + "    光眼结果:" + second);
                        WriteLogUtil.write("电机与光眼其中一个为0即为成功");
                        if (first == 0 || second == 0) {
                            //检测到掉货，发送ack
                            WriteLogUtil.write("检测到掉货，发送ack");
                            sendAck();
                            mSellCallback.onGoodDropSuccess(mMotorRequestInfoList.get(currentPosition), currentPosition);
                        } else {
                            //虽然掉货结束，但是光眼未检测到货物，此时继续出货并上报
                            WriteLogUtil.write("虽然掉货结束，但是光眼未检测到货物，此时继续出货并上报");
                            int id = mMotorRequestInfoList.get(currentPosition).getId();
                            mSellCallback.onGoodDropError(mMotorRequestInfoList.get(currentPosition), currentPosition, ErrorCode.ERROR_DROP_LIGHT_NO_DETECT.getMsg() + id);
                            sendAck();
                        }
                    } else {
                        startPoll(1000);
                    }
                    break;
                case SerialState.GET_TEMP:
                    if (mTempGetCallBack != null) {
                        mState = SerialState.NONE;
                        mTempGetCallBack.onSuccess(info.getCurrentTemp(), info.getCurrentHumidity());
                    }
                    mState = SerialState.NONE;
                    break;
                default:
            }
        }

        @Override
        public boolean isFilterCommand(String hexStr) {
            return false;
        }

        @Override
        public void onError(int type, String errorMsg) {
            if (mOnGlobalErrorListener != null) {
                mOnGlobalErrorListener.onError(type, errorMsg);
            }
        }

        @Override
        public void onTimeOut(String hexString) {
            if (mOnGlobalErrorListener != null) {
                mOnGlobalErrorListener.onError(ERROR_READ_COMMAND_TIMEOUT.getErrCode(), ERROR_READ_COMMAND_TIMEOUT.getMsg() + hexString);
            }
        }

        @Override
        public void onConnectFail() {

        }
    }

    /**
     * 查询驱动板是否故障
     *
     * @param callBack
     */
    private DeviceStateCallBack mDeviceStateCallBack;
    private int mDeviceState;
    public void deviceState(DeviceStateCallBack callBack) {
        this.mState = SerialState.NONE;
        this.mDeviceStateCallBack = callBack;
        this.mDeviceState = 1;
        mSerialPortManager.TestDeviceState();
    }

    /**
     * 结束整个流程
     */
    private void endProcess() {
        currentPosition = 0;
        pollCommandExceptionTimes = 0;
        mState = SerialState.NONE;
    }

    /**
     * 关闭串口
     */
    public void closedSeriaPort() {
        mSerialPortManager.closeSerialPort();
    }
}
