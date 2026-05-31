package com.souten.springbootbase.common;

public class FileConstant {
    public static final long MIN_FILE_SIZE = 1024;
    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    public static final String[] ALLOWED_EXTENSIONS = {"jpg", "jpeg", "png", "gif", "webp"};
    public static final String[] ALLOWED_MIME_TYPES = {"image/jpeg", "image/png", "image/gif", "image/webp"};
}
