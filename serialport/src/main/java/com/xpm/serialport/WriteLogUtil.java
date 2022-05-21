package com.xpm.serialport;

import android.os.Environment;
import android.text.TextUtils;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import io.reactivex.Observable;
import io.reactivex.ObservableEmitter;
import io.reactivex.ObservableOnSubscribe;
import io.reactivex.schedulers.Schedulers;

public class WriteLogUtil {
    public static final int FILE_SIZE = 5 * 1024 * 1024;
    public static boolean writeLog = true;

    public static void write(final String text) {
        Log.e("##", text);
        if (!writeLog) {
            Log.e("##", "writeLog:" + writeLog);
            return;
        }
        final String path = Environment.getExternalStorageDirectory().getPath() + "/xpm/log";
        if (TextUtils.isEmpty(path))
            return;
        createDir(path);
        Observable.create(new ObservableOnSubscribe<Object>() {

            @Override
            public void subscribe(ObservableEmitter<Object> observableEmitter) throws Exception {
                File file = checkFile(path);
                if (null != file) {
                    try {
                        FileWriter writer = new FileWriter(file, true);
                        Calendar calendar = Calendar.getInstance();
                        String time = DateUtil.formatDate(calendar.getTime(), DateUtil.DateFormat.DB_DATE);
                        writer.write("\n");
                        writer.write(time + ":" + text);
                        writer.flush();
                        writer.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }

                }
            }
        }).subscribeOn(Schedulers.io())
                .subscribe();

    }

    private static File checkFile(String path) {
        File file = new File(path);
        if (!file.exists()) {
            file.mkdirs();
        }
        List<File> fileList = listFileSortByModifyTime(path);
        if (null != fileList && fileList.size() > 0) {
            for (int i = 0; i < fileList.size(); i++) {
                if (fileList.get(i).length() < FILE_SIZE) {
                    return fileList.get(i);
                }
            }
        }


        Log.e("AAA","................新建日志文件..............");
        Calendar calendar = Calendar.getInstance();
        String name = DateUtil.formatDate(calendar.getTime(), DateUtil.DateFormat.TIME_STAMP) + ".txt";
        File newFile = new File(path + File.separator + name);
        if (!newFile.exists()) {
            try {
                newFile.createNewFile();
                List<File> newFileList = listFileSortByModifyTime(path);
                if (null != newFileList && newFileList.size() > 2) {
                    List<File> delFileList = new ArrayList<>();
                    for (int i = 0; i < newFileList.size() - 2; i++) {
                        delFileList.add(newFileList.get(i));
                    }

                    for (int j = 0; j < delFileList.size(); j++) {
                        Log.e("AAA","删除日志文件:" + delFileList.get(j).getName() + ".txt");
                        delFileList.get(j).delete();
                    }
                    List<File> tFileList = listFileSortByModifyTime(path);
                    for (int i = 0; i < tFileList.size(); i++) {
                        Log.e("AAA","剩余日志文件:" + tFileList.get(i).getName() + ".txt");
                    }
                }
                return newFile;
            } catch (IOException e) {
                Log.e("##", "e=" + e.getMessage());
                e.printStackTrace();
            }
        }
        return null;
    }


    /**
     * 获取目录下所有文件(按时间排序)
     *
     * @param path
     * @return
     */
    public static List<File> listFileSortByModifyTime(String path) {
        List<File> list = getFilesye(path, new ArrayList<File>());
        if (list != null && list.size() > 0) {
            Collections.sort(list, new Comparator<File>() {
                public int compare(File file, File newFile) {
                    if (file.lastModified() < newFile.lastModified()) {
                        return -1;
                    } else if (file.lastModified() == newFile.lastModified()) {
                        return 0;
                    } else {
                        return 1;
                    }
                }
            });
        }
        return list;
    }

    /**
     * 获取目录下所有文件
     *
     * @param realpath
     * @param files
     * @return
     */
    public static List<File> getFilesye(String realpath, List<File> files) {
        File realFile = new File(realpath);
        if (realFile.isDirectory()) {
            File[] subfiles = realFile.listFiles();
            for (File file : subfiles) {
                if (file.isDirectory()) {
                    getFilesye(file.getAbsolutePath(), files);
                } else {
                    files.add(file);
                }
            }
        }
        return files;
    }

    public String read(String path) {
        if (TextUtils.isEmpty(path))
            return "";
        File file = new File(path);
        if (file.exists()) {
            File[] fileList = file.listFiles();
            if (null != fileList) {
                int index = 0;
                for (int i = 0; i < fileList.length - 1; i++) {
                    String fileName = fileList[index].getName();
                    if (fileName.compareTo(fileList[i + 1].getName()) < 0)
                        index = i + 1;
                    i++;
                }
                Log.e("##", "path=" + fileList[index].getAbsolutePath());
                FileReader fileReader = null;
                BufferedReader bufferedReader = null;

                try {
                    fileReader = new FileReader(fileList[index]);
                    StringBuilder builder = new StringBuilder();
                    bufferedReader = new BufferedReader(fileReader);
                    String text = "";
                    while ((text = bufferedReader.readLine()) != null) {
                        builder.append(text);
                        if (!TextUtils.isEmpty(text))
                            builder.append("\n");
                    }
                    return builder.toString();
                } catch (FileNotFoundException e) {
                    e.printStackTrace();
                } catch (IOException e) {
                    Log.e("##", "e=" + e.getMessage());
                    e.printStackTrace();
                } finally {
                    try {
                        if (null != fileReader)
                            fileReader.close();
                        if (null != bufferedReader)
                            bufferedReader.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }

                }
            }
        }
        return "";
    }

    /**
     * 递归创建文件目录
     *
     * @param path
     */
    public static void createDir(String path) {
        if (!ExistSDCard()) {
            return;
        }
        File file = new File(path);
        if (!file.exists()) {
            try {
                file.mkdirs();
            } catch (Exception e) {
                Log.e("FileUtil.CreateDir", "error on create dirs:" + e.getStackTrace());
            }
        }
    }

    public static boolean ExistSDCard() {
        if (Environment.getExternalStorageState().equals(
                Environment.MEDIA_MOUNTED)) {
            return true;
        }
        return false;
    }

}
