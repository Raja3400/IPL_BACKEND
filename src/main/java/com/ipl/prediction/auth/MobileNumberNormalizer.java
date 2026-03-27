package com.ipl.prediction.auth;

public final class MobileNumberNormalizer {

    private MobileNumberNormalizer() {
    }

    public static String normalize(String mobileNumber) {
        return mobileNumber.replaceAll("[\\s()-]", "");
    }
}
