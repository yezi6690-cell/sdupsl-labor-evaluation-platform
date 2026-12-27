package cn.edu.sdupsl.labor.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 中文全角标点智能规范化与合规检测器（对齐《山东政法学院劳动修养评价手册》格式要求）：
 * 1. 自动将半角 , : ; ? ! () 转换为全角 ， ： ； ？ ！ （） 并清理全角标点后冗余半角空格；
 * 2. 自动将成对直双引号 "..." 与直单引号 '...' 按奇偶配对转为中文弯引号 “...” / ‘...’；
 * 3. 智能保护数字小数点与时间/比例格式（如 1.5、2026.12、10:30 不误转）。
 */
@Component
public class ChinesePunctuationNormalizer {

    public String normalize(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        StringBuilder out = new StringBuilder(input.length() + 16);
        boolean doubleQuoteOpen = true;
        boolean singleQuoteOpen = true;
        int len = input.length();

        for (int i = 0; i < len; i++) {
            char ch = input.charAt(i);
            char prev = i > 0 ? input.charAt(i - 1) : 0;
            char next = i + 1 < len ? input.charAt(i + 1) : 0;

            if (ch == '"') {
                out.append(doubleQuoteOpen ? '“' : '”');
                doubleQuoteOpen = !doubleQuoteOpen;
                continue;
            }
            if (ch == '\'') {
                // 保护英文缩写如 don't / it's
                if (isAsciiLetter(prev) && isAsciiLetter(next)) {
                    out.append(ch);
                } else {
                    out.append(singleQuoteOpen ? '‘' : '’');
                    singleQuoteOpen = !singleQuoteOpen;
                }
                continue;
            }

            // 保护 URL 协议中的 :// 与时间比例中的 数字:数字（如 10:30）
            if (ch == ':') {
                if ((isDigit(prev) && isDigit(next)) || isPartOfUrlProtocol(input, i)) {
                    out.append(ch);
                } else {
                    out.append('：');
                    i = skipTrailingSpacesBeforeCjkOrQuote(input, i);
                }
                continue;
            }

            if (ch == ',') {
                // 保护英文千分位数字如 1,000
                if (isDigit(prev) && isDigit(next)) {
                    out.append(ch);
                } else {
                    out.append('，');
                    i = skipTrailingSpacesBeforeCjkOrQuote(input, i);
                }
                continue;
            }

            if (ch == ';') {
                out.append('；');
                i = skipTrailingSpacesBeforeCjkOrQuote(input, i);
                continue;
            }

            if (ch == '?') {
                out.append('？');
                i = skipTrailingSpacesBeforeCjkOrQuote(input, i);
                continue;
            }

            if (ch == '!') {
                out.append('！');
                i = skipTrailingSpacesBeforeCjkOrQuote(input, i);
                continue;
            }

            if (ch == '(') {
                out.append('（');
                continue;
            }

            if (ch == ')') {
                out.append('）');
                continue;
            }

            // 保留小数点与日期点（如 1.5、2026.12），不做强制替换
            out.append(ch);
        }
        return out.toString();
    }

    /**
     * 检测专业劳动实习故事正文中残留的英文直引号或紧邻中文字符的半角标点
     */
    public List<String> detectHalfWidthViolations(String text) {
        List<String> issues = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return issues;
        }
        int len = text.length();
        boolean hasDoubleQuote = false;
        boolean hasSingleQuote = false;
        StringBuilder badMarks = new StringBuilder();

        for (int i = 0; i < len; i++) {
            char ch = text.charAt(i);
            char prev = i > 0 ? text.charAt(i - 1) : 0;
            char next = i + 1 < len ? text.charAt(i + 1) : 0;

            if (ch == '"') {
                hasDoubleQuote = true;
                continue;
            }
            if (ch == '\'' && !(isAsciiLetter(prev) && isAsciiLetter(next))) {
                hasSingleQuote = true;
                continue;
            }
            if (ch == ',' || ch == ';' || ch == '?' || ch == '!' || ch == ':' || ch == '(' || ch == ')') {
                if (ch == ':' && ((isDigit(prev) && isDigit(next)) || isPartOfUrlProtocol(text, i))) {
                    continue;
                }
                if (ch == ',' && isDigit(prev) && isDigit(next)) {
                    continue;
                }
                if (isCjkOrChinesePunct(prev) || isCjkOrChinesePunct(next)
                        || (next == ' ' && i + 2 < len && isCjkOrChinesePunct(text.charAt(i + 2)))
                        || (prev == ' ' && i >= 2 && isCjkOrChinesePunct(text.charAt(i - 2)))) {
                    if (badMarks.indexOf(String.valueOf(ch)) < 0) {
                        badMarks.append(ch).append(' ');
                    }
                }
            }
        }

        if (hasDoubleQuote || hasSingleQuote) {
            issues.add("正文中存在英文半角直引号（\" 或 '），请使用“一键转为中文全角标点”转换为中文弯引号");
        }
        if (badMarks.length() > 0) {
            issues.add("正文中存在与中文混排的英文半角标点（" + badMarks.toString().trim() + "），请转换为中文全角标点");
        }
        return issues;
    }

    private int skipTrailingSpacesBeforeCjkOrQuote(String s, int idx) {
        int j = idx + 1;
        while (j < s.length() && (s.charAt(j) == ' ' || s.charAt(j) == '\t')) {
            j++;
        }
        if (j > idx + 1 && j < s.length()) {
            char afterSpace = s.charAt(j);
            if (isCjkOrChinesePunct(afterSpace) || afterSpace == '"' || afterSpace == '\'' || isDigit(afterSpace)) {
                return j - 1;
            }
        }
        return idx;
    }

    private boolean isPartOfUrlProtocol(String s, int colonIdx) {
        return colonIdx + 2 < s.length() && s.charAt(colonIdx + 1) == '/' && s.charAt(colonIdx + 2) == '/';
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isAsciiLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private boolean isCjkOrChinesePunct(char c) {
        if (c == 0) return false;
        Character.UnicodeBlock block = Character.UnicodeBlock.of(c);
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                || block == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION
                || block == Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS
                || c == '“' || c == '”' || c == '‘' || c == '’';
    }
}
