<template>
  <div class="handbook-page" v-loading="loading">
    <!-- 顶部齐顶防穿帮悬浮工作台控制舱 -->
    <div class="sticky-toolbar-dock">
      <div class="sticky-toolbar">
      <div class="tb-left">
        <el-select v-model="selectedSemester" style="width: 210px" @change="loadHandbook">
          <el-option
            v-for="s in semesters"
            :key="s.semesterCode"
            :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前)' : ''}`"
            :value="s.semesterCode"
          />
        </el-select>

        <el-tag :type="statusTagType(detail?.submitStatus ?? 0)" effect="dark">
          {{ detail?.submitStatusLabel || '草稿中' }}
        </el-tag>

        <span class="progress-chip">达标进度：<strong>{{ completedSectionCount }} / 4</strong> 模块</span>

        <span v-if="canEdit" class="autosave-hint">
          {{ savingDraft ? '正在保存草稿...' : lastSavedAt ? `已自动保存 ${lastSavedAt}` : '自动保存已开启' }}
        </span>
      </div>

      <div class="tb-right">
        <el-button size="small" plain @click="guideDrawerVisible = true">参考范例</el-button>
        <el-button
          v-if="canEdit"
          size="small"
          plain
          type="primary"
          :loading="savingDraft"
          @click="saveDraftNow(false)"
        >
          保存草稿
        </el-button>
        <el-button
          size="small"
          type="success"
          plain
          :loading="exportingDocx"
          @click="handleExportDocx"
        >
          导出 Word 手册
        </el-button>
        <el-button
          v-if="canEdit"
          size="small"
          type="primary"
          :loading="submitting"
          @click="handleOfficialSubmit"
        >
          正式提交批阅
        </el-button>
        <el-button
          v-if="detail?.submitStatus === 1 && isClassActive"
          size="small"
          type="warning"
          :loading="submitting"
          @click="handleWithdraw"
        >
          撤回修改
        </el-button>
      </div>
      </div>
    </div>

    <!-- 特殊状态横幅提醒 -->
    <el-alert
      v-if="!isClassActive"
      type="info"
      show-icon
      :closable="false"
      title="当前班级档案已毕业封存，手册内容锁定为只读查阅，您仍可随时点击上方【导出标准 Word (.docx)】下载个人档案。"
    />
    <el-alert
      v-if="detail?.submitStatus === 2 && detail.returnReason"
      type="error"
      show-icon
      :closable="false"
      :title="`教师已退回修改，退回原因：${detail.returnReason}`"
    />

    <!-- 提交校验未达标引导清单（支持点击直达对应步骤） -->
    <div v-if="violations.length > 0" class="violations-panel">
      <div class="v-head">
        <strong>正式提交前请完善以下 {{ violations.length }} 项规范要求（点击可跳转至对应步骤）：</strong>
        <el-button link size="small" @click="violations = []">收起</el-button>
      </div>
      <div class="v-list">
        <button
          v-for="(v, idx) in violations"
          :key="idx"
          type="button"
          class="v-item"
          @click="activeStep = v.stepIndex"
        >
          <span class="v-sec">[{{ v.section }}]</span>
          <span>{{ v.message }}</span>
          <span class="v-go">前往修复 →</span>
        </button>
      </div>
    </div>

    <!-- #042 进度线填充 + 自绘对勾四步向导栏 -->
    <LucianStepWizardBar v-model="activeStep" :steps="wizardStepsMeta" />

    <!-- ==================== 步骤 1：封面预览与理论学习（30分） ==================== -->
    <section v-show="activeStep === 0" class="step-panel" :class="stepDirClass">
      <!-- 仿真封面预览卡 -->
      <div class="cover-preview-card">
        <div class="cp-badge">山东政法学院</div>
        <div class="cp-title">劳动修养评价手册</div>
        <div class="cp-sem">
          {{ detail?.academicYear || '2026-2027' }} 学年第 {{ detail?.semesterTermText || '一' }} 学期
        </div>
        <div class="cp-fields">
          <span><strong>学院：</strong>{{ detail?.deptName || '—' }}</span>
          <span><strong>专业班级：</strong>{{ detail?.className || '—' }}</span>
          <span><strong>姓名：</strong>{{ detail?.realName || '—' }}</span>
          <span><strong>学号：</strong>{{ detail?.username || '—' }}</span>
        </div>
      </div>

      <div class="module-card">
        <div class="mod-head">
          <h3>一、理论学习评价（权重 30 分）</h3>
          <el-tag :type="theoryWordCount >= 200 ? 'success' : 'warning'" size="small">
            已输入 {{ theoryWordCount }} / 200 字
          </el-tag>
        </div>

        <el-form label-position="top" :disabled="!canEdit">
          <el-form-item label="（一）“智慧树”劳动教育在线课程学习情况" required>
            <el-radio-group v-model="form.theoryFinished">
              <el-radio :value="1" border>已完成</el-radio>
              <el-radio :value="0" border>未完成</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item required>
            <template #label>
              <span>本人学习进度截图（1 张）</span>
              <span class="red-must-tip"> 需包含本人姓名与学号</span>
            </template>
            <SmartImageUploader
              v-model="theoryScreenshotList"
              biz-type="handbook_img"
              :max-count="1"
            />
          </el-form-item>

          <el-form-item label="（二）理论学习心得感悟（不少于 200 字）" required>
            <el-input
              v-model="form.theoryEssay"
              type="textarea"
              :rows="7"
              placeholder="请结合智慧树劳动教育课程学习内容，撰写您的理论感悟与思考（不少于200字）..."
            />
          </el-form-item>
        </el-form>
      </div>
    </section>

    <!-- ==================== 步骤 2：日常劳动（10分）& 服务劳动（10分） ==================== -->
    <section v-show="activeStep === 1" class="step-panel" :class="stepDirClass">
      <!-- 日常劳动 -->
      <div class="module-card">
        <div class="mod-head">
          <div>
            <h3>二、（一）日常劳动（权重 10 分）</h3>
            <span class="mod-sub">涵盖宿舍整理、校园卫生、手工生活技能等；要求 ≥ 200 字 + 1~5 张实拍图</span>
          </div>
          <div class="mod-head-right">
            <el-tag :type="dailyWordCount >= 200 ? 'success' : 'warning'" size="small">
              {{ dailyWordCount }} / 200 字
            </el-tag>
            <el-tag :type="form.dailyImages.length >= 1 && form.dailyImages.length <= 5 ? 'success' : 'warning'" size="small">
              {{ form.dailyImages.length }} / 1~5 图
            </el-tag>
            <el-button v-if="canEdit" size="small" type="primary" plain @click="openImportModal('DAILY')">
              从实践记录导入
            </el-button>
          </div>
        </div>

        <el-form label-position="top" :disabled="!canEdit">
          <el-form-item label="小标题（选填）">
            <el-input v-model="form.dailyTitle" placeholder="例如：指尖编织的温暖与成长" />
          </el-form-item>
          <el-form-item label="1. 日常劳动文字阐述（不少于 200 字）" required>
            <el-input v-model="form.dailyEssay" type="textarea" :rows="6" placeholder="请详细描述本次日常劳动过程与收获..." />
          </el-form-item>
          <el-form-item label="2. 日常劳动佐证照片（1~5 张）" required>
            <SmartImageUploader v-model="form.dailyImages" biz-type="handbook_img" :max-count="5" />
          </el-form-item>
        </el-form>
      </div>

      <!-- 服务劳动 -->
      <div class="module-card">
        <div class="mod-head">
          <div>
            <h3>二、（二）服务劳动（权重 10 分）</h3>
            <span class="mod-sub">涵盖志愿服务、社区普法、校园公益协助等；要求 ≥ 200 字 + 1~5 张实拍图</span>
          </div>
          <div class="mod-head-right">
            <el-tag :type="serviceWordCount >= 200 ? 'success' : 'warning'" size="small">
              {{ serviceWordCount }} / 200 字
            </el-tag>
            <el-tag :type="form.serviceImages.length >= 1 && form.serviceImages.length <= 5 ? 'success' : 'warning'" size="small">
              {{ form.serviceImages.length }} / 1~5 图
            </el-tag>
            <el-button v-if="canEdit" size="small" type="primary" plain @click="openImportModal('SERVICE')">
              从实践记录导入
            </el-button>
          </div>
        </div>

        <el-form label-position="top" :disabled="!canEdit">
          <el-form-item label="小标题（选填）">
            <el-input v-model="form.serviceTitle" placeholder="例如：法治精神润人心" />
          </el-form-item>
          <el-form-item label="1. 服务劳动文字阐述（不少于 200 字）" required>
            <el-input v-model="form.serviceEssay" type="textarea" :rows="6" placeholder="请详细描述本次服务劳动志愿经历与感悟..." />
          </el-form-item>
          <el-form-item label="2. 服务劳动佐证照片（1~5 张）" required>
            <SmartImageUploader v-model="form.serviceImages" biz-type="handbook_img" :max-count="5" />
          </el-form-item>
        </el-form>
      </div>
    </section>

    <!-- ==================== 步骤 3：专业劳动——我的实习故事（30分） ==================== -->
    <section v-show="activeStep === 2" class="step-panel" :class="stepDirClass">
      <div class="module-card">
        <div class="mod-head">
          <div>
            <h3>二、（三）专业劳动——我的实习故事（权重 30 分）</h3>
            <span class="mod-sub">正文不少于 1500 字，使用规范中文全角标点，配 1~5 张现场照片</span>
          </div>
          <div class="mod-head-right">
            <el-tag :type="proWordCount >= 1500 ? 'success' : 'warning'" size="small">
              {{ proWordCount }} / 1500 字
            </el-tag>
            <el-button v-if="canEdit" size="small" type="primary" plain @click="openImportModal('PRO')">
              从实践记录导入
            </el-button>
          </div>
        </div>

        <el-form label-position="top" :disabled="!canEdit">
          <el-form-item label="实习故事题目" required>
            <el-input v-model="form.proStoryTitle" placeholder="例如：卷宗里的民生温度——我在法律援助中心的实习故事" />
          </el-form-item>

          <el-form-item required>
            <template #label>
              <div class="pro-essay-label">
                <span>实习故事正文（按回车分段）</span>
                <el-button
                  v-if="canEdit"
                  size="small"
                  type="warning"
                  plain
                  :loading="normalizing"
                  @click="handleNormalizePunctuation"
                >
                  规范为中文全角标点
                </el-button>
              </div>
            </template>

            <el-alert
              v-if="hasHalfWidthPunctWarning"
              type="warning"
              show-icon
              :closable="false"
              style="margin-bottom: 10px"
              title="检测到正文中可能包含英文半角引号或半角标点，建议点击右上方【一键转为中文全角标点】自动规范修复（不会误改小数点如 1.5）。"
            />

            <el-input
              v-model="form.proStoryEssay"
              type="textarea"
              :rows="12"
              placeholder="请分段讲述您的专业劳动与实习故事（不少于 1500 纯文字）..."
            />
          </el-form-item>

          <el-form-item label="实习实拍照片（1~5 张，可指定穿插段落位置）" required>
            <SmartImageUploader v-model="proImageUrlList" biz-type="handbook_img" :max-count="5" />

            <div v-if="form.proImages.length > 0" class="anchor-list">
              <div v-for="(imgObj, idx) in form.proImages" :key="imgObj.url" class="anchor-row">
                <img :src="imgObj.url" alt="实习照" class="anchor-thumb" />
                <div class="anchor-controls">
                  <span class="anchor-idx">图 {{ idx + 1 }}</span>
                  <el-select v-model="imgObj.afterParagraph" size="small" style="width: 175px">
                    <el-option :value="0" label="置于实习故事文末" />
                    <el-option
                      v-for="pNo in proParagraphCount"
                      :key="pNo"
                      :value="pNo"
                      :label="`穿插在正文第 ${pNo} 段后`"
                    />
                  </el-select>
                  <el-input
                    v-model="imgObj.caption"
                    size="small"
                    placeholder="可选图片说明（如：庭审旁听现场）"
                    style="flex: 1; min-width: 150px"
                  />
                </div>
              </div>
            </div>
          </el-form-item>
        </el-form>
      </div>
    </section>

    <!-- ==================== 步骤 4：个人增值评价（20分）& 成绩总评 ==================== -->
    <section v-show="activeStep === 3" class="step-panel" :class="stepDirClass">
      <div class="module-card">
        <div class="mod-head">
          <div>
            <h3>三、个人增值评价（权重 20 分，三类合计上限 10 项）</h3>
            <span class="mod-sub">系统自动实时汇总《个人增值评价明细表》，每新增 1 项须附 1~3 张证明扫描件/截图</span>
          </div>
          <el-tag :type="form.valueAddedItems.length >= 10 ? 'danger' : 'primary'" effect="dark">
            已申报总计：{{ form.valueAddedItems.length }} / 10 项
          </el-tag>
        </div>

        <!-- 实时还原《个人增值评价明细表》 -->
        <table class="va-summary-table">
          <thead>
            <tr>
              <th colspan="4">个人增值评价明细表（实时自动汇总）</th>
            </tr>
            <tr>
              <th>个人增值评价模块</th>
              <th>数量</th>
              <th>总计</th>
              <th>说明</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>荣誉奖项类</td>
              <td>（ {{ vaCountByCat('HONOR') }} ）项</td>
              <td rowspan="3" class="va-total-cell">（ {{ form.valueAddedItems.length }} ）项</td>
              <td>校级及以上奖学金、竞赛获奖、荣誉称号等</td>
            </tr>
            <tr>
              <td>资格证书类</td>
              <td>（ {{ vaCountByCat('CERT') }} ）项</td>
              <td>四六级、计算机、普通话、教资、驾驶证等</td>
            </tr>
            <tr>
              <td>作品论文类</td>
              <td>（ {{ vaCountByCat('WORK') }} ）项</td>
              <td>发表论文、调研报告、官微/媒体发表作品等</td>
            </tr>
          </tbody>
        </table>

        <!-- 三大类动态卡片编辑器 -->
        <div v-for="cat in vaCategories" :key="cat.key" class="va-cat-section">
          <div class="va-cat-head">
            <h4>{{ cat.title }}（已填 {{ vaCountByCat(cat.key) }} 项）</h4>
            <el-button
              v-if="canEdit"
              size="small"
              type="primary"
              plain
              :disabled="form.valueAddedItems.length >= 10"
              @click="addValueAddedItem(cat.key)"
            >
              {{ form.valueAddedItems.length >= 10 ? '已达 10 项上限' : `+ 新增${cat.shortName}` }}
            </el-button>
          </div>

          <div v-if="itemsByCat(cat.key).length === 0" class="va-empty">
            暂无{{ cat.shortName }}记录（导出 Word 将自动填写“无”）
          </div>

          <div
            v-for="(item, localIdx) in itemsByCat(cat.key)"
            :key="localIdx"
            class="va-item-card"
          >
            <div class="va-item-top">
              <span class="va-seq">{{ cat.shortName }} #{{ localIdx + 1 }}</span>
              <el-button
                v-if="canEdit"
                link
                type="danger"
                size="small"
                @click="removeValueAddedItem(item)"
              >
                删除此项
              </el-button>
            </div>
            <div class="va-item-fields">
              <el-input
                v-model="item.itemTitle"
                :disabled="!canEdit"
                :placeholder="cat.placeholder"
              />
              <el-input
                v-model="item.remark"
                :disabled="!canEdit"
                placeholder="备注（可选，如：校级/国家级）"
                style="max-width: 220px"
              />
            </div>
            <div class="va-proof-wrap">
              <div class="proof-lbl">证明扫描件 / 官方截图（须上传 1~3 张）：</div>
              <SmartImageUploader
                v-model="item.proofImages"
                biz-type="handbook_img"
                :max-count="3"
              />
            </div>
          </div>
        </div>
      </div>

      <!-- 四、学生成绩总评看板（只读） -->
      <div class="module-card">
        <div class="mod-head">
          <h3>四、课程考核成绩总评看板（满分 100 分）</h3>
          <el-tag :type="detail?.grade ? 'success' : 'info'">
            {{ detail?.grade ? `已评定总分：${detail.grade.scoreTotal} 分` : '待教师评阅' }}
          </el-tag>
        </div>

        <div class="grade-grid">
          <div class="g-box">
            <div class="g-lbl">理论学习 (30分)</div>
            <div class="g-val">{{ detail?.grade ? detail.grade.scoreTheory : '—' }}</div>
          </div>
          <div class="g-box">
            <div class="g-lbl">日常劳动 (10分)</div>
            <div class="g-val">{{ detail?.grade ? detail.grade.scoreDaily : '—' }}</div>
          </div>
          <div class="g-box">
            <div class="g-lbl">服务劳动 (10分)</div>
            <div class="g-val">{{ detail?.grade ? detail.grade.scoreService : '—' }}</div>
          </div>
          <div class="g-box">
            <div class="g-lbl">专业劳动 (30分)</div>
            <div class="g-val">{{ detail?.grade ? detail.grade.scorePro : '—' }}</div>
          </div>
          <div class="g-box">
            <div class="g-lbl">个人增值 (20分)</div>
            <div class="g-val">{{ detail?.grade ? detail.grade.scoreValueAdded : '—' }}</div>
          </div>
          <div class="g-box total">
            <div class="g-lbl">课程考核总分</div>
            <div class="g-val">{{ detail?.grade ? `${detail.grade.scoreTotal} 分` : '待评分' }}</div>
          </div>
        </div>
        <div v-if="detail?.grade?.overallComment" class="teacher-comment-box">
          <strong>任课教师总评寄语：</strong>{{ detail.grade.overallComment }}
        </div>
      </div>
    </section>

    <!-- 底部上下步切换 -->
    <div class="step-footer-nav">
      <el-button :disabled="activeStep === 0" @click="activeStep--">← 上一步</el-button>
      <el-button v-if="activeStep < 3" type="primary" @click="activeStep++">下一步 →</el-button>
      <el-button v-else-if="canEdit" type="primary" :loading="submitting" @click="handleOfficialSubmit">
        校验并正式提交批阅
      </el-button>
    </div>

    <!-- 右侧独立【山政手册要求与参考范例】抽屉（与输入框物理隔离） -->
    <el-drawer
      v-model="guideDrawerVisible"
      title="山政《劳动修养评价手册》规范与参考范例"
      :size="isMobile ? '95%' : '520px'"
    >
      <div class="guide-drawer-body">
        <el-alert
          type="info"
          :closable="false"
          title="以下范例仅作撰写结构与格式参考，切勿直接复制示例提示语至个人手册。"
          style="margin-bottom: 14px"
        />

        <div class="guide-block">
          <h4>1. Word 导出自动排版规范</h4>
          <p>平台导出 `.docx` 时会自动剥离杂乱格式，强制锁定：正文 <strong>宋体、小四(12pt)、纯黑、1.5倍行距、首行缩进2字符、段前段后0磅</strong>；专业劳动自拟题目锁定 <strong>黑体、四号(14pt)、加粗、居中</strong>。</p>
        </div>

        <div class="guide-block">
          <h4>2. 理论学习评价（30分）参考要点</h4>
          <p>上传清晰显示本人姓名和学号的“智慧树”进度截图，心得体会 ≥ 200 纯文字，结合新时代马克思主义劳动观与法学职业伦理谈个人体悟。</p>
        </div>

        <div class="guide-block">
          <h4>3. 日常劳动（10分）范例参考：手工钩织 / 宿舍整理</h4>
          <p>描述具体劳动过程（如学习毛线钩织、整理宿舍与公共自习区）、遇到的细节难点及完成后的专注与自律成长，附 1~5 张本人出镜或现场实拍图（≥ 200 字）。</p>
        </div>

        <div class="guide-block">
          <h4>4. 服务劳动（10分）范例参考：社区普法志愿服务</h4>
          <p>围绕社区反诈宣讲、图书馆图书整理、法律咨询协助等公益服务，写清筹备过程、服务群众的真实互动与青年担当，附 1~5 张实拍图（≥ 200 字）。</p>
        </div>

        <div class="guide-block">
          <h4>5. 专业劳动——我的实习故事（30分）范例参考</h4>
          <p>结合律所、法院、检察院、法律援助中心或法学实务调研经历，自拟富有温度的题目（如《卷宗里的民生温度》），分阶段叙事 ≥ 1500 纯文字，使用全角中文标点并穿插 1~5 张实拍照片。</p>
        </div>

        <div class="guide-block">
          <h4>6. 个人增值评价（20分）申报示例</h4>
          <p>荣誉奖项（如“鼎山特奖”奖学金、模拟法庭竞赛奖）、资格证书（四六级、普通话、驾驶证、计算机二级）、作品论文（学术论文、校媒普法推文），三类总计上限 10 项。</p>
        </div>
      </div>
    </el-drawer>

    <!-- 从平时实践记录库一键导入弹窗（支持 >5 张照片勾选 1~5 张） -->
    <el-dialog
      v-model="importModalVisible"
      :title="`从平时实践记录库一键载入 — ${importTargetLabel}`"
      :width="isMobile ? '95%' : '660px'"
    >
      <div v-loading="loadingImportLogs" class="import-modal-body">
        <el-empty v-if="candidateLogs.length === 0" :description="`本学期平时记录库中暂无【${importTargetLabel}】记录，请先前往平时记录库新增`" />

        <div v-for="log in candidateLogs" :key="log.id" class="cand-log-card">
          <div class="cand-head">
            <div>
              <strong>{{ log.title }}</strong>
              <span class="cand-meta">{{ log.occurDate }} · 纯文字 {{ log.wordCount }} 字 · {{ log.imageUrls.length }} 张照片</span>
            </div>
            <el-button size="small" type="primary" :loading="importingLogId === log.id" @click="confirmImportLog(log)">
              一键载入手册
            </el-button>
          </div>
          <p class="cand-excerpt">{{ log.content }}</p>

          <!-- 若原日志照片超过 5 张，允许学生自由勾选其中 1~5 张 -->
          <div v-if="log.imageUrls.length > 5" class="pick-img-box">
            <div class="pick-tip">该记录含 {{ log.imageUrls.length }} 张照片，请勾选最多 5 张载入手册（已选 {{ (pickedImageMap[log.id] || []).length }} / 5）：</div>
            <div class="pick-grid">
              <div
                v-for="u in log.imageUrls"
                :key="u"
                class="pick-tile"
                :class="{ selected: (pickedImageMap[log.id] || []).includes(u) }"
                @click="togglePickImage(log.id, u)"
              >
                <img :src="u" alt="候选图" />
                <span class="pick-check">{{ (pickedImageMap[log.id] || []).includes(u) ? '✓' : '' }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { handbookApi, practiceLogApi } from '@/api/sdupslApi'
import SmartImageUploader from '@/components/SmartImageUploader.vue'
import LucianStepWizardBar, { type WizardStepMeta } from '@/components/LucianStepWizardBar.vue'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type {
  HandbookDetail,
  HandbookViolationItem,
  PracticeLogItem,
  ProImageAnchorItem,
  ValueAddedCategory,
  ValueAddedItem
} from '@/types/api'
import { notifySuccess } from '@/utils/http'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const selectedSemester = ref('')
const loading = ref(false)
const savingDraft = ref(false)
const submitting = ref(false)
const exportingDocx = ref(false)
const normalizing = ref(false)
const lastSavedAt = ref('')
const activeStep = ref(0)
const guideDrawerVisible = ref(false)

const detail = ref<HandbookDetail | null>(null)
const violations = ref<HandbookViolationItem[]>([])

let autoSaveTimer: number | null = null
let suppressAutoSave = true

const form = reactive({
  theoryFinished: 1 as number | null,
  theoryScreenshotUrl: '' as string | null,
  theoryEssay: '',
  dailySourceLogId: null as number | null,
  dailyTitle: '',
  dailyEssay: '',
  dailyImages: [] as string[],
  serviceSourceLogId: null as number | null,
  serviceTitle: '',
  serviceEssay: '',
  serviceImages: [] as string[],
  proSourceLogId: null as number | null,
  proStoryTitle: '',
  proStoryEssay: '',
  proImages: [] as ProImageAnchorItem[],
  valueAddedItems: [] as ValueAddedItem[]
})

// 适配 SmartImageUploader 的单图/URL数组代理
const theoryScreenshotList = computed<string[]>({
  get: () => (form.theoryScreenshotUrl ? [form.theoryScreenshotUrl] : []),
  set: (urls) => {
    form.theoryScreenshotUrl = urls[0] || ''
  }
})

const proImageUrlList = computed<string[]>({
  get: () => form.proImages.map((i) => i.url),
  set: (urls) => {
    const map = new Map(form.proImages.map((i) => [i.url, i]))
    form.proImages = urls.map((u) => map.get(u) || { url: u, afterParagraph: 0, caption: '' })
  }
})

// 平时记录一键导入弹窗
const importModalVisible = ref(false)
const importTargetSection = ref<'DAILY' | 'SERVICE' | 'PRO'>('DAILY')
const loadingImportLogs = ref(false)
const importingLogId = ref<number | null>(null)
const candidateLogs = ref<PracticeLogItem[]>([])
const pickedImageMap = reactive<Record<number, string[]>>({})

const semesters = computed(() => authStore.profile?.allSemesters || [])
const isClassActive = computed(() => (detail.value?.classLifecycleStatus ?? 1) === 1)
const canEdit = computed(() => {
  const st = detail.value?.submitStatus ?? 0
  return isClassActive.value && (st === 0 || st === 2)
})

const pureLen = (s?: string | null) => (s || '').replace(/\s+/g, '').length
const theoryWordCount = computed(() => pureLen(form.theoryEssay))
const dailyWordCount = computed(() => pureLen(form.dailyEssay))
const serviceWordCount = computed(() => pureLen(form.serviceEssay))
const proWordCount = computed(() => pureLen(form.proStoryEssay))

const proParagraphCount = computed(() => {
  const lines = (form.proStoryEssay || '')
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean)
  return Math.max(1, lines.length)
})

const hasHalfWidthPunctWarning = computed(() => {
  const t = form.proStoryEssay || ''
  if (!t) return false
  if (/"/.test(t)) return true
  if (/[\u4e00-\u9fa5][,;:?!()]|[,;:?!()][\u4e00-\u9fa5]/.test(t)) return true
  return false
})

const stepReadyFlags = computed(() => [
  (form.theoryFinished === 0 || form.theoryFinished === 1) &&
    Boolean(form.theoryScreenshotUrl) &&
    theoryWordCount.value >= 200,
  dailyWordCount.value >= 200 &&
    form.dailyImages.length >= 1 &&
    form.dailyImages.length <= 5 &&
    serviceWordCount.value >= 200 &&
    form.serviceImages.length >= 1 &&
    form.serviceImages.length <= 5,
  Boolean(form.proStoryTitle.trim()) &&
    proWordCount.value >= 1500 &&
    form.proImages.length >= 1 &&
    form.proImages.length <= 5 &&
    !hasHalfWidthPunctWarning.value,
  form.valueAddedItems.length <= 10 &&
    form.valueAddedItems.every((i) => i.itemTitle.trim() && i.proofImages.length >= 1)
])

const completedSectionCount = computed(() => stepReadyFlags.value.filter(Boolean).length)

const stepItems = [
  { title: '封面与理论学习', weight: '30分' },
  { title: '日常与服务劳动', weight: '20分' },
  { title: '专业劳动实习故事', weight: '30分' },
  { title: '个人增值与成绩总评', weight: '20分' }
]

const stepDirClass = ref<'is-slide-next' | 'is-slide-prev'>('is-slide-next')

watch(activeStep, (nextVal, prevVal) => {
  stepDirClass.value = nextVal >= (prevVal ?? 0) ? 'is-slide-next' : 'is-slide-prev'
})

const wizardStepsMeta = computed<WizardStepMeta[]>(() =>
  stepItems.map((st, idx) => ({
    idx,
    label: st.title,
    weight: st.weight,
    done: Boolean(stepReadyFlags.value[idx])
  }))
)

const vaCategories: Array<{
  key: ValueAddedCategory
  title: string
  shortName: string
  placeholder: string
}> = [
  {
    key: 'HONOR',
    title: '1. 荣誉奖项类',
    shortName: '荣誉奖项',
    placeholder: '如：2025年获山东政法学院“鼎山特奖”二等奖学金'
  },
  {
    key: 'CERT',
    title: '2. 资格证书类',
    shortName: '资格证书',
    placeholder: '如：2025年取得普通话水平测试二级甲等证书 / 英语四级证书'
  },
  {
    key: 'WORK',
    title: '3. 作品论文类',
    shortName: '作品论文',
    placeholder: '如：2026年在“青年山政”发表普法评论文章《民法典与青年修养》'
  }
]

const importTargetLabel = computed(() => {
  if (importTargetSection.value === 'DAILY') return '日常劳动'
  if (importTargetSection.value === 'SERVICE') return '服务劳动'
  return '专业劳动'
})

// 15 秒防抖自动保存草稿监听
watch(
  form,
  () => {
    if (suppressAutoSave || !canEdit.value) return
    if (autoSaveTimer) window.clearTimeout(autoSaveTimer)
    autoSaveTimer = window.setTimeout(() => {
      saveDraftNow(true)
    }, 15000)
  },
  { deep: true }
)

onMounted(async () => {
  selectedSemester.value =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await loadHandbook()
})

onBeforeUnmount(() => {
  if (autoSaveTimer) window.clearTimeout(autoSaveTimer)
})

async function loadHandbook() {
  loading.value = true
  violations.value = []
  try {
    const data = await handbookApi.getMyHandbook(selectedSemester.value)
    hydrateForm(data)
  } finally {
    loading.value = false
  }
}

function hydrateForm(data: HandbookDetail) {
  suppressAutoSave = true
  detail.value = data
  form.theoryFinished = data.theoryFinished ?? 1
  form.theoryScreenshotUrl = data.theoryScreenshotUrl || ''
  form.theoryEssay = data.theoryEssay || ''
  form.dailySourceLogId = data.dailySourceLogId
  form.dailyTitle = data.dailyTitle || ''
  form.dailyEssay = data.dailyEssay || ''
  form.dailyImages = [...(data.dailyImages || [])]
  form.serviceSourceLogId = data.serviceSourceLogId
  form.serviceTitle = data.serviceTitle || ''
  form.serviceEssay = data.serviceEssay || ''
  form.serviceImages = [...(data.serviceImages || [])]
  form.proSourceLogId = data.proSourceLogId
  form.proStoryTitle = data.proStoryTitle || ''
  form.proStoryEssay = data.proStoryEssay || ''
  form.proImages = (data.proImages || []).map((i) => ({ ...i }))
  form.valueAddedItems = (data.valueAddedItems || []).map((i) => ({
    ...i,
    proofImages: [...(i.proofImages || [])]
  }))
  window.setTimeout(() => {
    suppressAutoSave = false
  }, 50)
}

async function saveDraftNow(silent: boolean) {
  if (!canEdit.value) return
  if (autoSaveTimer) {
    window.clearTimeout(autoSaveTimer)
    autoSaveTimer = null
  }
  savingDraft.value = true
  try {
    const saved = await handbookApi.saveDraft(selectedSemester.value, {
      ...form
    })
    detail.value = saved
    const now = new Date()
    lastSavedAt.value = now.toTimeString().slice(0, 8)
    if (!silent) {
      notifySuccess('草稿已保存')
    }
  } finally {
    savingDraft.value = false
  }
}

async function handleNormalizePunctuation() {
  if (!form.proStoryEssay.trim()) return
  normalizing.value = true
  try {
    const res = await handbookApi.normalizePunctuation(form.proStoryEssay)
    form.proStoryEssay = res.normalizedText
    notifySuccess('已将半角标点与直引号智能规范化为中文全角标点')
  } finally {
    normalizing.value = false
  }
}

async function handleOfficialSubmit() {
  await saveDraftNow(true)
  submitting.value = true
  violations.value = []
  try {
    const submitted = await handbookApi.submitHandbook(selectedSemester.value)
    hydrateForm(submitted)
    notifySuccess('恭喜！手册已通过全部山政规范校验并提交教师批阅')
  } catch (err: any) {
    const vList = err?.response?.data?.data?.violations as HandbookViolationItem[] | undefined
    if (Array.isArray(vList) && vList.length > 0) {
      violations.value = vList
      activeStep.value = vList[0].stepIndex
    }
  } finally {
    submitting.value = false
  }
}

async function handleWithdraw() {
  await ElMessageBox.confirm('撤回后手册将回到“草稿中”状态，修改完毕须重新提交批阅，是否继续？', '撤回修改', {
    type: 'warning'
  })
  submitting.value = true
  try {
    const res = await handbookApi.withdrawHandbook(selectedSemester.value)
    hydrateForm(res)
    notifySuccess('已撤回为草稿状态')
  } finally {
    submitting.value = false
  }
}

async function handleExportDocx() {
  if (canEdit.value) {
    await saveDraftNow(true)
  }
  if (!detail.value?.id) {
    ElMessage.warning('请先填写并保存至少一项草稿内容后再导出 Word 手册')
    return
  }
  exportingDocx.value = true
  try {
    const filename = `${detail.value.username}_${detail.value.realName}_劳动修养评价手册.docx`
    await handbookApi.downloadDocx(detail.value.id, filename)
    notifySuccess('标准排版 Word (.docx) 手册已开始下载')
  } finally {
    exportingDocx.value = false
  }
}

async function openImportModal(section: 'DAILY' | 'SERVICE' | 'PRO') {
  importTargetSection.value = section
  importModalVisible.value = true
  loadingImportLogs.value = true
  try {
    const res = await practiceLogApi.listStudentLogs({
      semesterCode: selectedSemester.value,
      laborType: section
    })
    candidateLogs.value = res.logs
    for (const l of res.logs) {
      pickedImageMap[l.id] = l.imageUrls.slice(0, 5)
    }
  } finally {
    loadingImportLogs.value = false
  }
}

function togglePickImage(logId: number, url: string) {
  const cur = pickedImageMap[logId] || []
  if (cur.includes(url)) {
    pickedImageMap[logId] = cur.filter((u) => u !== url)
  } else {
    if (cur.length >= 5) {
      ElMessage.warning('手册单个板块最多选取 5 张实拍照片')
      return
    }
    pickedImageMap[logId] = [...cur, url]
  }
}

async function confirmImportLog(log: PracticeLogItem) {
  if (canEdit.value) {
    await saveDraftNow(true)
  }
  importingLogId.value = log.id
  try {
    const selectedImgs = log.imageUrls.length > 5 ? pickedImageMap[log.id] || [] : log.imageUrls
    const updated = await handbookApi.importDailyLog(selectedSemester.value, {
      logId: log.id,
      targetSection: importTargetSection.value,
      selectedImages: selectedImgs
    })
    hydrateForm(updated)
    importModalVisible.value = false
    notifySuccess(`已将平时记录【${log.title}】载入手册`)
  } finally {
    importingLogId.value = null
  }
}

function itemsByCat(cat: ValueAddedCategory) {
  return form.valueAddedItems.filter((i) => i.category === cat)
}

function vaCountByCat(cat: ValueAddedCategory) {
  return itemsByCat(cat).length
}

function addValueAddedItem(cat: ValueAddedCategory) {
  if (form.valueAddedItems.length >= 10) return
  form.valueAddedItems.push({
    category: cat,
    itemTitle: '',
    proofImages: [],
    remark: ''
  })
}

function removeValueAddedItem(target: ValueAddedItem) {
  const idx = form.valueAddedItems.indexOf(target)
  if (idx >= 0) form.valueAddedItems.splice(idx, 1)
}

function statusTagType(st: number): 'info' | 'warning' | 'danger' | 'success' {
  if (st === 1) return 'warning'
  if (st === 2) return 'danger'
  if (st === 3 || st === 4) return 'success'
  return 'info'
}
</script>

<style scoped>
.handbook-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* 负边距贴齐 .pc-content 滚动容器顶缘并自带底色遮罩，彻底根绝下方步骤条在顶部22px空隙穿帮错位 */
.sticky-toolbar-dock {
  position: sticky;
  top: -22px;
  z-index: 28;
  margin: -22px -6px 0;
  padding: 16px 6px 8px;
  background: linear-gradient(
    180deg,
    var(--bg-app) 0%,
    var(--bg-app) 82%,
    transparent 100%
  );
}

.sticky-toolbar {
  background: var(--bg-surface-strong);
  backdrop-filter: blur(26px) saturate(180%);
  -webkit-backdrop-filter: blur(26px) saturate(180%);
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 12px 16px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  box-shadow: var(--glass-shadow);
}

.tb-left,
.tb-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.progress-chip {
  font-size: 12.5px;
  color: var(--text-secondary);
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  padding: 4px 11px;
  border-radius: 999px;
}

.progress-chip strong {
  color: var(--aura-primary);
  font-weight: 800;
}

.autosave-hint {
  font-size: 12px;
  color: var(--text-muted);
}

.violations-panel {
  background: var(--status-danger-bg);
  border: 1px solid var(--status-danger-border);
  border-left: 4px solid #ef4444;
  border-radius: 10px;
  padding: 12px 14px;
}

.v-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--status-danger-text);
  font-size: 13px;
  margin-bottom: 8px;
}

.v-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.v-item {
  text-align: left;
  background: var(--bg-surface);
  border: 1px solid var(--status-danger-border);
  border-radius: 6px;
  padding: 7px 10px;
  font-size: 12.5px;
  color: var(--text-primary);
  cursor: pointer;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.v-item:hover {
  border-color: #f87171;
}

.v-sec {
  font-weight: 700;
  color: var(--status-danger-text);
}

.v-go {
  margin-left: auto;
  color: var(--aura-primary);
  font-weight: 600;
}

.steps-nav-bar {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
}

@media (max-width: 768px) {
  .steps-nav-bar {
    grid-template-columns: repeat(2, 1fr);
  }
}

.step-pill {
  border: 1.5px solid var(--border-outer);
  background: var(--bg-surface);
  border-radius: 12px;
  padding: 11px 13px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 9px;
  transition: all 0.18s ease;
}

.step-pill:hover {
  border-color: var(--aura-primary);
}

.step-pill.active {
  border-color: var(--aura-primary);
  background: var(--surface-tint);
  box-shadow: 0 6px 20px -6px var(--border-glow);
}

.step-pill.ok .step-num {
  background: linear-gradient(135deg, #10b981, #059669);
  color: #ffffff;
}

.step-num {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.step-label {
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary);
}

.step-weight {
  margin-left: auto;
  font-size: 11px;
  color: var(--text-muted);
}

.step-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.step-panel.is-slide-next {
  animation: u042PaneFromRight 0.44s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.step-panel.is-slide-prev {
  animation: u042PaneFromLeft 0.44s cubic-bezier(0.2, 0.8, 0.2, 1);
}

@keyframes u042PaneFromRight {
  from {
    opacity: 0;
    transform: translateX(26px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

@keyframes u042PaneFromLeft {
  from {
    opacity: 0;
    transform: translateX(-26px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

.cover-preview-card {
  background: var(--aura-banner-grad);
  color: #ffffff;
  border-radius: 14px;
  padding: 22px 24px;
  text-align: center;
}

.cp-badge {
  font-size: 14px;
  letter-spacing: 3px;
  color: rgba(241, 245, 249, 0.88);
}

.cp-title {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: 2px;
  margin: 6px 0;
  color: #ffffff;
}

.cp-sem {
  font-size: 13.5px;
  color: #fde68a;
  margin-bottom: 14px;
}

.cp-fields {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 16px;
  font-size: 13px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 8px;
  padding: 10px 14px;
  color: #f8fafc;
}

.module-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 20px;
}

.mod-head {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-outer);
}

.mod-head h3 {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary);
}

.mod-sub {
  font-size: 12px;
  color: var(--text-muted);
  display: block;
  margin-top: 3px;
}

.mod-head-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.red-must-tip {
  color: #f87171;
  font-weight: 600;
  font-size: 12px;
}

.pro-essay-label {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  gap: 8px;
}

.anchor-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.anchor-row {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 8px;
  padding: 8px 10px;
}

.anchor-thumb {
  width: 48px;
  height: 48px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
}

.anchor-controls {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  flex: 1;
}

.anchor-idx {
  font-size: 12px;
  font-weight: 700;
  color: var(--aura-primary);
}

/* 个人增值明细表 */
.va-summary-table {
  width: 100%;
  border-collapse: collapse;
  margin-bottom: 18px;
  font-size: 13px;
}

.va-summary-table th,
.va-summary-table td {
  border: 1px solid var(--border-outer);
  padding: 8px 10px;
  text-align: center;
  color: var(--text-primary);
}

.va-summary-table thead th {
  background: var(--bg-subtle);
  color: var(--text-primary);
}

.va-total-cell {
  font-size: 15px;
  font-weight: 800;
  color: var(--aura-primary);
  background: var(--surface-tint);
}

.va-cat-section {
  border-top: 1px dashed var(--border-dashed);
  padding-top: 14px;
  margin-top: 14px;
}

.va-cat-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.va-cat-head h4 {
  margin: 0;
  font-size: 14.5px;
  color: var(--text-primary);
}

.va-empty {
  font-size: 12.5px;
  color: var(--text-muted);
  padding: 10px;
  background: var(--bg-subtle);
  border-radius: 8px;
}

.va-item-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px 14px;
  background: var(--bg-subtle);
  margin-bottom: 10px;
}

.va-item-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.va-seq {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--aura-primary);
}

.va-item-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.va-proof-wrap .proof-lbl {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

/* 成绩总评看板 */
.grade-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
}

@media (max-width: 900px) {
  .grade-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.g-box {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  text-align: center;
}

.g-box.total {
  background: var(--surface-tint);
  border-color: var(--surface-tint-border);
}

.g-lbl {
  font-size: 11.5px;
  color: var(--text-muted);
}

.g-val {
  font-size: 19px;
  font-weight: 800;
  color: var(--text-primary);
  margin-top: 4px;
}

.g-box.total .g-val {
  color: var(--aura-primary);
}

.teacher-comment-box {
  margin-top: 12px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-left: 4px solid var(--aura-primary);
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 13px;
  color: var(--text-secondary);
}

.step-footer-nav {
  display: flex;
  justify-content: space-between;
  padding: 4px 0 12px;
}

/* 参考范例抽屉 */
.guide-block {
  margin-bottom: 14px;
  padding: 12px 14px;
  background: var(--bg-subtle);
  border-radius: 8px;
  border: 1px solid var(--border-outer);
}

.guide-block h4 {
  margin: 0 0 6px;
  font-size: 14px;
  color: var(--aura-primary);
}

.guide-block p {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
}

/* 导入平时记录弹窗 */
.cand-log-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 12px;
  background: var(--bg-subtle);
}

.cand-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.cand-meta {
  display: block;
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 2px;
}

.cand-excerpt {
  margin: 0;
  font-size: 12.5px;
  color: var(--text-secondary);
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.pick-img-box {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed var(--border-dashed);
}

.pick-tip {
  font-size: 12px;
  color: var(--aura-primary);
  margin-bottom: 6px;
}

.pick-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pick-tile {
  position: relative;
  width: 68px;
  height: 68px;
  border-radius: 6px;
  overflow: hidden;
  border: 2px solid transparent;
  cursor: pointer;
}

.pick-tile.selected {
  border-color: var(--aura-primary);
}

.pick-tile img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.pick-check {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: rgba(27, 59, 111, 0.85);
  color: #ffffff;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
