package com.xpm.serialport;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * Created by Simon on 2019/6/9
 * 日期工具类
 */

public class DateUtil {

    public static String getDate() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return format.format(new Date());
    }

    public static long dateToStamp(String str) {
        //2017-05-17 19:05:52.29132
        long ts = System.currentTimeMillis() / 1000;
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        try {
            String ss = str.substring(0, 19);
            Date date = simpleDateFormat.parse(ss);
            ts = date.getTime() / 1000;
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return ts;
    }

    public static String getChatDate(long time) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        try {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(time * 1000);
            Date date = c.getTime();
            return format.format(date);
        } catch (Exception e) {
            e.printStackTrace();
            return format.format("");
        }
    }

    public static String getDate(long time) {
        SimpleDateFormat format = new SimpleDateFormat("HH:mm:ss");
        try {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(time * 1000);
            Date date = c.getTime();
            return format.format(date);
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public static String getStandardDate(long t) {

        StringBuffer sb = new StringBuffer();
        long time = System.currentTimeMillis() - (t * 1000);
        // 秒前
        long mill = (long) Math.ceil(time / 1000);
        // 分钟前
        long minute = (long) Math.ceil(time / 60 / 1000.0f);
        // 小时
        long hour = (long) Math.ceil(time / 60 / 60 / 1000.0f);
        // 天前
        long day = (long) Math.ceil(time / 24 / 60 / 60 / 1000.0f);

        if (day - 1 > 0) {
            sb.append(day + "天");
        } else if (hour - 1 > 0) {
            if (hour >= 24) {
                sb.append("1天");
            } else {
                sb.append(hour + "小时");
            }
        } else if (minute - 1 > 0) {
            if (minute == 60) {
                sb.append("1小时");
            } else {
                sb.append(minute + "分钟");
            }
        } else if (mill - 1 > 0) {
            if (mill == 60) {
                sb.append("1分钟");
            } else {
                sb.append(mill + "秒");
            }
        } else {
            sb.append("刚刚");
        }
        if (!sb.toString().equals("刚刚")) {
            sb.append("前");
        }
        return sb.toString();
    }


    public static String getXinMinDate(){
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyyMMddhhss");
        return simpleDateFormat.format(new Date());
    }

    /**
     * 按照指定的格式，将日期类型对象转换成字符串，例如：yyyy-MM-dd,yyyy/MM/dd,yyyy/MM/dd hh:mm:ss 如果传入的日期为null,则返回空值
     *
     * @param date   日期类型对象
     * @param format 需转换的格式
     * @return 日期格式字符串
     */
    public static String formatDate(Date date, String format) {
        if (date == null) {
            return "";
        }
        SimpleDateFormat formater = new SimpleDateFormat(format);
        return formater.format(date);
    }

    public class DateFormat {

        public static final String TIME_STAMP = "yyyyMMddHHmmss";

        /**
         * 数据库日期格式
         */
        public static final String DB_DATE = "yyyy-MM-dd HH:mm:ss";
        public static final String DB_DATE_WEE_HOURS = "yyyy-MM-dd 00:00:00";
        public static final String YEAR_MONTH_DAY_HOUR_MINUTE = "yyyy-MM-dd HH:mm";
        public static final String YEAR_MONTH_DAY = "yyyy-MM-dd";

        /**
         * 时分
         */
        public static final String TIME = "HHmm";

        /**
         * 月日
         */
        public static final String MONTH_DAY = "MM.dd";
        public static final String INCLUDE_MILLIS = "yyMMddHHmmssSSS";

        /**
         * 日期格式
         */
        public static final String HALF_YEAR = "yyMMddHHmmss";

        /**
         * 日期格式
         */
        public static final String BIRTHDAY = "MMdd";
        public static final String MONTH = "MM";
    }

}
