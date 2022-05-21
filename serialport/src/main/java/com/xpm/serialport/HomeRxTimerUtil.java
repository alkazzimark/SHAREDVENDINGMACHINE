package com.xpm.serialport;

import androidx.annotation.NonNull;

import java.util.concurrent.TimeUnit;

import io.reactivex.Observable;
import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;

public class HomeRxTimerUtil {

    private static Disposable mDisposable;

    /**
     * 每隔milliseconds毫秒后执行next操作
     *
     * @param milliseconds
     * @param next
     */
    public static void interval(long milliseconds, final IRxNext next) {
        Observable.interval(milliseconds, TimeUnit.MILLISECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<Long>() {
                    @Override
                    public void onSubscribe(@NonNull Disposable disposable) {
                        WriteLogUtil.write("===Observable.interval====onSubscribe====");
                        mDisposable = disposable;
                    }

                    @Override
                    public void onNext(@NonNull Long number) {
                        WriteLogUtil.write("===Observable.interval====onNext====");
                        if (next != null) {
                            next.doNext(number);
                        }
                    }

                    @Override
                    public void onError(@NonNull Throwable e) {
                        WriteLogUtil.write("===Observable.interval====onError====");
                    }

                    @Override
                    public void onComplete() {
                        WriteLogUtil.write("===Observable.interval====onComplete====");
                    }
                });
    }

    /**
     * 取消订阅
     */
    public static void cancel() {
        WriteLogUtil.write("mDisposable != null:" + (mDisposable != null));
        WriteLogUtil.write("!mDisposable.isDisposed():" + (!mDisposable.isDisposed()));
        if (mDisposable != null && !mDisposable.isDisposed()) {
            mDisposable.dispose();
            WriteLogUtil.write("定时器取消订阅");
        }
    }

    public interface IRxNext {
        void doNext(long number);
    }
}
