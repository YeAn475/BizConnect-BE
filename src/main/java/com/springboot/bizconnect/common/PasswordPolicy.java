package com.springboot.bizconnect.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 비밀번호 정책 (회원가입·비밀번호 변경·임시 비밀번호 발급 공통).
 * 프론트 src/lib/passwordPolicy.ts 와 규칙을 반드시 같게 유지할 것.
 *
 * 1) 반드시 지켜야 하는 규칙 (하나라도 어기면 사용 불가)
 *    - 8자 이상 64자 이하, 공백 금지
 *    - 연속된 숫자·문자 4자리 이상 금지 (1234, 4321, abcd, dcba)
 *    - 키보드 배열 4자리 이상 금지 (qwer, asdf, zxcv ...)
 *    - 같은 문자 3번 이상 연속 금지 (aaa, 111)
 *    - 자주 쓰이는 비밀번호 금지 (password, qwer1234 ...)
 *    - 이메일 아이디 포함 금지
 * 2) 강도 (문자 종류 = 영문 소문자·영문 대문자·숫자·특수문자)
 *    - 어려움: 4종류 + 10자 이상, 또는 3종류 + 12자 이상
 *    - 중간  : 3종류 이상, 또는 2종류 + 10자 이상
 *    - 쉬움  : 그 외
 *    → "중간" 이상만 사용할 수 있다.
 */
public final class PasswordPolicy {

    public enum Strength { INVALID, WEAK, MEDIUM, STRONG }

    public record Result(Strength strength, List<String> problems) {
        public boolean acceptable() {
            return strength == Strength.MEDIUM || strength == Strength.STRONG;
        }
    }

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 64;
    private static final int SEQUENCE_LIMIT = 4;
    private static final int REPEAT_LIMIT = 3;

    private static final String[] KEYBOARD_ROWS = {"1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm"};

    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "password", "password1", "password12", "password123", "passw0rd", "p@ssw0rd", "p@ssword",
            "qwer1234", "qwer1234!", "asdf1234", "zxcv1234", "1q2w3e4r", "1q2w3e4r!", "1q2w3e4r5t",
            "q1w2e3r4", "q1w2e3r4!", "zaq12wsx", "1qaz2wsx", "abc12345", "abcd1234", "abcd1234!",
            "admin123", "admin1234", "iloveyou", "iloveyou1", "welcome1", "welcome123", "letmein1",
            "sunshine", "football", "baseball", "dragon12", "monkey12", "master12", "superman",
            "qwertyui", "asdfghjk", "11111111", "12345678", "123456789", "1234567890", "87654321",
            "00000000", "a1234567", "aa123456", "test1234", "test1234!", "bizconnect", "bizconnect1");

    private PasswordPolicy() {
    }

    public static Result evaluate(String password, String email) {
        List<String> problems = new ArrayList<>();
        if (password == null || password.isEmpty()) {
            problems.add("비밀번호를 입력해주세요.");
            return new Result(Strength.INVALID, problems);
        }
        String lower = password.toLowerCase(Locale.ROOT);

        if (password.length() < MIN_LENGTH) problems.add("비밀번호는 " + MIN_LENGTH + "자 이상이어야 합니다.");
        if (password.length() > MAX_LENGTH) problems.add("비밀번호는 " + MAX_LENGTH + "자 이하여야 합니다.");
        if (password.chars().anyMatch(Character::isWhitespace)) problems.add("비밀번호에 공백을 쓸 수 없습니다.");
        if (hasSequence(lower)) problems.add("연속된 숫자·문자(1234, abcd, qwer 등)를 4자리 이상 쓸 수 없습니다.");
        if (hasRepeat(password)) problems.add("같은 문자를 3번 이상 연속해서 쓸 수 없습니다.");
        if (COMMON_PASSWORDS.contains(lower)) problems.add("너무 흔한 비밀번호입니다.");
        String emailId = emailId(email);
        if (emailId.length() >= 4 && lower.contains(emailId)) problems.add("비밀번호에 이메일 아이디를 넣을 수 없습니다.");

        if (!problems.isEmpty()) return new Result(Strength.INVALID, problems);

        int types = characterTypes(password);
        int length = password.length();
        Strength strength;
        if ((types == 4 && length >= 10) || (types >= 3 && length >= 12)) strength = Strength.STRONG;
        else if (types >= 3 || (types == 2 && length >= 10)) strength = Strength.MEDIUM;
        else strength = Strength.WEAK;
        return new Result(strength, problems);
    }

    /** 사용할 수 없는 비밀번호면 이유를 담아 예외를 던진다. */
    public static void requireAcceptable(String password, String email) {
        Result result = evaluate(password, email);
        if (!result.problems().isEmpty()) throw new RuntimeException(result.problems().get(0));
        if (!result.acceptable()) {
            throw new RuntimeException("비밀번호가 너무 쉽습니다. 영문 대·소문자, 숫자, 특수문자를 섞어 '중간' 이상으로 만들어주세요.");
        }
    }

    private static int characterTypes(String password) {
        boolean lower = false, upper = false, digit = false, special = false;
        for (char c : password.toCharArray()) {
            if (c >= 'a' && c <= 'z') lower = true;
            else if (c >= 'A' && c <= 'Z') upper = true;
            else if (Character.isDigit(c)) digit = true;
            else special = true;
        }
        return (lower ? 1 : 0) + (upper ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0);
    }

    // 1234 / 4321 / abcd / dcba 처럼 코드값이 1씩 늘거나 주는 4자리, 또는 키보드 한 줄을 따라 친 4자리
    private static boolean hasSequence(String lower) {
        int up = 1, down = 1;
        for (int i = 1; i < lower.length(); i++) {
            char prev = lower.charAt(i - 1), cur = lower.charAt(i);
            boolean sameKind = Character.isLetterOrDigit(prev) && Character.isLetterOrDigit(cur);
            up = sameKind && cur == prev + 1 ? up + 1 : 1;
            down = sameKind && cur == prev - 1 ? down + 1 : 1;
            if (up >= SEQUENCE_LIMIT || down >= SEQUENCE_LIMIT) return true;
        }
        for (String row : KEYBOARD_ROWS) {
            String reversed = new StringBuilder(row).reverse().toString();
            for (int i = 0; i + SEQUENCE_LIMIT <= row.length(); i++) {
                if (lower.contains(row.substring(i, i + SEQUENCE_LIMIT))
                        || lower.contains(reversed.substring(i, i + SEQUENCE_LIMIT))) return true;
            }
        }
        return false;
    }

    private static boolean hasRepeat(String password) {
        int run = 1;
        for (int i = 1; i < password.length(); i++) {
            run = password.charAt(i) == password.charAt(i - 1) ? run + 1 : 1;
            if (run >= REPEAT_LIMIT) return true;
        }
        return false;
    }

    private static String emailId(String email) {
        if (email == null) return "";
        int at = email.indexOf('@');
        return (at > 0 ? email.substring(0, at) : email).toLowerCase(Locale.ROOT);
    }
}
