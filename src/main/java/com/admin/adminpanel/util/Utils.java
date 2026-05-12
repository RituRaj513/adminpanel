package com.admin.adminpanel.util;

import java.util.Random;
import java.util.UUID;

public class Utils {

    public static String generateOTP(){
        return String.valueOf(100000 + new Random().nextInt(900000));
    }

    public static String generatePassword(){
        return UUID.randomUUID().toString().substring(0,8);
    }

    public static String generateToken(){
        return UUID.randomUUID().toString();
    }
}