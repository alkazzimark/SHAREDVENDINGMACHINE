package com.xpm.serialport.data;

/**
 * @author Liu Liangeze
 * @date :2019/11/9 9:23
 * description:电机info
 */
public class MotorRequestInfo {

    //电机类型   0：单路电机   1：多路电机
    private int type;

    //电机ID
    private int id;

    //多路电机数
    private int count;


    private int cargoBoard;//1 表示主柜 2表示副柜

    public String getCargoBoard() {
        if (cargoBoard == 0) {
            return "01";
        }
        return "0" + cargoBoard;
    }

    public void setCargoBoard(int cargoBoard) {
        this.cargoBoard = cargoBoard;
    }

    public MotorRequestInfo() {
    }

    public MotorRequestInfo(int type,int cargoBoard, int id, int count) {
        this.type = type;
        this.cargoBoard = cargoBoard;
        this.id = id;
        this.count = count;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public int getId() {
        return (100 - id);
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

}
