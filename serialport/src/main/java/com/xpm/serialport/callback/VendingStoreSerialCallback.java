package com.xpm.serialport.callback;

import com.xpm.serialport.data.MotorRequestInfo;

/**
 * @author Liu Liangze
 * @date :2020/3/12 11:01
 * description:
 */
public interface VendingStoreSerialCallback {

    /**
     * 货物掉货成功
     * @param info 商品货道信息
     * @param index 在出货列中的位置
     */
    void onGoodDropSuccess(MotorRequestInfo info, int index);

    /**
     * 货物掉货失败
     * @param info 商品货道信息
     * @param index 在出货列中的位置
     */
    void onGoodDropError(MotorRequestInfo info, int index, String errMsg);

    /**
     * 门开
     */
    void onDoorOpen();

    /**
     * 门开
     */
    void onDoorError();

    /**
     * 门关
     */
    void onDoorClose();

    /**
     * 货物被取走
     */
    void onGoodTakeOver();


    /**
     * 其他错误回调
     * @param errCode 错误码
     * @param errMsg    错误详情
     */
    void onOtherError(int errCode, String errMsg);

    /**
     * 串口连接失败回调
     */
    void onConnectError();

}
