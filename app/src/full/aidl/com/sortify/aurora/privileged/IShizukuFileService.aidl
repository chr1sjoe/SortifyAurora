package com.sortify.aurora.privileged;

import android.os.ParcelFileDescriptor;

interface IShizukuFileService {
    String listDirectory(String path) = 1;

    long copyFile(String src, String dst) = 2;

    boolean moveFile(String src, String dst) = 3;

    boolean makeDirectory(String path) = 4;

    boolean deleteFile(String path) = 5;

    ParcelFileDescriptor openRead(String path) = 6;

    boolean replaceFile(String path, in ParcelFileDescriptor source) = 7;

    boolean createFile(String path) = 8;

    boolean renameEntry(String path, String newName) = 9;

    boolean deleteEmptyDirectory(String path) = 10;

    String[] deleteTree(String path) = 11;

    void destroy() = 16777114;
}
