package com.example.aircraftwarserver;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

final class Message {
    private static final Pattern SCORE = Pattern.compile("0|[1-9][0-9]{0,9}");

    static Map<String, Object> of(String type, Object... fields) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("type", type);
        for (int i = 0; i < fields.length; i += 2) {
            message.put((String) fields[i], fields[i + 1]);
        }
        return message;
    }

    static String string(Map<String, Object> object, String key) {
        Object value = object.get(key);
        return value instanceof String ? (String) value : "";
    }

    static Boolean bool(Map<String, Object> object, String key) {
        Object value = object.get(key);
        return value instanceof Boolean ? (Boolean) value : null;
    }

    static int score(Map<String, Object> object) {
        Object value = object.get("score");
        if (!(value instanceof JsonUtil.NumberToken)) {
            return -1;
        }
        String number = ((JsonUtil.NumberToken) value).text;
        if (!SCORE.matcher(number).matches()) {
            return -1;
        }
        long score = Long.parseLong(number);
        return score <= Integer.MAX_VALUE ? (int) score : -1;
    }

    static boolean validName(String name) {
        return !name.isBlank() && name.length() <= 40 && name.chars().noneMatch(Character::isISOControl);
    }

    static boolean validDifficulty(String difficulty) {
        return difficulty.equals("EASY") || difficulty.equals("MEDIUM") || difficulty.equals("HARD");
    }
}

