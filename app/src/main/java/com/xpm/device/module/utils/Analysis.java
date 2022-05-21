package com.xpm.device.module.utils;

import android.text.TextUtils;
import android.util.Log;

import java.io.UnsupportedEncodingException;

/**
 * Created by Administrator on 2017/5/19.
 */

public class Analysis {
    //识别码
    public static String Distinguish(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        if(s.length()>=41){
            s=s.substring(9,41);
        }
        return s;
    }
    public static String Category(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";

        if(s.length()>=10) {
            String category=s.substring(9,10);
            if (category.equals("1")) {
                return "学龄前儿童卡";
            } else if (category.equals("2")) {
                return "学生卡";
            } else if (category.equals("3")) {
                return "成年人卡  ";
            } else if (category.equals("4")) {
                return "老年人卡";
            }
        }
        return "解析失败";
    }
    public static String InitialNumber(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        if(s.length()>=33){
            s=s.substring(9,33);
        }
        return s;
    }
    public static String Date(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        String year="",month="",day="";
        if(s.length()>=17) {
            year = s.substring(9, 13);
           month = s.substring(13, 15);
           day = s.substring(15, 17);
        }
        return year+"年"+month+"月"+day+"号";
    }
    public static String IdDate(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        String year="",month="",day="";
        if(s.length()>=8) {
            year = s.substring(0, 4);
            month = s.substring(4, 6);
            day = s.substring(6, 8);
        }
        return year+"年"+month+"月"+day+"号";
    }
    public static String CardNumber(String s, int b1, int b2){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        return AscllNumber(s,b1,b2);
    }
    public static String VersionNumber(String s, int b1, int b2){
        if(s.equals("FFFF|操作失败")) return "解析失败";
        return AscllNumber(s,b1,b2);
    }
    public static String IdNumber(String s, int b1, int b2){
        if(s.equals("FFFF|操作失败")) return "解析失败";
        return AscllNumber(s,b1,b2);
    }
    //十六进制字符串，传入的十六进制长度，需要返回的十进制的长度，
    private static String AscllNumber(String s, int b1, int b2){
        String str="";
        int k=7;
        int j=9;
        for (int i=0;i<=b2;i++){
            k=k+2;
            j=j+2;
            if(k<=b1&&j<=b1) {
                if(s.length()>=j) {
                    String a = s.substring(k, j);
                    char b = (char) Integer.parseInt(a, 16);
                    Log.i("打印", "" + b);
                    str += String.valueOf(b);
                }else{
                    str="解析失败";
                }
            }
        }
        return str;
    }
    public static String Sex(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        if(s.length()>=11){
        String sex=s.substring(10,11);
        if(sex.equals("1")){
            return "男";
        }else if(sex.equals("2")){
            return "女";
        }}
        return "解析失败";
    }
    public static String Nation(String s){
        Log.i("呵呵呵",""+s);
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "数据为空";
            String sex="";
        if(s.length()>=11) {
            sex=s.substring(9, 11);
            Log.i("呵呵呵",""+sex);
            if(sex!=null&&!sex.equals("")&&!sex.equals("FF")) {
                sex = NationDeal.decodeNation(Integer.parseInt(sex)) + "族";
            }else{
                sex="解析失败";
            }
        }
        return sex;
    }
    //gb2312编码转中文
    public static String decodeString(String s, String encoding) {
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        String str="";
        if(s.length()>=21){
            str=s.substring(9,21);
            try {
                byte[] data = string2Bytes(str);
                return new String(data, encoding);
            } catch (UnsupportedEncodingException ex) {
                ex.printStackTrace();
                return null;
            }
        }
        return null;
    }
    private static byte[] string2Bytes(String string) {
        int blen = string.length() / 2;
        byte[] data = new byte[blen];
        for (int i = 0; i < blen; i++) {
            String bStr = string.substring(2 * i, 2 * (i + 1));
            data[i] = (byte) Integer.parseInt(bStr, 16);
        }
        return data;
    }
    /**
     * 16进制字符串转换成byte数组
     * 16进制字符串
     * 转换后的byte数组
     */
    public static byte[] hex2Byte(String hex) {
        String digital = "0123456789ABCDEF";
        char[] hex2char = hex.toCharArray();
        byte[] bytes = new byte[hex.length() / 2];
        int temp;
        for (int i = 0; i < bytes.length; i++) {
            // 其实和上面的函数是一样的 multiple 16 就是右移4位 这样就成了高4位了
            // 然后和低四位相加， 相当于 位操作"|"
            //相加后的数字 进行 位 "&" 操作 防止负数的自动扩展. {0xff byte最大表示数}
            temp = digital.indexOf(hex2char[2 * i]) * 16;
            temp += digital.indexOf(hex2char[2 * i + 1]);
            bytes[i] = (byte) (temp & 0xff);
        }
        return bytes;
    }
    public static String returnResult(String s) {
        if (!TextUtils.isEmpty(s)) {
            String[] codes = s.split("\\|");
            if ("0000".equals(codes[0])) {
                return codes[1];
            }
        }
        return s;
    }
    public static String BankNumber(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        if(s.length()>=32){
            s=s.substring(13,32);
            if(s.contains("D")) {
                String a[] = s.split("D");
                return a[0];
            }else{
                return "null";
            }
        }
        return "";
    }
    public static String BankCard(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        if(s.length()>=19){
            s=BankNumber(s);
            if(s.equals("null")==false) {
                s=s.substring(0,6);
                s = BankDeal.decodeBank(Integer.parseInt(s));
            }else{
                return "null";
            }
        }
        return s;
    }

    public static String BankName(String s){
        if(s==null||s.equals("")||s.equals("FFFF|操作失败")) return "解析失败";
        if(s.length()>=19){
            s=BankNumber(s).substring(0,6);
            s = BankDeal.decodeBank(Integer.parseInt(s)) ;
        }
        return s;
    }
}
