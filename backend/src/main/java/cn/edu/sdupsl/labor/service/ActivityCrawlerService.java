package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.dto.crawler.CrawlActivitySaveRequest;
import cn.edu.sdupsl.labor.dto.crawler.CrawlSourceSaveRequest;
import cn.edu.sdupsl.labor.entity.ActCrawlActivity;
import cn.edu.sdupsl.labor.entity.ActCrawlSource;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.mapper.ActCrawlActivityMapper;
import cn.edu.sdupsl.labor.mapper.ActCrawlSourceMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.vo.crawler.CrawlTriggerReportVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

@Service
public class ActivityCrawlerService {

    private static final Logger log = LoggerFactory.getLogger(ActivityCrawlerService.class);
    private static final String POLITE_UA =
            "SDUPSL-LaborPlatform-Crawler/2.0 (+https://www.sdupsl.edu.cn; Campus Academic Practice Aggregator)";
    private static final int FETCH_TIMEOUT_MS = 8000;
    private static final long POLITE_DELAY_MS = 250L;

    private final ActCrawlSourceMapper sourceMapper;
    private final ActCrawlActivityMapper activityMapper;
    private final SysDepartmentMapper departmentMapper;
    private final CrawlerHtmlParser htmlParser;

    public ActivityCrawlerService(
            ActCrawlSourceMapper sourceMapper,
            ActCrawlActivityMapper activityMapper,
            SysDepartmentMapper departmentMapper,
            CrawlerHtmlParser htmlParser) {
        this.sourceMapper = sourceMapper;
        this.activityMapper = activityMapper;
        this.departmentMapper = departmentMapper;
        this.htmlParser = htmlParser;
    }

    /**
     * 每 2 小时自动巡检全部启用的山政官网通知源（由 SchedulerConfig 控制开关）
     */
    @Scheduled(fixedDelay = 7200_000L, initialDelay = 120_000L)
    public void scheduledCrawlAll() {
        log.info("Starting scheduled SDUPSL campus notice crawl...");
        CrawlTriggerReportVO report = triggerCrawl(null);
        log.info("Scheduled crawl finished: sources={}, newlyInserted={}, duplicates={}",
                report.getSourcesExecuted(), report.getNewlyInserted(), report.getSkippedDuplicates());
    }

    // =========================================================================
    // 1. 公开活动检索（全员）与后台审核管理（ADMIN）
    // =========================================================================

    public PageResponse<ActCrawlActivity> pagePublicActivities(
            long page, long size, String sourceDept, String keyword) {
        return pageActivitiesInternal(page, size, 1, sourceDept, keyword);
    }

    public List<String> listPublicSourceDepts() {
        return activityMapper.selectList(
                new LambdaQueryWrapper<ActCrawlActivity>()
                        .eq(ActCrawlActivity::getAuditStatus, 1)
                        .select(ActCrawlActivity::getSourceDept)
        ).stream().map(ActCrawlActivity::getSourceDept).filter(StringUtils::hasText).distinct().sorted().toList();
    }

    public PageResponse<ActCrawlActivity> pageAdminActivities(
            long page, long size, Integer auditStatus, String sourceDept, String keyword) {
        return pageActivitiesInternal(page, size, auditStatus, sourceDept, keyword);
    }

    private PageResponse<ActCrawlActivity> pageActivitiesInternal(
            long page, long size, Integer auditStatus, String sourceDept, String keyword) {
        LambdaQueryWrapper<ActCrawlActivity> wrapper = new LambdaQueryWrapper<>();
        if (auditStatus != null) {
            wrapper.eq(ActCrawlActivity::getAuditStatus, auditStatus);
        }
        if (StringUtils.hasText(sourceDept)) {
            wrapper.eq(ActCrawlActivity::getSourceDept, sourceDept.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(ActCrawlActivity::getTitle, kw)
                    .or()
                    .like(ActCrawlActivity::getSummary, kw)
                    .or()
                    .like(ActCrawlActivity::getSourceDept, kw));
        }
        wrapper.orderByDesc(ActCrawlActivity::getIsPinned)
                .orderByDesc(ActCrawlActivity::getPublishDate)
                .orderByDesc(ActCrawlActivity::getId);

        Page<ActCrawlActivity> mpPage = activityMapper.selectPage(new Page<>(page, size), wrapper);
        return new PageResponse<>(mpPage.getTotal(), mpPage.getCurrent(), mpPage.getSize(), mpPage.getRecords());
    }

    @Transactional(rollbackFor = Exception.class)
    public ActCrawlActivity createManualActivity(CrawlActivitySaveRequest req) {
        String url = req.getOriginUrl().trim();
        String hash = htmlParser.md5Hex(url);
        if (activityMapper.selectCount(new LambdaQueryWrapper<ActCrawlActivity>()
                .eq(ActCrawlActivity::getUrlHash, hash)) > 0) {
            throw new BusinessException("该原网页链接已存在，请勿重复录入");
        }
        ActCrawlActivity entity = new ActCrawlActivity();
        entity.setSourceId(null);
        entity.setTitle(req.getTitle().trim());
        entity.setSourceDept(req.getSourceDept().trim());
        entity.setOriginUrl(url);
        entity.setUrlHash(hash);
        entity.setApplyUrl(StringUtils.hasText(req.getApplyUrl()) ? req.getApplyUrl().trim() : null);
        entity.setPublishDate(req.getPublishDate() != null ? req.getPublishDate() : LocalDate.now());
        entity.setSummary(StringUtils.hasText(req.getSummary()) ? req.getSummary().trim() : null);
        entity.setIsPinned(Objects.equals(req.getIsPinned(), 1) ? 1 : 0);
        entity.setAuditStatus(validateAuditStatus(req.getAuditStatus()));
        entity.setCrawledAt(LocalDateTime.now());
        activityMapper.insert(entity);
        return activityMapper.selectById(entity.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public ActCrawlActivity updateActivity(Long id, CrawlActivitySaveRequest req) {
        ActCrawlActivity existing = activityMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "公开活动记录不存在");
        }
        String url = req.getOriginUrl().trim();
        String hash = htmlParser.md5Hex(url);
        if (activityMapper.selectCount(new LambdaQueryWrapper<ActCrawlActivity>()
                .eq(ActCrawlActivity::getUrlHash, hash)
                .ne(ActCrawlActivity::getId, id)) > 0) {
            throw new BusinessException("修改后的原网页链接与其他记录重复");
        }
        existing.setTitle(req.getTitle().trim());
        existing.setSourceDept(req.getSourceDept().trim());
        existing.setOriginUrl(url);
        existing.setUrlHash(hash);
        existing.setApplyUrl(StringUtils.hasText(req.getApplyUrl()) ? req.getApplyUrl().trim() : null);
        if (req.getPublishDate() != null) {
            existing.setPublishDate(req.getPublishDate());
        }
        existing.setSummary(StringUtils.hasText(req.getSummary()) ? req.getSummary().trim() : null);
        existing.setIsPinned(Objects.equals(req.getIsPinned(), 1) ? 1 : 0);
        existing.setAuditStatus(validateAuditStatus(req.getAuditStatus()));
        activityMapper.updateById(existing);
        return activityMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public ActCrawlActivity patchActivityFlags(Long id, Integer auditStatus, Integer isPinned) {
        ActCrawlActivity existing = activityMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "公开活动记录不存在");
        }
        if (auditStatus != null) {
            existing.setAuditStatus(validateAuditStatus(auditStatus));
        }
        if (isPinned != null) {
            existing.setIsPinned(Objects.equals(isPinned, 1) ? 1 : 0);
        }
        activityMapper.updateById(existing);
        return activityMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteActivity(Long id) {
        if (activityMapper.selectById(id) == null) {
            throw new BusinessException(404, "公开活动记录不存在");
        }
        activityMapper.deleteById(id);
    }

    // =========================================================================
    // 2. 爬虫数据源规则 CRUD
    // =========================================================================

    public List<ActCrawlSource> listSources() {
        return sourceMapper.selectList(
                new LambdaQueryWrapper<ActCrawlSource>()
                        .orderByDesc(ActCrawlSource::getIsEnabled)
                        .orderByAsc(ActCrawlSource::getId)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public ActCrawlSource createSource(CrawlSourceSaveRequest req) {
        ActCrawlSource src = new ActCrawlSource();
        applySourceFields(src, req);
        src.setConsecutiveEmptyCount(0);
        sourceMapper.insert(src);
        return sourceMapper.selectById(src.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public ActCrawlSource updateSource(Long id, CrawlSourceSaveRequest req) {
        ActCrawlSource existing = sourceMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "爬虫数据源不存在");
        }
        applySourceFields(existing, req);
        sourceMapper.updateById(existing);
        return sourceMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteSource(Long id) {
        if (sourceMapper.selectById(id) == null) {
            throw new BusinessException(404, "爬虫数据源不存在");
        }
        sourceMapper.deleteById(id);
    }

    private void applySourceFields(ActCrawlSource src, CrawlSourceSaveRequest req) {
        src.setDeptId(req.getDeptId());
        src.setSourceName(req.getSourceName().trim());
        src.setBaseUrl(req.getBaseUrl().trim());
        src.setListUrl(req.getListUrl().trim());
        src.setItemSelector(req.getItemSelector().trim());
        src.setTitleSelector(req.getTitleSelector().trim());
        src.setDateSelector(StringUtils.hasText(req.getDateSelector()) ? req.getDateSelector().trim() : null);
        src.setContentSelector(StringUtils.hasText(req.getContentSelector()) ? req.getContentSelector().trim() : null);
        src.setKeywordWhitelist(StringUtils.hasText(req.getKeywordWhitelist()) ? req.getKeywordWhitelist().trim() : null);
        src.setDefaultAuditStatus(Objects.equals(req.getDefaultAuditStatus(), 0) ? 0 : 1);
        src.setIsEnabled(Objects.equals(req.getIsEnabled(), 0) ? 0 : 1);
    }

    // =========================================================================
    // 3. 爬虫执行引擎（支持真实 HTTP 抓取与可测试 HTML Provider 注入）
    // =========================================================================

    public CrawlTriggerReportVO triggerCrawl(Long sourceId) {
        return triggerCrawlWithFetcher(sourceId, this::fetchHtmlPolitely, true);
    }

    /**
     * 核心采集流水线（支持测试环境注入模拟 HTML Provider 验证解析/去重/空列表预警）
     */
    public CrawlTriggerReportVO triggerCrawlWithFetcher(
            Long sourceId,
            Function<String, String> htmlFetcher,
            boolean enablePoliteDelay) {
        List<ActCrawlSource> targets;
        if (sourceId != null) {
            ActCrawlSource one = sourceMapper.selectById(sourceId);
            if (one == null) {
                throw new BusinessException(404, "指定的爬虫数据源不存在");
            }
            targets = List.of(one);
        } else {
            targets = sourceMapper.selectList(
                    new LambdaQueryWrapper<ActCrawlSource>()
                            .eq(ActCrawlSource::getIsEnabled, 1)
                            .orderByAsc(ActCrawlSource::getId)
            );
        }

        CrawlTriggerReportVO report = new CrawlTriggerReportVO();
        report.setSourcesExecuted(targets.size());

        for (ActCrawlSource source : targets) {
            CrawlTriggerReportVO.SourceRunResult run = crawlSingleSource(source, htmlFetcher, enablePoliteDelay);
            report.getDetails().add(run);
            report.setTotalFoundItems(report.getTotalFoundItems() + run.getParsedNodes());
            report.setNewlyInserted(report.getNewlyInserted() + run.getInsertedCount());
            report.setSkippedDuplicates(report.getSkippedDuplicates() + run.getDuplicateCount());
            report.setMatchedKeywords(report.getMatchedKeywords() + run.getInsertedCount() + run.getDuplicateCount());
        }
        return report;
    }

    private CrawlTriggerReportVO.SourceRunResult crawlSingleSource(
            ActCrawlSource source,
            Function<String, String> htmlFetcher,
            boolean enablePoliteDelay) {
        CrawlTriggerReportVO.SourceRunResult result = new CrawlTriggerReportVO.SourceRunResult();
        result.setSourceId(source.getId());
        result.setSourceName(source.getSourceName());

        LocalDateTime now = LocalDateTime.now();
        int currentEmpty = source.getConsecutiveEmptyCount() == null ? 0 : source.getConsecutiveEmptyCount();

        try {
            String listHtml = htmlFetcher.apply(source.getListUrl());
            List<CrawlerHtmlParser.ParsedListItem> parsedItems = htmlParser.parseListHtml(listHtml, source);
            result.setParsedNodes(parsedItems.size());

            if (parsedItems.isEmpty()) {
                int nextEmpty = currentEmpty + 1;
                source.setConsecutiveEmptyCount(nextEmpty);
                source.setLastCrawlAt(now);
                String warnMsg = "未解析到任何列表节点（连续空列表第 " + nextEmpty + " 次，请检查网页是否改版）";
                source.setLastCrawlMsg(warnMsg);
                sourceMapper.updateById(source);

                result.setSuccess(false);
                result.setConsecutiveEmptyCount(nextEmpty);
                result.setMessage(warnMsg);
                return result;
            }

            String deptLabel = resolveSourceDeptName(source);
            int inserted = 0;
            int duplicates = 0;

            for (CrawlerHtmlParser.ParsedListItem item : parsedItems) {
                if (!htmlParser.matchesKeywordWhitelist(item.title(), source.getKeywordWhitelist())) {
                    continue;
                }
                String urlHash = htmlParser.md5Hex(item.originUrl());
                long existsCount = activityMapper.selectCount(
                        new LambdaQueryWrapper<ActCrawlActivity>().eq(ActCrawlActivity::getUrlHash, urlHash)
                );
                if (existsCount > 0) {
                    duplicates++;
                    continue;
                }

                // 增量新链接：礼貌间隔后抓取详情页提取正文摘要与内嵌报名/附件链接
                CrawlerHtmlParser.ParsedDetail detail = new CrawlerHtmlParser.ParsedDetail(null, null);
                try {
                    if (enablePoliteDelay) {
                        Thread.sleep(POLITE_DELAY_MS);
                    }
                    String detailHtml = htmlFetcher.apply(item.originUrl());
                    detail = htmlParser.parseDetailHtml(detailHtml, item.originUrl(), source.getContentSelector());
                } catch (Exception detailEx) {
                    log.debug("Detail fetch skipped for {}: {}", item.originUrl(), detailEx.getMessage());
                }

                ActCrawlActivity act = new ActCrawlActivity();
                act.setSourceId(source.getId());
                act.setTitle(truncate(item.title(), 255));
                act.setSourceDept(truncate(deptLabel, 64));
                act.setOriginUrl(truncate(item.originUrl(), 512));
                act.setUrlHash(urlHash);
                act.setApplyUrl(truncate(detail.applyUrl(), 512));
                act.setPublishDate(item.publishDate() != null ? item.publishDate() : LocalDate.now());
                act.setSummary(truncate(detail.summary(), 500));
                act.setIsPinned(0);
                act.setAuditStatus(Objects.equals(source.getDefaultAuditStatus(), 0) ? 0 : 1);
                act.setCrawledAt(now);
                activityMapper.insert(act);
                inserted++;
            }

            source.setConsecutiveEmptyCount(0);
            source.setLastCrawlAt(now);
            String okMsg = String.format("抓取成功：解析 %d 条节点，新增 %d 条实践活动，去重跳过 %d 条",
                    parsedItems.size(), inserted, duplicates);
            source.setLastCrawlMsg(okMsg);
            sourceMapper.updateById(source);

            result.setSuccess(true);
            result.setInsertedCount(inserted);
            result.setDuplicateCount(duplicates);
            result.setConsecutiveEmptyCount(0);
            result.setMessage(okMsg);
            return result;
        } catch (Exception ex) {
            int nextEmpty = currentEmpty + 1;
            String errMsg = truncate("抓取异常（第 " + nextEmpty + " 次）：" + ex.getMessage(), 250);
            source.setConsecutiveEmptyCount(nextEmpty);
            source.setLastCrawlAt(now);
            source.setLastCrawlMsg(errMsg);
            sourceMapper.updateById(source);

            log.warn("Crawler source [{}] failed: {}", source.getSourceName(), ex.getMessage());
            result.setSuccess(false);
            result.setConsecutiveEmptyCount(nextEmpty);
            result.setMessage(errMsg);
            return result;
        }
    }

    private String fetchHtmlPolitely(String url) {
        try {
            return Jsoup.connect(url)
                    .userAgent(POLITE_UA)
                    .timeout(FETCH_TIMEOUT_MS)
                    .followRedirects(true)
                    .ignoreContentType(true)
                    .get()
                    .outerHtml();
        } catch (Exception e) {
            throw new RuntimeException("HTTP请求失败: " + e.getMessage(), e);
        }
    }

    private String resolveSourceDeptName(ActCrawlSource source) {
        if (source.getDeptId() != null) {
            SysDepartment dept = departmentMapper.selectById(source.getDeptId());
            if (dept != null && StringUtils.hasText(dept.getDeptName())) {
                return dept.getDeptName();
            }
        }
        String name = source.getSourceName();
        int dash = name.indexOf('-');
        return dash > 0 ? name.substring(0, dash).trim() : name;
    }

    private Integer validateAuditStatus(Integer status) {
        if (status == null) return 1;
        if (status != 0 && status != 1 && status != 2) {
            throw new BusinessException("审核状态取值非法（仅支持 0-待审 / 1-公开 / 2-隐藏）");
        }
        return status;
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() > maxLen ? val.substring(0, maxLen) : val;
    }
}
