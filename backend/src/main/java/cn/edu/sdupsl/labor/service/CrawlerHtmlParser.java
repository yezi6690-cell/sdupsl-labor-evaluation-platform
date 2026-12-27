package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.entity.ActCrawlSource;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 山政官网公开通知 HTML 解析器：
 * 负责列表节点解析、相对 URL 转绝对 URL、关键词白名单匹配、MD5 去重指纹、正文摘要及报名/附件链接嗅探。
 */
@Component
public class CrawlerHtmlParser {

    public static final List<String> DEFAULT_KEYWORDS = List.of(
            "劳动", "志愿", "社会实践", "三下乡", "西部计划", "普法",
            "法律援助", "勤工助学", "实习", "创新创业", "竞赛", "公益", "招募"
    );

    private static final Pattern DATE_PATTERN = Pattern.compile("(20\\d{2})[-/.年](\\d{1,2})[-/.月](\\d{1,2})");
    private static final List<String> APPLY_HOST_HINTS = List.of(
            "wjx.cn", "wjx.top", "docs.qq.com", "jinshuju", "jsj.top", "f.wps.cn", "mikecrm"
    );
    private static final List<String> APPLY_EXT_HINTS = List.of(
            ".doc", ".docx", ".xls", ".xlsx", ".pdf"
    );
    private static final List<String> APPLY_TEXT_HINTS = List.of(
            "报名", "申请表", "申报表", "登记表", "附件", "问卷"
    );

    public record ParsedListItem(String title, String originUrl, LocalDate publishDate) {
    }

    public record ParsedDetail(String summary, String applyUrl) {
    }

    public List<ParsedListItem> parseListHtml(String html, ActCrawlSource source) {
        if (!StringUtils.hasText(html)) {
            return List.of();
        }
        String baseUri = StringUtils.hasText(source.getListUrl()) ? source.getListUrl() : source.getBaseUrl();
        Document doc = Jsoup.parse(html, baseUri);
        Elements rows = doc.select(source.getItemSelector());
        List<ParsedListItem> items = new ArrayList<>();

        for (Element row : rows) {
            Element link = StringUtils.hasText(source.getTitleSelector())
                    ? row.selectFirst(source.getTitleSelector())
                    : row.selectFirst("a");
            if (link == null) {
                continue;
            }
            String title = link.attr("title");
            if (!StringUtils.hasText(title)) {
                title = link.text();
            }
            title = title.trim();
            String absHref = link.absUrl("href");
            if (!StringUtils.hasText(absHref)) {
                // 当 listUrl 缺失基准路径时退回 baseUrl 解析
                String rawHref = link.attr("href").trim();
                if (StringUtils.hasText(rawHref) && StringUtils.hasText(source.getBaseUrl())) {
                    Document fallback = Jsoup.parse("<a href=\"" + rawHref + "\">x</a>", source.getBaseUrl());
                    absHref = fallback.selectFirst("a").absUrl("href");
                }
            }
            if (!StringUtils.hasText(title) || !StringUtils.hasText(absHref)) {
                continue;
            }

            LocalDate pubDate = null;
            if (StringUtils.hasText(source.getDateSelector())) {
                Element dateEl = row.selectFirst(source.getDateSelector());
                if (dateEl != null) {
                    pubDate = extractDate(dateEl.text());
                }
            }
            if (pubDate == null) {
                pubDate = extractDate(row.text());
            }

            items.add(new ParsedListItem(title, absHref.trim(), pubDate));
        }
        return items;
    }

    public boolean matchesKeywordWhitelist(String title, String customWhitelist) {
        if (!StringUtils.hasText(title)) {
            return false;
        }
        List<String> keywords = resolveKeywords(customWhitelist);
        String lowerTitle = title.toLowerCase(Locale.ROOT);
        for (String kw : keywords) {
            if (lowerTitle.contains(kw.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public ParsedDetail parseDetailHtml(String html, String pageUrl, String contentSelector) {
        if (!StringUtils.hasText(html)) {
            return new ParsedDetail(null, null);
        }
        Document doc = Jsoup.parse(html, pageUrl);
        Element container = StringUtils.hasText(contentSelector) ? doc.selectFirst(contentSelector) : null;
        if (container == null) {
            container = doc.body();
        }
        if (container == null) {
            return new ParsedDetail(null, null);
        }

        String rawText = container.text().replaceAll("\\s+", " ").trim();
        String summary = rawText.length() > 200 ? rawText.substring(0, 200) + "..." : rawText;

        String applyUrl = sniffApplyUrl(container.select("a[href]"));
        if (applyUrl == null) {
            applyUrl = sniffApplyUrl(doc.select("a[href]"));
        }
        return new ParsedDetail(summary, applyUrl);
    }

    private String sniffApplyUrl(Elements links) {
        String attachmentCandidate = null;
        for (Element a : links) {
            String absUrl = a.absUrl("href").trim();
            if (!StringUtils.hasText(absUrl) || absUrl.startsWith("javascript:") || absUrl.startsWith("#")) {
                continue;
            }
            String lowerUrl = absUrl.toLowerCase(Locale.ROOT);
            String anchorText = a.text().trim();

            for (String host : APPLY_HOST_HINTS) {
                if (lowerUrl.contains(host)) {
                    return absUrl;
                }
            }
            for (String ext : APPLY_EXT_HINTS) {
                if (lowerUrl.contains(ext)) {
                    attachmentCandidate = absUrl;
                    break;
                }
            }
            if (attachmentCandidate == null) {
                for (String hint : APPLY_TEXT_HINTS) {
                    if (anchorText.contains(hint)) {
                        attachmentCandidate = absUrl;
                        break;
                    }
                }
            }
        }
        return attachmentCandidate;
    }

    public LocalDate extractDate(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        Matcher m = DATE_PATTERN.matcher(text);
        if (m.find()) {
            try {
                int y = Integer.parseInt(m.group(1));
                int mo = Integer.parseInt(m.group(2));
                int d = Integer.parseInt(m.group(3));
                return LocalDate.of(y, mo, d);
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    public List<String> resolveKeywords(String customWhitelist) {
        if (!StringUtils.hasText(customWhitelist)) {
            return DEFAULT_KEYWORDS;
        }
        String[] parts = customWhitelist.split("[,，;；、\\s]+");
        List<String> result = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim();
            if (!t.isEmpty()) {
                result.add(t);
            }
        }
        return result.isEmpty() ? DEFAULT_KEYWORDS : result;
    }

    public String md5Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.trim().getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(32);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 algorithm not available", e);
        }
    }
}
