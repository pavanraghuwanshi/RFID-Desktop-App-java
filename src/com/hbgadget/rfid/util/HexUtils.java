package com.hbgadget.rfid.util;

public final class HexUtils {
    private HexUtils() {
    }

    public static byte[] toBytes(String value) {
        String hex = value == null ? "" : value.trim().replace(" ", "");
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Hex value must have an even number of characters");
        }

        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < hex.length(); i += 2) {
            int high = Character.digit(hex.charAt(i), 16);
            int low = Character.digit(hex.charAt(i + 1), 16);
            if (high < 0 || low < 0) {
                throw new IllegalArgumentException("Invalid hex value");
            }
            bytes[i / 2] = (byte) ((high << 4) + low);
        }
        return bytes;
    }

    public static String toHex(byte[] bytes) {
        if (bytes == null) {
            return "";
        }

        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            hex.append(String.format("%02X", value & 0xFF));
        }
        return hex.toString();
    }
}
