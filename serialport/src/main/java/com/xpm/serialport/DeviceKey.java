package com.xpm.serialport;

/**
 * @author Liu Liangze
 * @date :2019/11/8 11:51
 * description:
 */
public class DeviceKey {
    //查询板卡是否在线
    public static final String SEARCH_INFO_PORD = "/dev/ttyS1";
    public static final String SEARCH_INFO_DAUD = "38400";

    //拓展板地址
    public static final String SEARCH_BOARD_ADDRESS = "01";

    //出货拓展板地址
    public static String BOARD_ADDRESS = "01";

    public static String getBoardAddress() {
        return BOARD_ADDRESS;
    }

    public static void setBoardAddress(String boardAddress) {
        BOARD_ADDRESS = boardAddress;
    }
}
