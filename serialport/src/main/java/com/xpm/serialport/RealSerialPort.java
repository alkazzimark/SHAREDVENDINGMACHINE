package com.xpm.serialport;

import android.annotation.SuppressLint;
import android.os.SystemClock;
import android.serialport.SerialPort;
import android.text.TextUtils;

import com.xpm.serialport.data.ICommandParse;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import io.reactivex.Observable;
import io.reactivex.ObservableEmitter;
import io.reactivex.ObservableOnSubscribe;
import io.reactivex.ObservableSource;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.functions.Consumer;
import io.reactivex.functions.Function;
import io.reactivex.schedulers.Schedulers;

public class RealSerialPort {
    private static final String TAG = "RealSerialPort";

    public boolean isConnect = false;
    private String devicePath;
    private String baudrateString;
    //串口设备
    private static SerialPort mSerialPort;
    private static BufferedInputStream inputStream;
    private static BufferedOutputStream outputStream;
    private byte[] received = new byte[1024];
    private Disposable disposable;
    private ICommandParse mICommandParse;

    private static ThreadPoolExecutor mSendCommandExecutor;

    private long timeoutMillis = 3000L;
    private long timeMillis;
    //当前执行指令
    private String mCurrentCommand;
    private ConnectCallback mConnectCallback;
    private int sendNum = 0;

    public RealSerialPort(String devicePath, String baudrateString, ICommandParse iCommandParse, ConnectCallback connectCallback) {
        this.devicePath = devicePath;
        this.baudrateString = baudrateString;
        this.mICommandParse = iCommandParse;
        this.mICommandParse.setRealSerialPort(this);
        this.mConnectCallback = connectCallback;
        open();
    }

    /**
     * 开启串口
     */
    @SuppressLint("CheckResult")
    public void open() {
        if (mSerialPort == null) {
            Observable.create(new ObservableOnSubscribe<Boolean>() {
                @Override
                public void subscribe(ObservableEmitter<Boolean> emitter) throws Exception {
                    File device = new File(devicePath);
                    int baurate = Integer.parseInt(baudrateString);
                    mSerialPort = new SerialPort(device, baurate, 0);
                    inputStream = new BufferedInputStream(mSerialPort.getInputStream());
                    outputStream = new BufferedOutputStream(mSerialPort.getOutputStream());
                    mSendCommandExecutor = new ThreadPoolExecutor(1, 1,
                            0L, TimeUnit.MILLISECONDS,
                            new LinkedBlockingQueue<Runnable>(100), new ThreadFactory() {
                        @Override
                        public Thread newThread(Runnable r) {
                            return new Thread(r, "send command thread");
                        }
                    });
                    // 设置拒绝策略
                    mSendCommandExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardOldestPolicy());

                    startReceiveCommand();
                    isConnect = true;
                    emitter.onNext(true);
                    emitter.onComplete();
                }
            }).retryWhen(new Function<Observable<Throwable>, ObservableSource<?>>() {
                //连接失败，尝试重连3次
                private int maxRetries = 3;
                private long retryDelayMillis = 1000L;
                private int retryCount = 0;

                @Override
                public ObservableSource<?> apply(Observable<Throwable> throwableObservable) throws Exception {
                    return throwableObservable.flatMap(new Function<Throwable, ObservableSource<?>>() {
                        @Override
                        public ObservableSource<?> apply(Throwable throwable) throws Exception {
                            if (++retryCount <= maxRetries) {
                                return Observable.timer(retryDelayMillis,
                                        TimeUnit.MILLISECONDS);
                            }
                            // Max retries hit. Just pass the error along.
                            return Observable.error(throwable);
                        }
                    });
                }
            })
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread()).subscribe(new Consumer<Boolean>() {
                @Override
                public void accept(Boolean aBoolean) throws Exception {
                    isConnect = true;
                    if (mConnectCallback != null) {
                        mConnectCallback.onConnectSuccess();
                    }
                }
            }, new Consumer<Throwable>() {
                @Override
                public void accept(Throwable throwable) throws Exception {
                    isConnect = false;
                    if (mConnectCallback != null) {
                        mConnectCallback.onConnectError();
                    }
                }
            });
        }
    }

    /**
     * 发送指令
     *
     * @param mHexStr 指令
     */
    @SuppressLint("CheckResult")
    public void sendCommand(final String mHexStr) {
        WriteLogUtil.write("=======发送指令--》" + mHexStr);
        if (!isConnect) {
            if (mConnectCallback != null) {
                mConnectCallback.onConnectError();
            }
            return;
        }
        if (!mSendCommandExecutor.isShutdown()) {
            WriteLogUtil.write("线程池正常");
            mSendCommandExecutor.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        mCurrentCommand = mHexStr;
                        WriteLogUtil.write("开始发送指令:" + mHexStr);
                        if (null != ByteUtil.hexStr2bytes(mHexStr)) {
                            byte[] bytes = ByteUtil.hexStr2bytes(mHexStr);
                            WriteLogUtil.write("====bytes：" + Arrays.toString(bytes));
                            if (null != outputStream) {
                                WriteLogUtil.write("outputStream正常");
                                outputStream.write(bytes);
                                outputStream.flush();
                                timeMillis = SystemClock.uptimeMillis();
                            } else {
                                WriteLogUtil.write("outputStream空了!!!!!!!!!!");
                                outputStream = new BufferedOutputStream(mSerialPort.getOutputStream());
                                sendCommand(mHexStr);
                            }
                        } else {
                            WriteLogUtil.write("======null == ByteUtil.hexStr2bytes(hexStr)=========");
                        }
                    } catch (IOException e) {
                        SerialPortManager.getInstance().getLoggerProvider().e(TAG, devicePath + "   发送指令：" + mHexStr + "失败");
                        e.printStackTrace();
                    }
                }
            });
        } else {
            WriteLogUtil.write("======线程池 isShutdown=========");
            mSendCommandExecutor = new ThreadPoolExecutor(1, 1,
                    0L, TimeUnit.MILLISECONDS,
                    new LinkedBlockingQueue<Runnable>(100), new ThreadFactory() {
                @Override
                public Thread newThread(Runnable r) {
                    return new Thread(r, "send command thread");
                }
            });
            // 设置拒绝策略
            mSendCommandExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardOldestPolicy());

            sendCommand(mHexStr);
        }
    }

    /**
     * 开启定时器定时读取返回数据
     */
    private void startReceiveCommand() {
        disposable = Observable.interval(30, TimeUnit.MILLISECONDS)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Consumer<Long>() {
                    @Override
                    public void accept(Long aLong) throws Exception {
                        long t = SystemClock.uptimeMillis();
                        if (timeMillis != 0 && (t - timeMillis) > timeoutMillis) {
                            WriteLogUtil.write("======接收指令超时超时=======");
                            mICommandParse.onTimeOut(mCurrentCommand);
                            timeMillis = 0;
                            return;
                        }
                        int available = inputStream.available();
                        if (available > 0) {
                            int size = inputStream.read(received);
                            if (size > 0) {
                                String rHexStr = ByteUtil.bytes2HexStr(received, 0, size);
                                WriteLogUtil.write("=======接收指令--》:" + rHexStr);
                                if (mICommandParse.verifyCommand(rHexStr)) {
                                    sendNum = 0;
                                    timeMillis = 0;
                                    mCurrentCommand = "";
                                } else {
                                    if (!TextUtils.isEmpty(mCurrentCommand) && sendNum < 5) {
                                        WriteLogUtil.write("准备重发指令");
                                        WriteLogUtil.write("=======重发次数--》:" + sendNum);
                                        RxTimerUtil.timer(1000, new RxTimerUtil.IRxNext() {

                                            @Override
                                            public void doNext(long number) {
                                                WriteLogUtil.write("开始重发指令");
                                                sendCommand(mCurrentCommand);
                                                sendNum++;
                                            }
                                        });
                                    } else {
                                        sendNum = 0;
                                    }
                                }
//                                mICommandParse.verifyCommand(rHexStr);
//                                timeMillis = 0;
                            }
                        }
                    }
                });
    }

    //重定向回调接口
    public void setICommandParse(ICommandParse ICommandParse) {
        this.mICommandParse = ICommandParse;
        this.mICommandParse.setRealSerialPort(this);
    }

    /**
     * 关闭串口
     */
    public synchronized void close() {
        if (disposable != null && !disposable.isDisposed()) {
            disposable.dispose();
        }

        if (inputStream != null) {
            try {
                inputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        if (null != mSendCommandExecutor) {
            mSendCommandExecutor.shutdown();
        }

        if (outputStream != null) {
            try {
                outputStream.flush();
                outputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        if (mSerialPort != null) {
            mSerialPort.close();
        }

        if (mICommandParse != null) {
            mICommandParse.setRealSerialPort(null);
            mICommandParse = null;
        }

        inputStream = null;
        outputStream = null;
        mSerialPort = null;
    }

    public interface ConnectCallback {
        void onConnectSuccess();

        void onConnectError();
    }
}
