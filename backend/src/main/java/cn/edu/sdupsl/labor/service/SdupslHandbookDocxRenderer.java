package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.dto.handbook.ProImageAnchorDTO;
import cn.edu.sdupsl.labor.dto.handbook.ValueAddedItemDTO;
import cn.edu.sdupsl.labor.entity.EvalGrade;
import cn.edu.sdupsl.labor.vo.handbook.HandbookDetailVO;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 《山东政法学院劳动修养评价手册》标准 Word (.docx) OOXML 像素级排版渲染引擎：
 * - 正文阐述统一锁定：宋体、小四(12pt)、纯黑(000000)、1.5倍行距、首行缩进2字符、段前0磅、段后0磅；
 * - 专业劳动自拟题目锁定：黑体、四号(14pt)、加粗、纯黑、居中；
 * - 图片按真实像素宽高比等比缩放排版，防止拉伸变形；
 * - 严禁输出任何“以上内容仅供参考”提示文字。
 */
@Component
public class SdupslHandbookDocxRenderer {

    private static final Logger log = LoggerFactory.getLogger(SdupslHandbookDocxRenderer.class);

    private static final String FONT_SONGTI = "宋体";
    private static final String FONT_HEITI = "黑体";
    private static final String COLOR_BLACK = "000000";
    private static final int TABLE_WIDTH_TWIPS = 8540; // A4 净版心宽度约 15.06cm

    private final MinioFileService minioFileService;

    public SdupslHandbookDocxRenderer(MinioFileService minioFileService) {
        this.minioFileService = minioFileService;
    }

    public byte[] renderDocx(HandbookDetailVO vo) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            configureA4PageLayout(doc);

            // 1. 独立封面页
            buildCoverPage(doc, vo);

            // 2. 独立《手册使用说明》页
            buildUsageGuidePage(doc);

            // 3. 一、理论学习评价
            buildTheorySection(doc, vo);

            // 4. 二、劳动实践评价（日常劳动 / 服务劳动 / 专业劳动）
            buildPracticeSection(doc, vo);

            // 5. 三、个人增值评价（含 4 列合并《个人增值评价明细表》及 3 类详情框）
            buildValueAddedSection(doc, vo);

            // 6. 四、课程考核成绩评定总表（已评分或封存状态且存在评分记录时追加独立汇总页）
            if (vo.getGrade() != null && vo.getSubmitStatus() != null && vo.getSubmitStatus() >= 3) {
                buildGradeSummaryPage(doc, vo.getGrade());
            }

            doc.write(out);
            return out.toByteArray();
        }
    }

    private void configureA4PageLayout(XWPFDocument doc) {
        CTBody body = doc.getDocument().getBody();
        CTSectPr sectPr = body.isSetSectPr() ? body.getSectPr() : body.addNewSectPr();
        CTPageSz pgSz = sectPr.isSetPgSz() ? sectPr.getPgSz() : sectPr.addNewPgSz();
        pgSz.setW(BigInteger.valueOf(11906)); // 210mm
        pgSz.setH(BigInteger.valueOf(16838)); // 297mm

        CTPageMar mar = sectPr.isSetPgMar() ? sectPr.getPgMar() : sectPr.addNewPgMar();
        mar.setTop(BigInteger.valueOf(1440));
        mar.setBottom(BigInteger.valueOf(1440));
        mar.setLeft(BigInteger.valueOf(1680));
        mar.setRight(BigInteger.valueOf(1680));
    }

    // =========================================================================
    // 1. 封面页
    // =========================================================================

    private void buildCoverPage(XWPFDocument doc, HandbookDetailVO vo) {
        addBlankLines(doc, 2);

        XWPFParagraph schoolP = doc.createParagraph();
        schoolP.setAlignment(ParagraphAlignment.CENTER);
        setParagraphZeroSpacing(schoolP, 360);
        addStyledRun(schoolP, "山东政法学院", FONT_HEITI, 26, true, false);

        addBlankLines(doc, 1);

        XWPFParagraph mainTitleP = doc.createParagraph();
        mainTitleP.setAlignment(ParagraphAlignment.CENTER);
        setParagraphZeroSpacing(mainTitleP, 360);
        addStyledRun(mainTitleP, "劳动修养评价手册", FONT_HEITI, 28, true, false);

        addBlankLines(doc, 1);

        String[] years = parseAcademicYears(vo.getAcademicYear());
        String termText = StringUtils.hasText(vo.getSemesterTermText()) ? vo.getSemesterTermText() : "一";

        XWPFParagraph semP = doc.createParagraph();
        semP.setAlignment(ParagraphAlignment.CENTER);
        setParagraphZeroSpacing(semP, 360);
        addStyledRun(semP, "  " + years[0] + "  ", FONT_SONGTI, 16, false, true);
        addStyledRun(semP, " 至 ", FONT_SONGTI, 16, false, false);
        addStyledRun(semP, "  " + years[1] + "  ", FONT_SONGTI, 16, false, true);
        addStyledRun(semP, " 学年第 ", FONT_SONGTI, 16, false, false);
        addStyledRun(semP, " " + termText + " ", FONT_SONGTI, 16, false, true);
        addStyledRun(semP, " 学期", FONT_SONGTI, 16, false, false);

        addBlankLines(doc, 5);

        String majorClass = buildMajorClassLabel(vo.getMajorName(), vo.getClassName());
        addCoverInfoLine(doc, "学    院：", safeText(vo.getDeptName()));
        addCoverInfoLine(doc, "专业班级：", majorClass);
        addCoverInfoLine(doc, "姓    名：", safeText(vo.getRealName()));
        addCoverInfoLine(doc, "学    号：", safeText(vo.getUsername()));

        addPageBreak(doc);
    }

    private void addCoverInfoLine(XWPFDocument doc, String label, String value) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.LEFT);
        setParagraphSpacing(p, 120, 120, 360);
        CTPPr pPr = getOrCreatePPr(p);
        CTInd ind = pPr.isSetInd() ? pPr.getInd() : pPr.addNewInd();
        ind.setLeft(BigInteger.valueOf(1500));

        addStyledRun(p, label, FONT_SONGTI, 16, true, false);
        String paddedVal = "  " + (StringUtils.hasText(value) ? value : "待补充") + "  ";
        addStyledRun(p, paddedVal, FONT_SONGTI, 16, false, true);
    }

    // =========================================================================
    // 2. 手册使用说明页
    // =========================================================================

    private void buildUsageGuidePage(XWPFDocument doc) {
        addSectionHeading(doc, "手册使用说明", 18);
        addBlankLines(doc, 1);

        List<String> guideItems = List.of(
                "1.《山东政法学院劳动修养评价手册》是学生在校期间参加劳动教育课程学习、开展劳动实践活动及积累个人成长成果的重要过程性考核档案，由理论学习评价、劳动实践评价、个人增值评价三部分构成。",
                "2.理论学习评价主要考核学生在“智慧树”等指定平台完成劳动教育线上理论课程视频学习的情况及个人学习心得感悟，须附包含学生本人姓名与学号信息的学习进度截图，心得感悟纯文字不少于200字。",
                "3.劳动实践评价分为日常劳动、服务劳动与专业劳动三大类别。日常劳动涵盖校园环境整理、宿舍内务建设、生活技能锻炼等；服务劳动涵盖校内外公益志愿服务、社区普法宣讲、图书整理等；专业劳动结合法学及相关学科实务实习、法律援助、模拟实训等专业实践开展。",
                "4.日常劳动与服务劳动每学期各精选记录一次，分别提交不少于200字的文字阐述与1至5张现场实拍佐证照片；专业劳动以“我的实习故事”形式撰写，须自拟题目，正文纯文字不少于1500字，严格使用规范中文全角标点符号，并附1至5张实习实拍照片。",
                "5.个人增值评价涵盖荣誉奖项类、资格证书类、作品论文类三大模块，三类申报条目总和上限为10项，每项须如实填写文字说明并附清晰证明扫描件或官方截图。",
                "6.本课程考核总分为100分，成绩由三部分按权重合成：理论学习评价30分，劳动实践评价50分（其中日常劳动10分、服务劳动10分、专业劳动30分），个人增值评价20分。"
        );
        for (String line : guideItems) {
            addStandardBodyParagraph(doc, line);
        }
        addPageBreak(doc);
    }

    // =========================================================================
    // 3. 一、理论学习评价
    // =========================================================================

    private void buildTheorySection(XWPFDocument doc, HandbookDetailVO vo) {
        addSectionHeading(doc, "一、理论学习评价", 18);

        XWPFTable table = createFramedTable(doc, 2, 1);
        setSingleColWidth(table, TABLE_WIDTH_TWIPS);

        // 单元格 1：完成情况 + 进度截图
        XWPFTableCell c1 = table.getRow(0).getCell(0);
        clearInitialEmptyParagraph(c1);
        addBoxSubHeading(c1, "（一）理论学习完成情况");

        XWPFParagraph checkP = c1.addParagraph();
        setStandardBodyParagraphStyle(checkP);
        addStyledRun(checkP, "本人 ", FONT_SONGTI, 12, false, false);
        if (Integer.valueOf(1).equals(vo.getTheoryFinished())) {
            addStyledRun(checkP, " 已√ ", FONT_SONGTI, 12, true, true);
            addStyledRun(checkP, " / 未 ", FONT_SONGTI, 12, false, false);
        } else {
            addStyledRun(checkP, " 已 / ", FONT_SONGTI, 12, false, false);
            addStyledRun(checkP, " 未√ ", FONT_SONGTI, 12, true, true);
        }
        addStyledRun(checkP, "学习完成“智慧树”劳动教育视频。", FONT_SONGTI, 12, false, false);

        addStandardBodyParagraph(c1, "本人学习进度截图：");
        if (StringUtils.hasText(vo.getTheoryScreenshotUrl())) {
            embedCenteredImage(c1, vo.getTheoryScreenshotUrl(), 12.2, "智慧树学习进度截图");
        } else {
            addCenteredMutedNote(c1, "（暂未上传学习进度截图）");
        }

        // 单元格 2：理论学习心得感悟
        XWPFTableCell c2 = table.getRow(1).getCell(0);
        clearInitialEmptyParagraph(c2);
        addBoxSubHeading(c2, "（二）理论学习心得感悟");
        addMultiParagraphBody(c2, vo.getTheoryEssay());

        addPageBreak(doc);
    }

    // =========================================================================
    // 4. 二、劳动实践评价
    // =========================================================================

    private void buildPracticeSection(XWPFDocument doc, HandbookDetailVO vo) {
        addSectionHeading(doc, "二、劳动实践评价", 18);

        // （一）日常劳动
        addSectionHeading(doc, "（一）日常劳动", 16);
        XWPFTable dailyTbl = createFramedTable(doc, 2, 1);
        setSingleColWidth(dailyTbl, TABLE_WIDTH_TWIPS);

        XWPFTableCell dTextCell = dailyTbl.getRow(0).getCell(0);
        clearInitialEmptyParagraph(dTextCell);
        addBoxSubHeading(dTextCell, "1.日常劳动文字阐述");
        if (StringUtils.hasText(vo.getDailyTitle())) {
            addStoryTitleParagraph(dTextCell, vo.getDailyTitle());
        }
        addMultiParagraphBody(dTextCell, vo.getDailyEssay());

        XWPFTableCell dImgCell = dailyTbl.getRow(1).getCell(0);
        clearInitialEmptyParagraph(dImgCell);
        addBoxSubHeading(dImgCell, "2.日常劳动佐证照片");
        embedPhotoGrid(dImgCell, vo.getDailyImages());

        addBlankLines(doc, 1);

        // （二）服务劳动
        addSectionHeading(doc, "（二）服务劳动", 16);
        XWPFTable serviceTbl = createFramedTable(doc, 2, 1);
        setSingleColWidth(serviceTbl, TABLE_WIDTH_TWIPS);

        XWPFTableCell sTextCell = serviceTbl.getRow(0).getCell(0);
        clearInitialEmptyParagraph(sTextCell);
        addBoxSubHeading(sTextCell, "1.服务劳动文字阐述");
        if (StringUtils.hasText(vo.getServiceTitle())) {
            addStoryTitleParagraph(sTextCell, vo.getServiceTitle());
        }
        addMultiParagraphBody(sTextCell, vo.getServiceEssay());

        XWPFTableCell sImgCell = serviceTbl.getRow(1).getCell(0);
        clearInitialEmptyParagraph(sImgCell);
        addBoxSubHeading(sImgCell, "2.服务劳动佐证照片");
        embedPhotoGrid(sImgCell, vo.getServiceImages());

        addPageBreak(doc);

        // （三）专业劳动——我的实习故事
        addSectionHeading(doc, "（三）专业劳动", 16);
        XWPFTable proTbl = createFramedTable(doc, 1, 1);
        setSingleColWidth(proTbl, TABLE_WIDTH_TWIPS);
        XWPFTableCell proCell = proTbl.getRow(0).getCell(0);
        clearInitialEmptyParagraph(proCell);
        addBoxSubHeading(proCell, "1.专业劳动——我的实习故事");

        // 专业劳动自拟题目：强制黑体、四号(14pt)、加粗、居中、纯黑
        if (StringUtils.hasText(vo.getProStoryTitle())) {
            addStoryTitleParagraph(proCell, vo.getProStoryTitle());
        }

        // 正文与按段落锚点穿插的实拍照片
        List<String> storyParagraphs = splitNonBlankParagraphs(vo.getProStoryEssay());
        List<ProImageAnchorDTO> proImages = vo.getProImages() != null ? vo.getProImages() : Collections.emptyList();

        Map<Integer, List<ProImageAnchorDTO>> anchoredMap = new HashMap<>();
        List<ProImageAnchorDTO> tailImages = new ArrayList<>();
        for (ProImageAnchorDTO img : proImages) {
            int anchor = img.getAfterParagraph() != null ? img.getAfterParagraph() : 0;
            if (anchor >= 1 && anchor <= storyParagraphs.size()) {
                anchoredMap.computeIfAbsent(anchor, k -> new ArrayList<>()).add(img);
            } else {
                tailImages.add(img);
            }
        }

        if (storyParagraphs.isEmpty()) {
            addStandardBodyParagraph(proCell, "（暂未填写专业劳动实习故事正文）");
        } else {
            for (int idx = 0; idx < storyParagraphs.size(); idx++) {
                addStandardBodyParagraph(proCell, storyParagraphs.get(idx));
                List<ProImageAnchorDTO> hereImgs = anchoredMap.get(idx + 1);
                if (hereImgs != null) {
                    for (ProImageAnchorDTO img : hereImgs) {
                        embedCenteredImage(proCell, img.getUrl(), 11.2, img.getCaption());
                    }
                }
            }
        }
        if (!tailImages.isEmpty()) {
            List<String> tailUrls = tailImages.stream().map(ProImageAnchorDTO::getUrl).toList();
            embedPhotoGrid(proCell, tailUrls);
        }

        addPageBreak(doc);
    }

    // =========================================================================
    // 5. 三、个人增值评价（明细表 + 3大类带框详情）
    // =========================================================================

    private void buildValueAddedSection(XWPFDocument doc, HandbookDetailVO vo) {
        addSectionHeading(doc, "三、个人增值评价", 18);

        List<ValueAddedItemDTO> items = vo.getValueAddedItems() != null
                ? vo.getValueAddedItems() : Collections.emptyList();
        List<ValueAddedItemDTO> honorItems = items.stream().filter(i -> "HONOR".equals(i.getCategory())).toList();
        List<ValueAddedItemDTO> certItems = items.stream().filter(i -> "CERT".equals(i.getCategory())).toList();
        List<ValueAddedItemDTO> workItems = items.stream().filter(i -> "WORK".equals(i.getCategory())).toList();
        int totalCount = honorItems.size() + certItems.size() + workItems.size();

        // 严格还原 6行×4列《个人增值评价明细表》
        XWPFTable summaryTbl = createFramedTable(doc, 6, 4);
        int[] colWidths = {2800, 1800, 1800, 2140};

        // Row 0：横向合并 4 列居中标题
        mergeCellsHorizontally(summaryTbl.getRow(0), 0, 3);
        setCellCenteredText(summaryTbl.getRow(0).getCell(0), "个人增值评价明细表", FONT_HEITI, 12, true, TABLE_WIDTH_TWIPS);

        // Row 1：表头
        String[] headers = {"个人增值评价模块", "数量", "总计", "备注"};
        for (int c = 0; c < 4; c++) {
            setCellCenteredText(summaryTbl.getRow(1).getCell(c), headers[c], FONT_SONGTI, 12, true, colWidths[c]);
        }

        // Row 2~4：荣誉奖项、资格证书、作品论文，第 3 列纵向合并居中显示总计
        setCellCenteredText(summaryTbl.getRow(2).getCell(0), "荣誉奖项类", FONT_SONGTI, 12, false, colWidths[0]);
        setCellCenteredText(summaryTbl.getRow(2).getCell(1), "（ " + honorItems.size() + " ）项", FONT_SONGTI, 12, false, colWidths[1]);
        setCellCenteredText(summaryTbl.getRow(2).getCell(2), "（ " + totalCount + " ）项", FONT_SONGTI, 12, true, colWidths[2]);
        setCellCenteredText(summaryTbl.getRow(2).getCell(3), "", FONT_SONGTI, 12, false, colWidths[3]);

        setCellCenteredText(summaryTbl.getRow(3).getCell(0), "资格证书类", FONT_SONGTI, 12, false, colWidths[0]);
        setCellCenteredText(summaryTbl.getRow(3).getCell(1), "（ " + certItems.size() + " ）项", FONT_SONGTI, 12, false, colWidths[1]);
        setCellCenteredText(summaryTbl.getRow(3).getCell(2), "", FONT_SONGTI, 12, false, colWidths[2]);
        setCellCenteredText(summaryTbl.getRow(3).getCell(3), "", FONT_SONGTI, 12, false, colWidths[3]);

        setCellCenteredText(summaryTbl.getRow(4).getCell(0), "作品论文类", FONT_SONGTI, 12, false, colWidths[0]);
        setCellCenteredText(summaryTbl.getRow(4).getCell(1), "（ " + workItems.size() + " ）项", FONT_SONGTI, 12, false, colWidths[1]);
        setCellCenteredText(summaryTbl.getRow(4).getCell(2), "", FONT_SONGTI, 12, false, colWidths[2]);
        setCellCenteredText(summaryTbl.getRow(4).getCell(3), "", FONT_SONGTI, 12, false, colWidths[3]);

        mergeCellsVertically(summaryTbl, 2, 2, 4);

        // Row 5：4列横向合并注脚说明
        mergeCellsHorizontally(summaryTbl.getRow(5), 0, 3);
        XWPFTableCell noteCell = summaryTbl.getRow(5).getCell(0);
        clearInitialEmptyParagraph(noteCell);
        setCellWidthAndPadding(noteCell, TABLE_WIDTH_TWIPS);
        XWPFParagraph noteP = noteCell.addParagraph();
        noteP.setAlignment(ParagraphAlignment.LEFT);
        setParagraphZeroSpacing(noteP, 360);
        addStyledRun(noteP,
                "注：1.个人增值评价定量得分，分为荣誉奖项类、资格证书类、作品论文类，三类相加数量总和上限为 10 项，得分上限为 20 分。",
                FONT_SONGTI, 10, false, false);

        addBlankLines(doc, 1);

        // 3 个分类带框详情（含文字与证明扫描件）
        buildValueAddedCategoryBox(doc, "1.荣誉奖项类", honorItems);
        addBlankLines(doc, 1);
        buildValueAddedCategoryBox(doc, "2.资格证书类", certItems);
        addBlankLines(doc, 1);
        buildValueAddedCategoryBox(doc, "3.作品论文类", workItems);
    }

    private void buildValueAddedCategoryBox(XWPFDocument doc, String boxTitle, List<ValueAddedItemDTO> items) {
        XWPFTable tbl = createFramedTable(doc, 1, 1);
        setSingleColWidth(tbl, TABLE_WIDTH_TWIPS);
        XWPFTableCell cell = tbl.getRow(0).getCell(0);
        clearInitialEmptyParagraph(cell);
        addBoxSubHeading(cell, boxTitle);

        if (items.isEmpty()) {
            addStandardBodyParagraph(cell, "无");
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            ValueAddedItemDTO item = items.get(i);
            String punct = (i == items.size() - 1) ? "。" : "；";
            String remarkPart = StringUtils.hasText(item.getRemark()) ? ("（" + item.getRemark().trim() + "）") : "";
            addStandardBodyParagraph(cell, (i + 1) + "." + safeText(item.getItemTitle()) + remarkPart + punct);
            if (item.getProofImages() != null && !item.getProofImages().isEmpty()) {
                embedPhotoGrid(cell, item.getProofImages());
            }
        }
    }

    // =========================================================================
    // 6. 四、课程考核成绩评定总表（已评分时输出）
    // =========================================================================

    private void buildGradeSummaryPage(XWPFDocument doc, EvalGrade grade) {
        addPageBreak(doc);
        addSectionHeading(doc, "四、课程考核成绩评定总表", 18);

        XWPFTable tbl = createFramedTable(doc, 8, 3);
        int[] widths = {3600, 2200, 2740};
        setCellCenteredText(tbl.getRow(0).getCell(0), "考核模块", FONT_SONGTI, 12, true, widths[0]);
        setCellCenteredText(tbl.getRow(0).getCell(1), "满分权重", FONT_SONGTI, 12, true, widths[1]);
        setCellCenteredText(tbl.getRow(0).getCell(2), "实得分数", FONT_SONGTI, 12, true, widths[2]);

        Object[][] scoreRows = {
                {"一、理论学习评价", "30 分", grade.getScoreTheory()},
                {"二、（一）日常劳动", "10 分", grade.getScoreDaily()},
                {"二、（二）服务劳动", "10 分", grade.getScoreService()},
                {"二、（三）专业劳动（我的实习故事）", "30 分", grade.getScorePro()},
                {"劳动实践评价小计", "50 分", grade.getScorePracticeSum()},
                {"三、个人增值评价", "20 分", grade.getScoreValueAdded()},
                {"课程考核总评成绩", "100 分", grade.getScoreTotal()}
        };
        for (int i = 0; i < scoreRows.length; i++) {
            boolean bold = (i == 4 || i == 6);
            setCellCenteredText(tbl.getRow(i + 1).getCell(0), String.valueOf(scoreRows[i][0]), FONT_SONGTI, 12, bold, widths[0]);
            setCellCenteredText(tbl.getRow(i + 1).getCell(1), String.valueOf(scoreRows[i][1]), FONT_SONGTI, 12, bold, widths[1]);
            setCellCenteredText(tbl.getRow(i + 1).getCell(2), String.valueOf(scoreRows[i][2]) + " 分", FONT_SONGTI, 12, bold, widths[2]);
        }

        if (StringUtils.hasText(grade.getOverallComment())) {
            addBlankLines(doc, 1);
            XWPFTable commentTbl = createFramedTable(doc, 1, 1);
            setSingleColWidth(commentTbl, TABLE_WIDTH_TWIPS);
            XWPFTableCell cc = commentTbl.getRow(0).getCell(0);
            clearInitialEmptyParagraph(cc);
            addBoxSubHeading(cc, "任课教师总评寄语");
            addStandardBodyParagraph(cc, grade.getOverallComment());
        }
    }

    // =========================================================================
    // 排版样式、表格边框、合并单元格与等比图片嵌入工具
    // =========================================================================

    private void addSectionHeading(XWPFDocument doc, String text, int fontSizePt) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        setParagraphSpacing(p, 160, 120, 360);
        addStyledRun(p, text, FONT_HEITI, fontSizePt, true, false);
    }

    private void addBoxSubHeading(XWPFTableCell cell, String text) {
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(ParagraphAlignment.LEFT);
        setParagraphZeroSpacing(p, 360);
        addStyledRun(p, text, FONT_SONGTI, 12, true, false);
    }

    /**
     * 专业劳动自拟题目及板块小标题：黑体、四号(14pt)、加粗、纯黑、居中
     */
    private void addStoryTitleParagraph(XWPFTableCell cell, String title) {
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        setParagraphSpacing(p, 80, 80, 360);
        addStyledRun(p, title.trim(), FONT_HEITI, 14, true, false);
    }

    private void addMultiParagraphBody(XWPFTableCell cell, String essay) {
        List<String> paras = splitNonBlankParagraphs(essay);
        if (paras.isEmpty()) {
            addStandardBodyParagraph(cell, "（暂未填写）");
            return;
        }
        for (String line : paras) {
            addStandardBodyParagraph(cell, line);
        }
    }

    private void addStandardBodyParagraph(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        setStandardBodyParagraphStyle(p);
        addStyledRun(p, text, FONT_SONGTI, 12, false, false);
    }

    private void addStandardBodyParagraph(XWPFTableCell cell, String text) {
        XWPFParagraph p = cell.addParagraph();
        setStandardBodyParagraphStyle(p);
        addStyledRun(p, text, FONT_SONGTI, 12, false, false);
    }

    /**
     * 锁定正文阐述段落：1.5倍行距(360)、首行缩进2字符(firstLineChars=200 & firstLine=480)、段前0磅、段后0磅
     */
    private void setStandardBodyParagraphStyle(XWPFParagraph p) {
        p.setAlignment(ParagraphAlignment.BOTH);
        setParagraphZeroSpacing(p, 360);
        CTPPr pPr = getOrCreatePPr(p);
        CTInd ind = pPr.isSetInd() ? pPr.getInd() : pPr.addNewInd();
        ind.setFirstLineChars(BigInteger.valueOf(200));
        ind.setFirstLine(BigInteger.valueOf(480));
    }

    private void setParagraphZeroSpacing(XWPFParagraph p, int lineSpacingTwips) {
        setParagraphSpacing(p, 0, 0, lineSpacingTwips);
    }

    private void setParagraphSpacing(XWPFParagraph p, int beforeTwips, int afterTwips, int lineTwips) {
        p.setSpacingBefore(beforeTwips);
        p.setSpacingAfter(afterTwips);
        CTPPr pPr = getOrCreatePPr(p);
        CTSpacing sp = pPr.isSetSpacing() ? pPr.getSpacing() : pPr.addNewSpacing();
        sp.setBefore(BigInteger.valueOf(beforeTwips));
        sp.setAfter(BigInteger.valueOf(afterTwips));
        sp.setLine(BigInteger.valueOf(lineTwips));
        sp.setLineRule(STLineSpacingRule.AUTO);
    }

    private XWPFRun addStyledRun(
            XWPFParagraph p, String text, String fontFamily, int fontSizePt, boolean bold, boolean underline) {
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setFontFamily(fontFamily);
        run.setFontSize(fontSizePt);
        run.setBold(bold);
        run.setColor(COLOR_BLACK);
        if (underline) {
            run.setUnderline(UnderlinePatterns.SINGLE);
        }
        CTRPr rPr = run.getCTR().isSetRPr() ? run.getCTR().getRPr() : run.getCTR().addNewRPr();
        CTFonts fonts = rPr.sizeOfRFontsArray() > 0 ? rPr.getRFontsArray(0) : rPr.addNewRFonts();
        fonts.setEastAsia(fontFamily);
        fonts.setAscii(fontFamily);
        fonts.setHAnsi(fontFamily);
        fonts.setCs(fontFamily);
        return run;
    }

    private void embedPhotoGrid(XWPFTableCell containerCell, List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            addCenteredMutedNote(containerCell, "（暂未上传佐证照片）");
            return;
        }
        if (imageUrls.size() == 1) {
            embedCenteredImage(containerCell, imageUrls.get(0), 11.8, null);
            return;
        }

        // 2~5 张照片采用每行 2 张流式双列居中排版，避免表格跨页溢裂与拉伸变形
        for (int i = 0; i < imageUrls.size(); i += 2) {
            XWPFParagraph p = containerCell.addParagraph();
            p.setAlignment(ParagraphAlignment.CENTER);
            setParagraphSpacing(p, 60, 60, 240);

            addPictureIntoRun(p.createRun(), imageUrls.get(i), 6.6);
            if (i + 1 < imageUrls.size()) {
                XWPFRun spacer = p.createRun();
                spacer.setText("   ");
                addPictureIntoRun(p.createRun(), imageUrls.get(i + 1), 6.6);
            }
        }
    }

    private void embedCenteredImage(XWPFTableCell containerCell, String url, double maxWidthCm, String caption) {
        XWPFParagraph p = containerCell.addParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        setParagraphSpacing(p, 80, 40, 240);
        boolean ok = addPictureIntoRun(p.createRun(), url, maxWidthCm);
        if (ok && StringUtils.hasText(caption)) {
            XWPFParagraph capP = containerCell.addParagraph();
            capP.setAlignment(ParagraphAlignment.CENTER);
            setParagraphZeroSpacing(capP, 280);
            addStyledRun(capP, caption.trim(), FONT_SONGTI, 10, false, false);
        }
    }

    private boolean addPictureIntoRun(XWPFRun run, String imageUrl, double maxWidthCm) {
        byte[] imgBytes = loadImageBytes(imageUrl);
        if (imgBytes == null || imgBytes.length == 0) {
            addStyledRun(run.getParagraph(), "[照片链接无法读取：" + imageUrl + "]", FONT_SONGTI, 10, false, false);
            return false;
        }

        int picType = detectPictureType(imgBytes, imageUrl);
        double aspectRatio = 0.75; // 默认 4:3
        try {
            BufferedImage bi = ImageIO.read(new ByteArrayInputStream(imgBytes));
            if (bi != null && bi.getWidth() > 0 && bi.getHeight() > 0) {
                aspectRatio = (double) bi.getHeight() / (double) bi.getWidth();
            }
        } catch (Exception ignored) {
        }

        double maxHeightCm = 11.5;
        double targetW = maxWidthCm;
        double targetH = targetW * aspectRatio;
        if (targetH > maxHeightCm) {
            targetH = maxHeightCm;
            targetW = targetH / aspectRatio;
        }

        int emuW = (int) Math.round(targetW * Units.EMU_PER_CENTIMETER);
        int emuH = (int) Math.round(targetH * Units.EMU_PER_CENTIMETER);

        try (InputStream in = new ByteArrayInputStream(imgBytes)) {
            run.addPicture(in, picType, "photo." + (picType == XWPFDocument.PICTURE_TYPE_PNG ? "png" : "jpg"), emuW, emuH);
            return true;
        } catch (Exception e) {
            log.warn("Failed to embed image '{}' into docx: {}", imageUrl, e.getMessage());
            return false;
        }
    }

    private byte[] loadImageBytes(String imageUrl) {
        if (!StringUtils.hasText(imageUrl)) return null;
        String objKey = minioFileService.resolveObjectKey(null, imageUrl);
        if (StringUtils.hasText(objKey)) {
            try (InputStream in = minioFileService.readObjectStream(objKey)) {
                return in.readAllBytes();
            } catch (Exception ex) {
                log.debug("MinIO direct read failed for {}, trying HTTP fallback: {}", objKey, ex.getMessage());
            }
        }
        if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
            try {
                HttpURLConnection conn = (HttpURLConnection) URI.create(imageUrl).toURL().openConnection();
                conn.setConnectTimeout(2500);
                conn.setReadTimeout(3500);
                conn.setRequestMethod("GET");
                if (conn.getResponseCode() == 200) {
                    try (InputStream in = conn.getInputStream()) {
                        return in.readAllBytes();
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private int detectPictureType(byte[] bytes, String url) {
        if (bytes.length >= 4
                && (bytes[0] & 0xFF) == 0x89
                && (bytes[1] & 0xFF) == 0x50
                && (bytes[2] & 0xFF) == 0x4E
                && (bytes[3] & 0xFF) == 0x47) {
            return XWPFDocument.PICTURE_TYPE_PNG;
        }
        if (url != null && url.toLowerCase().contains(".png")) {
            return XWPFDocument.PICTURE_TYPE_PNG;
        }
        return XWPFDocument.PICTURE_TYPE_JPEG;
    }

    private XWPFTable createFramedTable(XWPFDocument doc, int rows, int cols) {
        XWPFTable table = doc.createTable(rows, cols);
        table.setTableAlignment(TableRowAlign.CENTER);
        CTTblPr tblPr = table.getCTTbl().getTblPr();
        if (tblPr == null) tblPr = table.getCTTbl().addNewTblPr();

        CTTblWidth tblW = tblPr.isSetTblW() ? tblPr.getTblW() : tblPr.addNewTblW();
        tblW.setType(STTblWidth.DXA);
        tblW.setW(BigInteger.valueOf(TABLE_WIDTH_TWIPS));

        CTTblBorders borders = tblPr.isSetTblBorders() ? tblPr.getTblBorders() : tblPr.addNewTblBorders();
        applyThinBlackBorder(borders.isSetTop() ? borders.getTop() : borders.addNewTop());
        applyThinBlackBorder(borders.isSetBottom() ? borders.getBottom() : borders.addNewBottom());
        applyThinBlackBorder(borders.isSetLeft() ? borders.getLeft() : borders.addNewLeft());
        applyThinBlackBorder(borders.isSetRight() ? borders.getRight() : borders.addNewRight());
        applyThinBlackBorder(borders.isSetInsideH() ? borders.getInsideH() : borders.addNewInsideH());
        applyThinBlackBorder(borders.isSetInsideV() ? borders.getInsideV() : borders.addNewInsideV());
        return table;
    }

    private void applyThinBlackBorder(CTBorder border) {
        border.setVal(STBorder.SINGLE);
        border.setSz(BigInteger.valueOf(4)); // 0.5pt
        border.setColor(COLOR_BLACK);
        border.setSpace(BigInteger.ZERO);
    }

    private void setSingleColWidth(XWPFTable table, int widthTwips) {
        for (XWPFTableRow row : table.getRows()) {
            setCellWidthAndPadding(row.getCell(0), widthTwips);
        }
    }

    private void setCellWidthAndPadding(XWPFTableCell cell, int widthTwips) {
        CTTcPr tcPr = cell.getCTTc().isSetTcPr() ? cell.getCTTc().getTcPr() : cell.getCTTc().addNewTcPr();
        CTTblWidth tcW = tcPr.isSetTcW() ? tcPr.getTcW() : tcPr.addNewTcW();
        tcW.setType(STTblWidth.DXA);
        tcW.setW(BigInteger.valueOf(widthTwips));

        CTTcMar mar = tcPr.isSetTcMar() ? tcPr.getTcMar() : tcPr.addNewTcMar();
        setMarginDxa(mar.isSetTop() ? mar.getTop() : mar.addNewTop(), 120);
        setMarginDxa(mar.isSetBottom() ? mar.getBottom() : mar.addNewBottom(), 120);
        setMarginDxa(mar.isSetLeft() ? mar.getLeft() : mar.addNewLeft(), 160);
        setMarginDxa(mar.isSetRight() ? mar.getRight() : mar.addNewRight(), 160);
    }

    private void setMarginDxa(CTTblWidth w, int twips) {
        w.setType(STTblWidth.DXA);
        w.setW(BigInteger.valueOf(twips));
    }

    private void setCellCenteredText(
            XWPFTableCell cell, String text, String font, int sizePt, boolean bold, int widthTwips) {
        clearInitialEmptyParagraph(cell);
        setCellWidthAndPadding(cell, widthTwips);
        cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        setParagraphZeroSpacing(p, 280);
        addStyledRun(p, text, font, sizePt, bold, false);
    }

    private void mergeCellsHorizontally(XWPFTableRow row, int fromCol, int toCol) {
        XWPFTableCell firstCell = row.getCell(fromCol);
        CTTcPr tcPr = firstCell.getCTTc().isSetTcPr() ? firstCell.getCTTc().getTcPr() : firstCell.getCTTc().addNewTcPr();
        CTDecimalNumber span = tcPr.isSetGridSpan() ? tcPr.getGridSpan() : tcPr.addNewGridSpan();
        span.setVal(BigInteger.valueOf(toCol - fromCol + 1));
        for (int col = toCol; col > fromCol; col--) {
            row.getCtRow().removeTc(col);
        }
    }

    private void mergeCellsVertically(XWPFTable table, int col, int fromRow, int toRow) {
        for (int r = fromRow; r <= toRow; r++) {
            XWPFTableCell cell = table.getRow(r).getCell(col);
            CTTcPr tcPr = cell.getCTTc().isSetTcPr() ? cell.getCTTc().getTcPr() : cell.getCTTc().addNewTcPr();
            CTVMerge vMerge = tcPr.isSetVMerge() ? tcPr.getVMerge() : tcPr.addNewVMerge();
            vMerge.setVal(r == fromRow ? STMerge.RESTART : STMerge.CONTINUE);
        }
    }

    private void clearInitialEmptyParagraph(XWPFTableCell cell) {
        while (!cell.getParagraphs().isEmpty()) {
            cell.removeParagraph(0);
        }
    }

    private void addCenteredMutedNote(XWPFTableCell cell, String text) {
        XWPFParagraph p = cell.addParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        setParagraphZeroSpacing(p, 300);
        addStyledRun(p, text, FONT_SONGTI, 11, false, false);
    }

    private void addBlankLines(XWPFDocument doc, int count) {
        for (int i = 0; i < count; i++) {
            XWPFParagraph p = doc.createParagraph();
            setParagraphZeroSpacing(p, 240);
        }
    }

    private void addPageBreak(XWPFDocument doc) {
        XWPFParagraph p = doc.createParagraph();
        setParagraphZeroSpacing(p, 240);
        p.createRun().addBreak(BreakType.PAGE);
    }

    private CTPPr getOrCreatePPr(XWPFParagraph p) {
        return p.getCTP().isSetPPr() ? p.getCTP().getPPr() : p.getCTP().addNewPPr();
    }

    private List<String> splitNonBlankParagraphs(String text) {
        if (!StringUtils.hasText(text)) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }

    private String[] parseAcademicYears(String academicYear) {
        if (StringUtils.hasText(academicYear) && academicYear.contains("-")) {
            String[] parts = academicYear.split("-");
            if (parts.length == 2) {
                return new String[]{parts[0].trim(), parts[1].trim()};
            }
        }
        return new String[]{"2026", "2027"};
    }

    private String buildMajorClassLabel(String major, String cls) {
        if (StringUtils.hasText(cls) && StringUtils.hasText(major) && !cls.contains(major)) {
            return major.trim() + " " + cls.trim();
        }
        return StringUtils.hasText(cls) ? cls.trim() : safeText(major);
    }

    private String safeText(String s) {
        return s != null ? s.trim() : "";
    }
}
