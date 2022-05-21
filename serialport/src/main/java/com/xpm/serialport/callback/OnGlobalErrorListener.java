package com.xpm.serialport.callback;

/**
 * @author Liu Liangze
 * @date :2020/3/23 14:47
 * description:
 */
public interface OnGlobalErrorListener {
    void onError(int type, String errorMsg);
}
