package com.xpm.serialport.callback;

/**
 * @author Liu Liangze
 * @date :2020/3/16 11:36
 * description:
 */
public interface CashControlCallBack {
    void onSuccess();
    void onError(int errCode, String errMsg);
}
