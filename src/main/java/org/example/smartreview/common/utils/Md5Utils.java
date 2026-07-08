package org.example.smartreview.common.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 中文注释：Md5Utils 属于公共工具模块，提供可复用的无状态工具方法，避免业务代码重复实现底层细节。
 */
@Slf4j
public class Md5Utils {
//    文件去重，生成文件指纹
    private Md5Utils(){}

    //计算字符串MD5哈希值
    public static String md5(String text){
        try{
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();

            for (byte b : digest){
//                格式化为两位十六进制小写字符串，返回32位MD5字符串
                sb.append(String.format("%02x",b));
            }
            return sb.toString();

        }catch (Exception e){
            throw new RuntimeException("MD5计算失败",e);
        }
    }

    public static String md5(InputStream inputStream){
        try{
            MessageDigest md = MessageDigest.getInstance("MD5");

            byte[] buffer = new byte[8192];
            int len;

            while ((len = inputStream.read(buffer)) != -1){
                md.update(buffer,0,len);
            }

            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder();

            for (byte b : digest){
                sb.append(String.format("%02x",b));
            }

            return sb.toString();

        }catch (Exception e){
            throw new RuntimeException("文件MD5计算失败",e);
        }
    }
}
