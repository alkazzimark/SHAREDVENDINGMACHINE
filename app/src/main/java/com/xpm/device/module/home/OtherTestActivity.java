package com.xpm.device.module.home;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.decard.NDKMethod.BasicOper;
import com.decard.entitys.IDCard;
import com.dp.dp_serialportlist.Serialport_Factory;
import com.xpm.device.R;
import com.xpm.device.common.app.MyApplication;
import com.xpm.device.common.utils.PrintKey;
import com.xpm.device.common.utils.ScanGun;
import com.xpm.device.common.utils.ToastUtils;
import com.xpm.device.module.utils.Analysis;
import com.xpm.serialport.WriteLogUtil;

import androidx.appcompat.app.AppCompatActivity;

public class OtherTestActivity extends AppCompatActivity {
    private TextView tv_scan;
    private Boolean needScan = true;
    private ScanGun mScanGun = null;

    private TextView tv_card;
    private TextView tv_card_del;
    private TextView tv_scan_del;

    private TextView tv_print;
    private TextView tv_sb;
    private TextView tv_sb_del;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_other);

        initView();
        initData();
        initUsb();
        initStartIdCard();
    }

    private void initView() {
        tv_card = findViewById(R.id.tv_card);
        tv_sb = findViewById(R.id.tv_sb);
        tv_sb_del = findViewById(R.id.tv_sb_del);
        tv_scan = findViewById(R.id.tv_scan);
        tv_card_del = findViewById(R.id.tv_card_del);
        tv_sb_del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tv_sb.setText("");
            }
        });
        tv_card_del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                tv_card.setText("");
            }
        });
        tv_scan_del = findViewById(R.id.tv_scan_del);
        tv_scan_del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                tv_scan.setText("");
            }
        });

        tv_print = findViewById(R.id.tv_print);
        tv_print.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                print();
            }
        });
    }

    private void initData() {
        // 设置key事件最大间隔
        ScanGun.setMaxKeysInterval(100);
        mScanGun = new ScanGun(new ScanGun.ScanGunCallBack() {
            @Override
            public void onScanFinish(String data) {
                WriteLogUtil.write("======扫描结果===：" + data);
                tv_scan.setText(data);
            }
        });
    }

    public Serialport_Factory serialport_factory;
    private MHandler mhandler;
    private boolean isopen;

    private void initUsb() {
        WriteLogUtil.write("======initUsb=======");
        mhandler = new MHandler();
        serialport_factory = Serialport_Factory.getSerialport_Factory(this, mhandler);
        isopen = serialport_factory.OpenPort(PrintKey.SEARCH_INFO_PORD, PrintKey.SEARCH_INFO_DAUD);
        WriteLogUtil.write("====isopen:" + isopen);
        if (isopen) {
            WriteLogUtil.write("====打印机已连接======");
            ToastUtils.show("打印机已连接");
        } else {
            WriteLogUtil.write("打印机连接失败，串口号：" + PrintKey.SEARCH_INFO_PORD + " 波特率：" + PrintKey.SEARCH_INFO_DAUD);
            ToastUtils.show("打印机连接失败，串口号：" + PrintKey.SEARCH_INFO_PORD + " 波特率：" + PrintKey.SEARCH_INFO_DAUD);
        }
    }

    private BasicOper oper;
    private IDCard idCard;
    private String uid;
    private boolean isRead = true;

    private void initStartIdCard() {
        WriteLogUtil.write("--------开启身份证识别-----连接串口---");
        boolean isConnect = Connect(0, "/dev/ttyS4");
        WriteLogUtil.write("-----连接串口成功---");
        if (isConnect) {
            oper = MyApplication.getInstance().getOper();
            isRead = true;
            new Thread() {
                @Override
                public void run() {
                    while (isRead) {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }

                        idCard = oper.dc_get_i_d_raw_info();
                        uid = oper.dc_getuid_i_d().substring(5);
                        if (idCard != null && uid != null) {
                            mHandler.sendEmptyMessage(0);
                        } else {
                            mHandler.sendEmptyMessage(-1);
                        }
                        ReadCpu();
                    }
                }
            }.start();
        } else {
            ToastUtils.show("身份证扫描仪连接失败");
        }
    }

    private String m1 = "", m2 = "";
    private String distinguish, category, canonical, initialNumber, calidDate, expirationDate, cardNumber;
    private String idNumber, name, sex, nation, address, birthday, registeredResidence, residenceAddress,
            accountAddressCode, permanentAddress, residentAddressCode, postalAddress,
            postcode, telephone, bankCard, bankNumber;

    private void ReadCpu() {
        m1 = oper.dc_cpureset_hex();//复位
        m1 = oper.dc_cpuapdu_hex("00A40000023F00");//选社保应用文件
        if (m1.equals("0000|6700") == false && m1.equals("FFFF|操作失败") == false) {
            m1 = oper.dc_cpuapdu_hex("00A404000F7378312E73682EC9E7BBE1B1A3D5CF");
            m1 = oper.dc_cpuapdu_hex("00A4020002EF05");//选EF05文件

            distinguish = oper.dc_cpuapdu_hex("00B2010012");//卡片识别码
            category = oper.dc_cpuapdu_hex("00B2020003");//类别
            canonical = oper.dc_cpuapdu_hex("00B2030006");//规范版本
            initialNumber = oper.dc_cpuapdu_hex("00B204000E");//初始化机构编号
            calidDate = oper.dc_cpuapdu_hex("00B2050006");//发卡日期
            expirationDate = oper.dc_cpuapdu_hex("00B2060006");//失效期
            cardNumber = oper.dc_cpuapdu_hex("00B207000B");//卡号

            m1 = oper.dc_cpuapdu_hex("00A4020002EF06");//选取EF06文件
            idNumber = oper.dc_cpuapdu_hex("00B2080014");//读社会保障号码
            name = oper.dc_cpuapdu_hex("00B2090020");//姓名
            //Log.i("打印", "ReadCpu姓名: "+name);
            sex = oper.dc_cpuapdu_hex("00B20A0003");//性别
            nation = oper.dc_cpuapdu_hex("00B20B0003");//民族
            address = oper.dc_cpuapdu_hex("00B20C0005");//出生地
            birthday = oper.dc_cpuapdu_hex("00B20D0006");//出生日期

            m1 = oper.dc_cpureset_hex();
            m1 = oper.dc_cpuapdu_hex("00A404000E315041592E5359532E4444463031");
            m1 = oper.dc_cpuapdu_hex("00B2010c00");
            m1 = oper.dc_cpuapdu_hex("00A4040008A000000333010101");
            m1 = oper.dc_cpuapdu_hex("80A800000b8309010000000004000156");
            bankNumber = oper.dc_cpuapdu_hex("00B2010C00");
            mHandler.sendEmptyMessage(0);
        } else {
            mHandler.sendEmptyMessage(-1);
        }
    }

    public boolean Connect(int arg, String port) {
        int i = MyApplication.getInstance().Open(arg, port);
        if (i == 1) {
            Toast.makeText(OtherTestActivity.this, "连接设备成功", Toast.LENGTH_LONG).show();
            return true;
        } else {
            Toast.makeText(OtherTestActivity.this, "连接设备失败", Toast.LENGTH_LONG).show();
            return false;
        }
    }

    @SuppressLint("HandlerLeak")
    private Handler mHandler = new Handler() {
        @SuppressLint("SetTextI18n")
        @Override
        public void handleMessage(Message msg) {
            // TODO Auto-generated method stub
            super.handleMessage(msg);
            if (msg.what == 0) {
                isRead = false;
                if (idCard != null) {
                    String cardNum = idCard.getId();
                    WriteLogUtil.write("身份证号码:" + cardNum);
                    tv_card.setText(cardNum);
//                    tv_card.setText("【身份证信息】" + "\n" + "姓名：" + idCard.getName() +
//                            "\n" + "性别：" + idCard.getSex() +
//                            "\n" + "出生日期：" + Analysis.IdDate(idCard.getBirthday()) +
//                            "\n" + "名族：" + idCard.getNation() +
//                            "\n" + "身份证号：" + idCard.getId() +
//                            "\n" + "签发机关：" + idCard.getOffice() +
//                            "\n" + "有效期限：" + Analysis.IdDate(idCard.getStartTime()) +
//                            " — " + Analysis.IdDate(idCard.getEndTime()) +
//                            "\n" + "身份证UID：" + uid
//                    );
                }

                if (Analysis.decodeString(name, "gb2312") != null) {
                    String card = Analysis.CardNumber(cardNumber, 27, 9);
                    WriteLogUtil.write("社保卡号:" + card);
                    tv_sb.setText(card);
//                    m1 = "【社保卡】" + "\n" +
//                            "卡片识别码：" + Analysis.Distinguish(distinguish) + "\n" +
//                            "类别：" + Analysis.Category(category) + "\n" +
//                            "规范版本：" + Analysis.VersionNumber(canonical, 17, 9) + "\n" +
//                            "初始化机构编号：" + Analysis.InitialNumber(initialNumber) + "\n" +
//                            "发卡日期：" + Analysis.Date(calidDate) + "\n" +
//                            "有效期：" + Analysis.Date(expirationDate);
//
//                    m2 = "卡号：" + Analysis.CardNumber(cardNumber, 27, 9) + "\n" +
//                            "社会保障号码/身份证号：" + Analysis.IdNumber(idNumber, 54, 17) + "\n" +
//                            "姓名：" + Analysis.decodeString(name, "gb2312") + "\n" +
//                            "性别：" + Analysis.Sex(sex) + "\n" +
//                            "民族：" + Analysis.Nation(nation) + "\n" +
//                            "出生日期：" + Analysis.Date(birthday) + "\n" +
//                            "银行卡号：" + Analysis.BankNumber(bankNumber);
//                        "户口类别："+registeredResidence+"\n"+
//                        "户口所在地地址："+residenceAddress+"\n"+
//                        "户口所在地行政区划代码："+accountAddressCode+"\n"+
//                        "常住所在地地址："+permanentAddress+"\n"+
//                        "常住所在地行政区划代码："+residentAddressCode+"\n"+
//                        "通讯地址："+postalAddress+"\n"+
//                        "通讯地址邮政编码："+postcode+"\n"+
//                        "读联系电话："+telephone+"\n"+
//
//                        "单位名称："+unitName+"\n"+
//                        "单位组织机构："+unitMechanism;

                }
            } else if (msg.what == -1) {
//                image.setImageBitmap(BitmapFactory.decodeResource(
//                        getResources(), R.drawable.face));
                //ToastUtil.showToast(VendingStoreApplication.getInstance(), "请放置身份证...");
                //text.setText("请放置身份证...");
            }
        }
    };


//    public void Connect(int arg, String port) {
//        int i = MyApplication.getInstance().Open(arg, port);
//        if (i == 1) {
//            Log.e("##", "----连接设备成功-------");
//            Toast.makeText(MyApplication.getInstance(), "连接设备成功", Toast.LENGTH_LONG).show();
//        } else {
//            Log.e("##", "----连接设备失败-------");
//            Toast.makeText(MyApplication.getInstance(), "连接设备失败", Toast.LENGTH_LONG).show();
//        }
//    }
//
//    private void ReadCard() {
//        idCard = oper.dc_get_i_d_raw_info();
//        uid = oper.dc_getuid_i_d().substring(5);
//        if (idCard != null && uid != null) {
//            handler.sendEmptyMessage(0);
//        } else {
//            handler.sendEmptyMessage(-1);
//        }
//    }
//
//    @SuppressLint("HandlerLeak")
//    private Handler handler = new Handler() {
//        @SuppressLint("SetTextI18n")
//        @Override
//        public void handleMessage(Message msg) {
//            // TODO Auto-generated method stub
//            super.handleMessage(msg);
//            if (msg.what == 0) {
//                cardNum = idCard.getId();
////                String passCardNum = CardNumberUtils.get(cardNum);
////                Log.e("##", "----加密后-----：" + passCardNum);
//                tv_card.setText(cardNum);
//                isRun = false;
////                String s = idCard.getPhotoDataHexStr();
////                byte[] b = Analysis.hex2Byte(s);
////                Bitmap bitmap = Bytes2Bimap(b);
////                if (bitmap != null) {
////                    image.setImageBitmap(bitmap);
////                }
////                text.setText("【身份证信息】" + "\n" + "姓名：" + idCard.getName() +
////                        "\n" + "性别：" + idCard.getSex() +
////                        "\n" + "出生日期：" + Analysis.IdDate(idCard.getBirthday()) +
////                        "\n" + "名族：" + idCard.getNation() +
////                        "\n" + "身份证号：" + idCard.getId() +
////                        "\n" + "签发机关：" + idCard.getOffice() +
////                        "\n" + "有效期限：" + Analysis.IdDate(idCard.getStartTime()) +
////                        " — " + Analysis.IdDate(idCard.getEndTime()) +
////                        "\n" + "身份证UID：" + uid
////                );
//            } else if (msg.what == -1) {
////                image.setImageBitmap(BitmapFactory.decodeResource(
////                        getResources(), R.drawable.face));
//                //ToastUtil.showToast(VendingStoreApplication.getInstance(), "请放置身份证...");
//                //text.setText("请放置身份证...");
//            }
//        }
//    };

    @SuppressLint("HandlerLeak")
    class MHandler extends Handler {
        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case Serialport_Factory.PAPER_STATE: {//检查缺纸状态
                    boolean p = msg.getData().getBoolean("PAPER_STATE");
                    if (p) {
                        WriteLogUtil.write("=====打印机有纸=====");
                        ToastUtils.show("打印机有纸");
                        print();
                    } else {
                        WriteLogUtil.write("=====打印机缺纸=====");
                        ToastUtils.show("打印机缺纸");
                    }
                    break;
                }
            }
        }
    }

    private void print() {
        //print
        if (serialport_factory != null) {
            WriteLogUtil.write("=====开始打印！=====");
            ToastUtils.show("开始打印！");

            //第一个参数   打印文本内容
            //第二个参数   字体对齐方式 默认1左对齐   2居中对齐  3靠右对齐
            //第三个参数   字体大小1默认正常字体   2字体放大一倍    3字体倍宽   4 字体倍高
            //第四个参数   行距 有效值 10 20 30 40 50 60
            serialport_factory.PrintText("默认文字居左", 1, 1, 20);
            serialport_factory.PrintText("文字居中", 2, 1, 10);
            serialport_factory.PrintText("文字居右", 3, 1, 20);
            serialport_factory.PrintText("正常字体大小", 1, 1, 30);
            serialport_factory.PrintText("字体放大一倍", 1, 2, 40);
            serialport_factory.PrintText("倍宽字体", 1, 3, 30);
            serialport_factory.PrintText("倍高字体", 1, 4, 30);
            serialport_factory.PrintText("_______________________", 1, 1, 10);
            serialport_factory.PrintText("=======================", 1, 1, 10);
            serialport_factory.PrintText("***********************", 1, 1, 10);
            serialport_factory.PrintText("-----------------------", 1, 1, 10);
            serialport_factory.PrintText(" ", 1, 1, 10);
            serialport_factory.PrintText("", 1, 1, 50);
            serialport_factory.PrintText("", 1, 1, 10);
            serialport_factory.PaperCut();
            WriteLogUtil.write("=====打印结束！=====");
        } else {
            ToastUtils.show("serialport_factory为空！");
        }
    }

    private void inputNum(int code) {
        if (code == 10) {
            tv_card.setText("");
        } else if (code == 11) {
            String str = tv_card.getText().toString().trim();
            if (!TextUtils.isEmpty(str)) {
                tv_card.setText(str.substring(0, str.length() - 1));
            }
        } else {
            String str = tv_card.getText().toString().trim();
            tv_card.setText(str + code);
        }
    }


    /**
     * 监听Back键按下事件
     */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (needScan == false)
            return super.onKeyDown(keyCode, event);
        if (mScanGun != null)
            mScanGun.isScanning(keyCode, event);
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // 拦截物理键盘事件
        //  Log.d("jason","dispatchKeyEvent KeyCode :  " + event.getKeyCode() );

        if (needScan == false)
            return super.dispatchKeyEvent(event);

        if (event.getKeyCode() > 6) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_DEL) {//将键盘的删除键传递下去
                    return super.dispatchKeyEvent(event);
                }
                this.onKeyDown(event.getKeyCode(), event);
            }
        } else {
            if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {//将键盘的返回事件传递下去
                return super.dispatchKeyEvent(event);
            }
        }
        return true;
    }

    @Override
    protected void onDestroy() {
        isRead = false;
        if (serialport_factory != null && isopen) {
            serialport_factory.ClosePort();
        }
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        if (null != mScanGun) {
            mScanGun = null;
        }
        super.onDestroy();
    }
}
