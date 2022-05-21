package com.xpm.serialport;

/**
 * @author Liu Liangze
 * @date :2019/11/8 9:29
 * description:
 */
public class Constant {

    //查询身份信息
    public static final String SEARCH_STATE = "01";

    //查询状态 POLL 轮询指令
    public static final String POLL_STSTUS = "03";

    //设置温度
    public static final String SET_TEMPRETOR = "04";

    //主板状态 结果确认
    public static final String TEST_ACK_DEVICE_CONFIRM = "3A";

    //启动电机
    public static final String START_MOTOR = "05";

    //ACK 结果确认
    public static final String ACK_CONFIRM = "06";

    //RUN2 启动 多路电机
    public static final String START_MULTIPLE_MOTOR = "15";

    //制冷
    public static final String REFRIGERATION_CONTROL = "09";

    //药柜内照明灯
    public static final String MACHINE_LIGHT = "07";

    //灯箱控制
    public static final String LIGHT_BOX_CONTROL = "13";

    //投币器
    public static final String CASH_CONTROL = "0C";

    //退币器
    public static final String CASH_REFUND = "0D";

//    public static final String FULL_POLL_STSTUS = getCommand(POLL_STSTUS);
//
//    public static final String FULL_ACK_CONFIRM = getCommand(ACK_CONFIRM);
//
//
//    public static String getCommand(String command) {
//        WriteLogUtil.write("command:" + command + "     DeviceKey.getBoardAddress():" + DeviceKey.getBoardAddress());
//        return DeviceKey.getBoardAddress() + command + CRCUtils.getCRC(DeviceKey.getBoardAddress() + command);
//    }
}
