package com.souten.springbootbase.utils;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;

public class FileTypeCheckUtil {

    public static boolean checkImageType(InputStream inputStream) {
        try {
            return ImageIO.read(inputStream) != null;
        } catch (IOException e) {
            return false;
        }
    }
}
