<template>
  <div
    ref="stageRootRef"
    class="cinema-stage"
    :class="[`mood-${activeMood.key}`, { 'is-scroll-mode': playMode === 'scroll' }]"
    :style="stageVars"
    v-loading="loading"
    element-loading-background="rgba(5, 8, 17, 0.86)"
    @mousemove="onGlobalStageMove"
  >
    <!-- 动态变色流体极光与实时微光粒子画布 -->
    <div class="cosmos-backdrop" aria-hidden="true">
      <div class="chameleon-orb orb-a"></div>
      <div class="chameleon-orb orb-b"></div>
      <div class="chameleon-orb orb-c"></div>
      <canvas ref="particleCanvasRef" class="bokeh-canvas"></canvas>
      <div class="fine-noise-veil"></div>
    </div>

    <!-- 顶部固定剧院控制舱（不随内部长卷滚动） -->
    <header class="theater-chrome">
      <div v-if="playMode === 'cinema'" class="story-progress-rail">
        <button
          v-for="(act, idx) in acts"
          :key="act.key"
          type="button"
          class="story-seg"
          :class="{ done: idx < currentAct, active: idx === currentAct }"
          :title="`跳转至：${act.roman} · ${act.label}`"
          @click="jumpToAct(idx, false)"
        >
          <span class="seg-track">
            <span
              class="seg-fill"
              :style="{
                width: idx < currentAct ? '100%' : idx === currentAct ? `${actProgress * 100}%` : '0%'
              }"
            ></span>
          </span>
          <span v-if="!isMobile" class="seg-caption">{{ act.roman }} · {{ act.label }}</span>
        </button>
      </div>

      <div class="chrome-bar">
        <div class="cb-left">
          <span class="live-beacon" :class="{ paused: !isPlaying && playMode === 'cinema' }"></span>
          <span class="brand-mark">SDUPSL · 年度劳动成长放映厅</span>

          <el-select
            v-model="selectedYear"
            size="small"
            class="cinema-year-select"
            style="width: 138px"
            @change="loadReport"
          >
            <el-option v-for="y in yearOptions" :key="y" :label="`${y} 学年`" :value="y" />
          </el-select>
        </div>

        <div class="cb-right">
          <div class="mode-pill-switch">
            <button
              type="button"
              :class="{ active: playMode === 'cinema' }"
              @click="switchPlayMode('cinema')"
            >
              剧院自动放映
            </button>
            <button
              type="button"
              :class="{ active: playMode === 'scroll' }"
              @click="switchPlayMode('scroll')"
            >
              全景典藏长卷
            </button>
          </div>

          <button
            type="button"
            class="glass-action-btn"
            :disabled="regenerating"
            @click="handleRegenerate"
          >
            {{ regenerating ? '同步中...' : '刷新数据' }}
          </button>

          <button
            type="button"
            class="glass-action-btn luxe-gold"
            :disabled="generatingPoster"
            @click="handleOpenPosterPreview"
          >
            {{ generatingPoster ? '绘制中...' : '预览 / 导出长图' }}
          </button>

          <button
            v-if="!isMobile"
            type="button"
            class="glass-action-btn"
            :disabled="archivingPoster"
            @click="handleDownloadPoster(true)"
          >
            {{ archivingPoster ? '归档中...' : '云端存证' }}
          </button>
        </div>
      </div>
    </header>

    <!-- 窗口内锁定主舞台区：左侧目录固定 + 右侧独立内部滚动 -->
    <div v-if="report" class="stage-window-body">
      <!-- 全景长卷模式：窗口内左侧固定章节锚点栏 -->
      <aside v-if="playMode === 'scroll' && !isMobile" class="pinned-chapter-rail">
        <div class="pcr-head">长卷章节导航</div>
        <button
          v-for="(act, idx) in acts"
          :key="act.key"
          type="button"
          class="pcr-item"
          :class="{ active: scrollActiveIdx === idx }"
          @click="scrollToActInPane(idx)"
        >
          <span class="pcr-roman tabular-nums">{{ act.roman }}</span>
          <span class="pcr-label">{{ act.label }}</span>
        </button>
      </aside>

      <!-- 内部滚动视口（严格限制在当前窗口高度内，绝不撑动外层左侧导航栏） -->
      <main
        ref="scrollPaneRef"
        class="acts-viewport"
        :class="{ 'is-scroll-pane': playMode === 'scroll' }"
        @scroll="onInternalPaneScroll"
      >
        <transition
          :name="playMode === 'cinema' ? slideDirection : ''"
          mode="out-in"
          @enter="onActTransitionEnter"
          @after-enter="onActTransitionEntered"
        >
          <div :key="playMode === 'cinema' ? `act-${currentAct}` : 'all-scroll'" class="acts-wrapper">
            <!-- ==================== ACT I: 序章 · 荣耀定级与身份印记 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 0"
              id="scroll-act-0"
              class="act-scene act-prologue"
            >
              <div class="prologue-grid">
                <div class="pro-editorial">
                  <div class="act-index-line stagger-1">
                    <span class="act-pill">ACT I · 序幕定级</span>
                    <span class="days-counter tabular-nums">与山政同行第 {{ anim.enrolledDays }} 天</span>
                    <span v-if="report.classLifecycleStatus === 2" class="sealed-tag">毕业封存档案</span>
                  </div>

                  <h1 class="monumental-name stagger-2">
                    {{ report.realName }}
                  </h1>
                  <p class="editorial-subtitle stagger-2">
                    {{ report.yearLabel }} 学年劳动教育修养与实践年度记忆
                  </p>

                  <div class="dossier-line tabular-nums stagger-3">
                    <span>{{ report.deptName || '山东政法学院' }}</span>
                    <i>/</i>
                    <span>{{ report.className || '在读行政班' }}</span>
                    <i>/</i>
                    <span>{{ report.username }}</span>
                  </div>

                  <div class="laurel-ribbons stagger-4">
                    <span v-for="tag in metrics.honorTags" :key="tag" class="laurel-chip">
                      <span class="spark-star">✦</span>
                      {{ tag }}
                    </span>
                    <span class="laurel-chip subtle">至强维度 · {{ metrics.topDimension }}</span>
                  </div>
                </div>

                <div
                  class="holo-crest-card conic-beam-card stagger-3"
                  @mousemove="onHoloTilt"
                  @mouseleave="resetHoloTilt"
                >
                  <div class="holo-foil-glare"></div>
                  <div class="crest-top-meta">
                    <span>ANNUAL EVALUATION TIER</span>
                    <span class="tabular-nums">{{ metrics.scoreSource === 'GRADED' ? '已核定成绩' : '实时折算' }}</span>
                  </div>

                  <div class="crest-center">
                    <div class="giant-tier-glyph">{{ metrics.rankTier || 'A' }}</div>
                    <div class="tier-honor-title">{{ metrics.rankTitle || '崇法笃行学子' }}</div>
                  </div>

                  <div class="crest-score-strip tabular-nums">
                    <div class="cs-main">
                      <span class="cs-lbl">综合修养得分</span>
                      <strong class="cs-num">{{ anim.scoreTotal.toFixed(1) }}<small>/100</small></strong>
                    </div>
                    <div class="cs-divider"></div>
                    <div class="cs-avg">
                      <span class="cs-lbl">本班平均基准</span>
                      <strong>{{ Number(metrics.classAvgScore ?? 78).toFixed(1) }}</strong>
                    </div>
                  </div>

                  <div class="surpass-meter tabular-nums">
                    <div class="sm-head">
                      <span>班级综合超越率</span>
                      <strong>超越 {{ anim.classPercentile }}% 同班同学</strong>
                    </div>
                    <div class="sm-rail">
                      <div
                        class="sm-laser-fill"
                        :style="{ width: `${Math.min(100, Math.max(8, metrics.classPercentile ?? 68))}%` }"
                      ></div>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <!-- ==================== ACT II: 量级 · 知行全景遥测 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 1"
              id="scroll-act-1"
              class="act-scene act-magnitude"
            >
              <div class="scene-heading stagger-1">
                <span class="act-pill">ACT II · 知行量级</span>
                <h2>这一年，汗水与思考沉淀的数字刻度</h2>
              </div>

              <div class="magnitude-asymmetric">
                <div
                  class="hero-word-monolith conic-beam-card stagger-2"
                  @mousemove="onHoloTilt"
                  @mouseleave="resetHoloTilt"
                >
                  <div class="holo-foil-glare"></div>
                  <span class="mono-kicker">TOTAL WRITTEN REFLECTIONS</span>
                  <div class="mono-giant-num tabular-nums">
                    {{ anim.totalWordCount.toLocaleString() }}
                    <span class="mono-unit">字</span>
                  </div>
                  <p class="mono-desc">
                    相当于一部独立实务札记，预计沉浸阅读时长
                    <strong class="tabular-nums">{{ metrics.readingMinutesEstimate ?? 1 }} 分钟</strong>。
                  </p>
                  <div class="mono-highlight-quote">
                    <span>年度代表单篇</span>
                    <strong>《{{ metrics.longestPieceTitle || '持续积累中的劳动纪实' }}》</strong>
                    <small class="tabular-nums">
                      单篇纯文字 {{ (metrics.longestPieceWords ?? metrics.totalWordCount).toLocaleString() }} 字
                    </small>
                  </div>
                </div>

                <div class="telemetry-pods">
                  <div
                    v-for="(pod, pIdx) in magnitudePods"
                    :key="pod.key"
                    class="glass-pod"
                    :style="{ '--delay': `${120 + pIdx * 55}ms` }"
                  >
                    <div class="pod-head">
                      <span>{{ pod.label }}</span>
                      <small>{{ pod.code }}</small>
                    </div>
                    <div class="pod-num tabular-nums">
                      {{ pod.val }}<span>{{ pod.unit }}</span>
                    </div>
                    <div class="pod-foot">{{ pod.detail }}</div>
                  </div>
                </div>
              </div>
            </section>

            <!-- ==================== ACT III: 节律 · 十二月活跃脉搏与字数光谱 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 2"
              id="scroll-act-2"
              class="act-scene act-temporal"
            >
              <div class="scene-heading row-between stagger-1">
                <div>
                  <span class="act-pill">ACT III · 时间节律</span>
                  <h2>跨越秋冬与盛夏的十二月实践脉搏</h2>
                </div>
                <div class="temporal-kpis tabular-nums">
                  <div class="tk-pill">
                    <span>全年活跃月份</span>
                    <strong>{{ metrics.activeMonthsCount ?? 1 }} <small>/ 12</small></strong>
                  </div>
                  <div v-if="metrics.peakMonth" class="tk-pill glow">
                    <span>年度高光峰值</span>
                    <strong>{{ metrics.peakMonth }} · {{ (metrics.peakMonthWords ?? 0).toLocaleString() }} 字</strong>
                  </div>
                </div>
              </div>

              <div class="temporal-split stagger-2">
                <div class="glass-chart-stage">
                  <div class="chart-stage-title">
                    <span>月度文字产出与实践行动双轴曲线</span>
                    <small class="tabular-nums">{{ selectedYear }} 学年 (9月—次年8月)</small>
                  </div>
                  <div ref="monthlyChartRef" class="echart-box"></div>
                </div>

                <div class="prism-spectrum-card">
                  <div class="psc-head">
                    <h3>六维文字创作构成棱镜</h3>
                    <span class="tabular-nums">{{ metrics.totalWordCount.toLocaleString() }} 字</span>
                  </div>

                  <div class="prism-bar">
                    <div
                      v-for="seg in activeSpectrumSegments"
                      :key="seg.key"
                      class="prism-seg"
                      :style="{ width: `${seg.percent}%`, background: seg.color }"
                      :title="`${seg.label}：${seg.words} 字`"
                    ></div>
                  </div>

                  <div class="prism-list">
                    <div
                      v-for="seg in fullSpectrumChannels"
                      :key="seg.key"
                      class="pl-item tabular-nums"
                      :class="{ muted: seg.words === 0 }"
                    >
                      <span class="pl-name">
                        <i
                          :style="{
                            background: seg.color,
                            boxShadow: seg.words > 0 ? `0 0 10px ${seg.color}` : 'none'
                          }"
                        ></i>
                        {{ seg.label }}
                      </span>
                      <span class="pl-val">
                        <strong>{{ seg.words.toLocaleString() }}</strong> 字
                        <em>{{ seg.percent }}%</em>
                      </span>
                    </div>
                  </div>

                  <div class="spectrum-foot-summary tabular-nums">
                    <div>
                      <span>预计精读体量</span>
                      <strong>约 {{ metrics.readingMinutesEstimate ?? 1 }} 分钟</strong>
                    </div>
                    <div>
                      <span>最长单篇字数</span>
                      <strong>{{ (metrics.longestPieceWords ?? 0).toLocaleString() }} 字</strong>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <!-- ==================== ACT IV: 棱镜 · 五维能力与班级对标 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 3"
              id="scroll-act-3"
              class="act-scene act-prism"
            >
              <div class="scene-heading row-between stagger-1">
                <div>
                  <span class="act-pill">ACT IV · 五维棱镜</span>
                  <h2>个人五维修养达成率 vs 本班基准线</h2>
                </div>
                <div class="legend-duo">
                  <span class="ld-mine"><i></i>我的达成率</span>
                  <span class="ld-avg"><i></i>班级平均基准</span>
                </div>
              </div>

              <div class="prism-radar-grid stagger-2">
                <div class="glass-radar-pod">
                  <div ref="radarChartRef" class="echart-radar-box"></div>
                </div>

                <div class="dimension-bars-pod">
                  <div v-for="d in metrics.radarDimensions" :key="d.name" class="dim-meter-row">
                    <div class="dmr-top tabular-nums">
                      <div class="dmr-title">
                        <strong>{{ d.name }}</strong>
                        <span
                          class="lead-badge"
                          :class="{ ahead: d.percent >= (d.classAvgPercent ?? 75) }"
                        >
                          {{ formatDelta(d.percent, d.classAvgPercent ?? 75) }}
                        </span>
                      </div>
                      <div class="dmr-nums">
                        <strong>{{ Number(d.score).toFixed(1) }}</strong>
                        <small>/ {{ d.maxScore }} 分 ({{ d.percent }}%)</small>
                      </div>
                    </div>

                    <div class="dmr-track">
                      <div class="dmr-fill" :style="{ width: `${Math.max(2, d.percent)}%` }"></div>
                      <div
                        class="dmr-benchmark-pin"
                        :style="{ left: `${Math.min(98, Math.max(2, d.classAvgPercent ?? 75))}%` }"
                        :title="`班级平均 ${d.classAvgPercent ?? 75}%`"
                      ></div>
                    </div>
                  </div>

                  <div class="tri-labor-pills tabular-nums">
                    <div class="tlp">
                      <span>日常劳动纪实</span>
                      <strong>{{ metrics.dailyLogDistribution?.DAILY ?? 0 }} 篇</strong>
                    </div>
                    <div class="tlp">
                      <span>服务劳动纪实</span>
                      <strong>{{ metrics.dailyLogDistribution?.SERVICE ?? 0 }} 篇</strong>
                    </div>
                    <div class="tlp">
                      <span>专业劳动纪实</span>
                      <strong>{{ metrics.dailyLogDistribution?.PRO ?? 0 }} 篇</strong>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <!-- ==================== ACT V: 荣耀 · 8枚专属定制全息成就勋章殿堂 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 4"
              id="scroll-act-4"
              class="act-scene act-pantheon"
            >
              <div class="scene-heading row-between stagger-1">
                <div>
                  <span class="act-pill">ACT V · 成就殿堂</span>
                  <h2>全校真实解锁率核定的全息荣誉徽章</h2>
                </div>
                <div class="pantheon-tally tabular-nums">
                  已点亮 <strong>{{ metrics.unlockedAchievementCount ?? unlockedCountFallback }}</strong>
                  <span>/ {{ metrics.totalAchievementCount ?? normalizedAchievements.length }} 枚专属勋章</span>
                </div>
              </div>

              <div class="holo-trophy-grid stagger-2">
                <article
                  v-for="(ach, idx) in normalizedAchievements"
                  :key="ach.code"
                  class="holo-trophy-card"
                  :class="[`tier-${ach.rarity.toLowerCase()}`, { 'is-unlocked': ach.unlocked, 'is-locked': !ach.unlocked }]"
                  :style="{ '--delay': `${idx * 45}ms` }"
                  @mousemove="onHoloTilt"
                  @mouseleave="resetHoloTilt"
                >
                  <div class="holo-foil-glare"></div>

                  <div class="htc-body">
                    <!-- 8款完全不同造型的定制矢量金属浮雕徽章 -->
                    <AchievementEmblem
                      :code="ach.code"
                      :rarity="ach.rarity"
                      :unlocked="ach.unlocked"
                    />

                    <div class="htc-info">
                      <div class="htc-head">
                        <strong>{{ ach.title }}</strong>
                        <span class="foil-tier-pill" :class="`pill-${ach.rarity.toLowerCase()}`">
                          {{ rarityLabel(ach.rarity) }}
                        </span>
                      </div>
                      <p>{{ ach.desc }}</p>
                    </div>
                  </div>

                  <div class="htc-rarity-foot tabular-nums">
                    <div class="hrf-labels">
                      <span :class="{ unlocked: ach.unlocked }">
                        {{ ach.unlocked ? '★ 已点亮荣光' : '进行中' }} · {{ ach.progressText }}
                      </span>
                      <span>全校 {{ ach.globalUnlockRate }}% 学子拥有</span>
                    </div>
                    <div class="hrf-rail">
                      <div
                        class="hrf-bar"
                        :style="{ width: `${Math.min(100, Math.max(5, ach.globalUnlockRate))}%` }"
                      ></div>
                    </div>
                  </div>
                </article>
              </div>
            </section>

            <!-- ==================== ACT VI: 典藏 · 年度代表作、增值证书与光影流 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 5"
              id="scroll-act-5"
              class="act-scene act-anthology"
            >
              <div class="scene-heading stagger-1">
                <span class="act-pill">ACT VI · 作品与光影</span>
                <h2>实务文字的温度，与镜头定格的青春现场</h2>
              </div>

              <div class="anthology-spread stagger-2">
                <div class="editorial-manuscript conic-beam-card">
                  <template v-if="metrics.signatureStory">
                    <div class="ms-eyebrow">
                      <span class="ms-cat">{{ metrics.signatureStory.categoryLabel }}</span>
                      <span class="tabular-nums">
                        {{ metrics.signatureStory.wordCount.toLocaleString() }} 字 · {{ metrics.signatureStory.photoCount }} 幅实拍
                      </span>
                    </div>
                    <h3 class="serif-story-title">《{{ metrics.signatureStory.title }}》</h3>
                    <blockquote class="serif-excerpt">
                      {{ metrics.signatureStory.excerpt }}
                    </blockquote>
                  </template>
                  <div v-else class="glass-empty-hint">
                    本学年暂未提交长篇专业劳动《我的实习故事》，可在《劳动评价手册》或《平时实践记录》中随时撰写。
                  </div>

                  <div v-if="metrics.joinedEvents && metrics.joinedEvents.length" class="mini-events-strip">
                    <div class="mes-label">年度参与校内实践现场（{{ metrics.eventSignupCount }} 场）</div>
                    <div class="mes-chips">
                      <div v-for="ev in metrics.joinedEvents" :key="ev.eventId" class="mes-chip">
                        <em>{{ ev.laborTypeLabel }}</em>
                        <strong>{{ ev.title }}</strong>
                        <small>{{ ev.location }}</small>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="credentials-column">
                  <div class="cred-glass-box">
                    <div class="cgb-head">
                      <h4>个人增值认证成果</h4>
                      <span class="tabular-nums">{{ metrics.valueAddedCount }} / 10 项</span>
                    </div>
                    <div v-if="metrics.valueAddedItems.length === 0" class="glass-empty-hint">
                      本学年暂未申报荣誉奖项、资格证书或作品论文
                    </div>
                    <div v-else class="cred-scroll-list">
                      <div v-for="(va, i) in metrics.valueAddedItems" :key="i" class="cred-row">
                        <div class="cr-left">
                          <span class="cr-badge">{{ va.categoryLabel }}</span>
                          <strong>{{ va.itemTitle }}</strong>
                        </div>
                        <button
                          v-if="va.proofImages && va.proofImages.length"
                          type="button"
                          class="cr-view-btn"
                          @click="openImageViewer(va.proofImages, 0)"
                        >
                          佐证原件
                        </button>
                      </div>
                    </div>
                  </div>

                  <div v-if="metrics.featuredHighlights.length > 0" class="cred-glass-box">
                    <div class="cgb-head">
                      <h4>社区精华互动摘录</h4>
                      <span class="tabular-nums">获赞 {{ metrics.discussionLikeTotal }} 次</span>
                    </div>
                    <div v-for="(hl, i) in metrics.featuredHighlights.slice(0, 2)" :key="i" class="comm-quote-row">
                      <div class="cqr-top">
                        <strong>{{ hl.topicTitle }}</strong>
                        <span v-if="hl.isFeatured" class="gold-mini">精华</span>
                      </div>
                      <p>{{ hl.excerpt }}</p>
                    </div>
                  </div>
                </div>
              </div>

              <div v-if="metrics.highlightPhotos.length > 0" class="cinema-filmstrip-marquee stagger-3">
                <div class="marquee-track" :class="{ 'is-marquee': metrics.highlightPhotos.length >= 3 }">
                  <div
                    v-for="(url, idx) in marqueePhotoList"
                    :key="`${url}-${idx}`"
                    class="cinema-frame"
                    @click="openImageViewer(metrics.highlightPhotos, idx % metrics.highlightPhotos.length)"
                  >
                    <img :src="url" alt="年度劳动实拍光影" loading="lazy" />
                    <div class="frame-glaze">
                      <span class="tabular-nums">NO.0{{ (idx % metrics.highlightPhotos.length) + 1 }}</span>
                      <span>检视原图</span>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <!-- ==================== ACT VII: 终章 · 编年足迹与师长朱砂印鉴 ==================== -->
            <section
              v-if="playMode === 'scroll' || currentAct === 6"
              id="scroll-act-6"
              class="act-scene act-finale"
            >
              <div class="scene-heading stagger-1">
                <span class="act-pill">ACT VII · 终章印鉴</span>
                <h2>崇法尚德，致敬每一份知行合一的耕耘</h2>
              </div>

              <div class="finale-spread stagger-2">
                <div class="chronicle-glass-card">
                  <h3>学年关键实践足迹编年</h3>
                  <div v-if="!metrics.timelineMilestones || metrics.timelineMilestones.length === 0" class="glass-empty-hint">
                    持续记录实践动态，此处将自动铭刻您的年度成长编年史
                  </div>
                  <div v-else class="luxe-timeline">
                    <div v-for="(ms, idx) in metrics.timelineMilestones" :key="idx" class="lt-item">
                      <div class="lt-axis">
                        <span class="lt-orb"></span>
                        <span v-if="idx < metrics.timelineMilestones.length - 1" class="lt-stem"></span>
                      </div>
                      <div class="lt-card">
                        <div class="ltc-meta">
                          <time class="tabular-nums">{{ ms.date }}</time>
                          <span>{{ ms.tag }}</span>
                        </div>
                        <strong>{{ ms.title }}</strong>
                        <p>{{ ms.detail }}</p>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="mentor-scroll-card conic-beam-card">
                  <div class="vermilion-seal-box">
                    <div class="seal-header">
                      <span class="vermilion-stamp">师长评鉴</span>
                      <span class="seal-sub">MENTOR ENDORSEMENT</span>
                    </div>
                    <blockquote class="serif-mentor-quote">
                      “{{ report.teacherQuote }}”
                    </blockquote>
                    <div class="seal-signature">—— 任课教师真实档案评语摘录</div>
                  </div>

                  <div class="epilogue-box">
                    <div class="epi-kicker">{{ report.yearLabel }} 学年成长结语</div>
                    <p class="epi-text">{{ report.summaryText }}</p>
                  </div>

                  <div class="finale-cta-bar">
                    <button
                      v-if="playMode === 'cinema'"
                      type="button"
                      class="cta-pill ghost"
                      @click="replayFromStart"
                    >
                      重新放映全片
                    </button>
                    <button
                      type="button"
                      class="cta-pill gold"
                      :disabled="generatingPoster"
                      @click="handleOpenPosterPreview"
                    >
                      {{ generatingPoster ? '正在渲染高清海报...' : '窗口内预览 / 下载黑金长图' }}
                    </button>
                    <a
                      v-if="report.posterImgUrl"
                      :href="report.posterImgUrl"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="cloud-link"
                    >
                      已归档云端副本 ↗
                    </a>
                  </div>
                </div>
              </div>
            </section>
          </div>
        </transition>
      </main>
    </div>

    <!-- ==================== 窗口内嵌黑金长图预览舱（左侧平台标题栏依然保持固定不动） ==================== -->
    <transition name="poster-fade">
      <div v-if="posterModalOpen" class="in-stage-poster-modal" @click.self="closePosterModal">
        <div class="poster-modal-box">
          <div class="pm-toolbar">
            <div>
              <strong>黑金典藏版年度长图预览</strong>
              <span class="pm-sub">已在右侧窗口内锁定展示，上下滚动即可检视全图</span>
            </div>
            <div class="pm-actions">
              <button type="button" class="glass-action-btn luxe-gold" @click="triggerPosterFileSave">
                保存 PNG 至本地
              </button>
              <button
                type="button"
                class="glass-action-btn"
                :disabled="archivingPoster"
                @click="handleDownloadPoster(true)"
              >
                {{ archivingPoster ? '归档中...' : '同步云端存证' }}
              </button>
              <button type="button" class="glass-action-btn" @click="closePosterModal">
                返回放映厅 ✕
              </button>
            </div>
          </div>
          <div class="pm-scroll-canvas">
            <img v-if="posterPreviewUrl" :src="posterPreviewUrl" alt="年度劳动成长黑金典藏长图" class="pm-img" />
          </div>
        </div>
      </div>
    </transition>

    <!-- 底部悬浮磨砂播控舱（剧院自动放映模式专属） -->
    <footer v-if="report && playMode === 'cinema'" class="director-dock">
      <div class="dock-inner">
        <button type="button" class="dock-icon-btn" title="上一幕 (←)" @click="stepAct(-1)">
          <svg viewBox="0 0 24 24"><path fill="currentColor" d="M15.41 7.41L14 6l-6 6 6 6 1.41-1.41L10.83 12z" /></svg>
        </button>

        <button
          type="button"
          class="dock-play-btn"
          :class="{ playing: isPlaying }"
          :title="isPlaying ? '暂停自动放映 (Space)' : '继续自动放映 (Space)'"
          @click="toggleAutoPlay"
        >
          <svg v-if="isPlaying" viewBox="0 0 24 24">
            <path fill="currentColor" d="M6 5h4v14H6V5zm8 0h4v14h-4V5z" />
          </svg>
          <svg v-else viewBox="0 0 24 24">
            <path fill="currentColor" d="M8 5v14l11-7z" />
          </svg>
          <span>{{ isPlaying ? '自动放映中' : '已暂停' }}</span>
        </button>

        <button type="button" class="dock-icon-btn" title="下一幕 (→)" @click="stepAct(1)">
          <svg viewBox="0 0 24 24"><path fill="currentColor" d="M8.59 16.59L10 18l6-6-6-6-1.41 1.41L13.17 12z" /></svg>
        </button>

        <div class="dock-divider"></div>

        <div class="dock-now-playing tabular-nums">
          <span class="dnp-idx">{{ currentAct + 1 }} / {{ acts.length }}</span>
          <strong class="dnp-name">{{ activeMood.label }}</strong>
        </div>

        <button type="button" class="dock-speed-btn tabular-nums" title="切换放映倍速" @click="cycleSpeed">
          {{ playbackSpeed }}x
        </button>
      </div>
    </footer>

    <el-image-viewer
      v-if="pcViewerVisible"
      :url-list="viewerUrls"
      :initial-index="viewerIndex"
      @close="onCloseLightbox"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, RadarChart } from 'echarts/charts'
import { GridComponent, LegendComponent, RadarComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { showImagePreview } from 'vant'
import AchievementEmblem from '@/components/AchievementEmblem.vue'
import { annualReportApi, fileApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type { AnnualReportData, AnnualReportMetrics } from '@/types/api'
import { notifySuccess } from '@/utils/http'

echarts.use([
  RadarChart,
  RadarComponent,
  BarChart,
  LineChart,
  GridComponent,
  TooltipComponent,
  LegendComponent,
  CanvasRenderer
])

interface ActMoodConfig {
  key: string
  roman: string
  label: string
  durationMs: number
  bgDeep: string
  orbA: string
  orbB: string
  orbC: string
  accent: string
  accentSoft: string
  particleRgb: string
}

const acts: ActMoodConfig[] = [
  {
    key: 'prologue',
    roman: 'I',
    label: '序幕定级',
    durationMs: 6800,
    bgDeep: '#09070d',
    orbA: 'rgba(235, 190, 98, 0.34)',
    orbB: 'rgba(99, 102, 241, 0.22)',
    orbC: 'rgba(180, 120, 42, 0.2)',
    accent: '#f3ce7a',
    accentSoft: 'rgba(243, 206, 122, 0.18)',
    particleRgb: '243, 206, 122'
  },
  {
    key: 'magnitude',
    roman: 'II',
    label: '知行量级',
    durationMs: 6800,
    bgDeep: '#050b18',
    orbA: 'rgba(37, 99, 235, 0.38)',
    orbB: 'rgba(56, 189, 248, 0.28)',
    orbC: 'rgba(99, 102, 241, 0.2)',
    accent: '#56ccf2',
    accentSoft: 'rgba(86, 204, 242, 0.18)',
    particleRgb: '86, 204, 242'
  },
  {
    key: 'temporal',
    roman: 'III',
    label: '时间节律',
    durationMs: 7500,
    bgDeep: '#041214',
    orbA: 'rgba(16, 185, 129, 0.34)',
    orbB: 'rgba(20, 184, 166, 0.28)',
    orbC: 'rgba(56, 189, 248, 0.2)',
    accent: '#34d399',
    accentSoft: 'rgba(52, 211, 153, 0.18)',
    particleRgb: '52, 211, 153'
  },
  {
    key: 'prism',
    roman: 'IV',
    label: '五维棱镜',
    durationMs: 7500,
    bgDeep: '#0c071a',
    orbA: 'rgba(139, 92, 246, 0.36)',
    orbB: 'rgba(217, 70, 239, 0.22)',
    orbC: 'rgba(59, 130, 246, 0.22)',
    accent: '#c084fc',
    accentSoft: 'rgba(192, 132, 252, 0.18)',
    particleRgb: '192, 132, 252'
  },
  {
    key: 'pantheon',
    roman: 'V',
    label: '成就殿堂',
    durationMs: 7800,
    bgDeep: '#120b06',
    orbA: 'rgba(245, 158, 11, 0.34)',
    orbB: 'rgba(168, 85, 247, 0.22)',
    orbC: 'rgba(251, 191, 36, 0.18)',
    accent: '#fbbf24',
    accentSoft: 'rgba(251, 191, 36, 0.18)',
    particleRgb: '251, 191, 36'
  },
  {
    key: 'anthology',
    roman: 'VI',
    label: '作品光影',
    durationMs: 7800,
    bgDeep: '#13070f',
    orbA: 'rgba(244, 63, 94, 0.3)',
    orbB: 'rgba(251, 146, 60, 0.22)',
    orbC: 'rgba(139, 92, 246, 0.2)',
    accent: '#fb7185',
    accentSoft: 'rgba(251, 113, 133, 0.18)',
    particleRgb: '251, 113, 133'
  },
  {
    key: 'finale',
    roman: 'VII',
    label: '终章印鉴',
    durationMs: 8500,
    bgDeep: '#060c1b',
    orbA: 'rgba(30, 64, 175, 0.38)',
    orbB: 'rgba(232, 186, 90, 0.3)',
    orbC: 'rgba(56, 189, 248, 0.18)',
    accent: '#f3ce7a',
    accentSoft: 'rgba(243, 206, 122, 0.18)',
    particleRgb: '243, 206, 122'
  }
]

const { isMobile } = useViewport()
const authStore = useAuthStore()

const stageRootRef = ref<HTMLElement | null>(null)
const scrollPaneRef = ref<HTMLElement | null>(null)
const particleCanvasRef = ref<HTMLCanvasElement | null>(null)
const radarChartRef = ref<HTMLDivElement | null>(null)
const monthlyChartRef = ref<HTMLDivElement | null>(null)

const loading = ref(false)
const regenerating = ref(false)
const generatingPoster = ref(false)
const archivingPoster = ref(false)
const selectedYear = ref('')
const report = ref<AnnualReportData | null>(null)

// 剧院自动播放与长卷锁定状态
const playMode = ref<'cinema' | 'scroll'>('cinema')
const currentAct = ref(0)
const scrollActiveIdx = ref(0)
const actProgress = ref(0)
const isPlaying = ref(true)
const playbackSpeed = ref<1 | 1.5 | 0.75>(1)
const slideDirection = ref<'act-forward' | 'act-backward'>('act-forward')
let wasPlayingBeforeModal = false

// 窗口内嵌长图预览状态
const posterModalOpen = ref(false)
const posterPreviewUrl = ref('')
let latestPosterBlob: Blob | null = null

let radarInstance: echarts.ECharts | null = null
let monthlyInstance: echarts.ECharts | null = null
let chartResizeObserver: ResizeObserver | null = null
let directorRafId = 0
let lastTickTime = 0
let countRafId = 0
let bokehRafId = 0

const pcViewerVisible = ref(false)
const viewerUrls = ref<string[]>([])
const viewerIndex = ref(0)

const anim = reactive({
  enrolledDays: 0,
  scoreTotal: 0,
  classPercentile: 0,
  totalWordCount: 0,
  dailyLogCount: 0,
  eventSignupCount: 0,
  totalPhotoCount: 0,
  learnedResourceCount: 0,
  valueAddedCount: 0,
  discussionLikeTotal: 0
})

const activeMood = computed(() => {
  const idx = playMode.value === 'scroll' ? scrollActiveIdx.value : currentAct.value
  return acts[idx] || acts[0]
})

const stageVars = computed(() => ({
  '--act-bg': activeMood.value.bgDeep,
  '--act-orb-a': activeMood.value.orbA,
  '--act-orb-b': activeMood.value.orbB,
  '--act-orb-c': activeMood.value.orbC,
  '--act-accent': activeMood.value.accent,
  '--act-accent-soft': activeMood.value.accentSoft
}))

const yearOptions = computed(() => {
  const set = new Set<string>()
  const sems = authStore.profile?.allSemesters || []
  for (const s of sems) {
    if (s.academicYear) set.add(s.academicYear)
  }
  if (set.size === 0) set.add('2026-2027')
  return Array.from(set)
})

const metrics = computed<AnnualReportMetrics>(() => {
  return (
    report.value?.metrics || {
      yearLabel: selectedYear.value,
      enrolledDays: 1,
      eventSignupCount: 0,
      dailyLogCount: 0,
      dailyLogDistribution: { DAILY: 0, SERVICE: 0, PRO: 0 },
      totalWordCount: 0,
      totalPhotoCount: 0,
      learnedResourceCount: 0,
      scoreSource: 'ESTIMATED',
      scoreTheory: 0,
      scoreDaily: 0,
      scoreService: 0,
      scorePro: 0,
      scoreValueAdded: 0,
      scoreTotal: 0,
      radarDimensions: [],
      topDimension: '专业实务',
      honorTags: [],
      valueAddedCount: 0,
      valueAddedItems: [],
      highlightPhotos: [],
      discussionPostCount: 0,
      discussionLikeTotal: 0,
      featuredPostCount: 0,
      featuredHighlights: []
    }
  )
})

const normalizedAchievements = computed(() => metrics.value.achievements || [])
const unlockedCountFallback = computed(
  () => normalizedAchievements.value.filter((a) => a.unlocked).length
)

const magnitudePods = computed(() => {
  const m = metrics.value
  const vaBreak = m.valueAddedBreakdown || { HONOR: 0, CERT: 0, WORK: 0 }
  return [
    {
      key: 'logs',
      label: '平时实践纪实',
      code: 'CHRONICLES',
      val: anim.dailyLogCount,
      unit: '篇',
      detail: `含 ${m.stageUpdateTotal ?? 0} 次阶段追加 · 覆盖 ${m.coveredLaborTypeCount ?? 0}/3 类劳动`
    },
    {
      key: 'events',
      label: '校内实践现场',
      code: 'CAMPAIGNS',
      val: anim.eventSignupCount,
      unit: '场',
      detail: '日常、服务与专业多场景亲历'
    },
    {
      key: 'photos',
      label: '定格纪实影像',
      code: 'MOMENTS',
      val: anim.totalPhotoCount,
      unit: '帧',
      detail: '第一现场真实劳动瞬间存证'
    },
    {
      key: 'courses',
      label: '修读课程资源',
      code: 'LEARNING',
      val: anim.learnedResourceCount,
      unit: '份',
      detail: `累计参看学习 ${m.totalResourceViews ?? m.learnedResourceCount} 人次`
    },
    {
      key: 'medals',
      label: '个人增值成果',
      code: 'CREDENTIALS',
      val: anim.valueAddedCount,
      unit: '项',
      detail: `奖项 ${vaBreak.HONOR} · 证书 ${vaBreak.CERT} · 作品 ${vaBreak.WORK}`
    },
    {
      key: 'impact',
      label: '社区共鸣获赞',
      code: 'RESONANCE',
      val: anim.discussionLikeTotal,
      unit: '赞',
      detail: `发帖 ${m.discussionPostCount} 篇 · 互动评论 ${m.replySentCount ?? 0} 条 · 精华 ${m.featuredPostCount} 篇`
    }
  ]
})

const fullSpectrumChannels = computed(() => {
  const wb = metrics.value.wordBreakdown
  const raw = [
    { key: 'pro', label: '专业劳动实习故事', words: wb?.pro ?? 0, color: '#38bdf8' },
    { key: 'dailyLogs', label: '平时图文实践日志', words: wb?.dailyLogs ?? 0, color: '#34d399' },
    { key: 'theory', label: '理论学习心得感悟', words: wb?.theory ?? 0, color: '#f3ce7a' },
    { key: 'service', label: '服务劳动专题阐述', words: wb?.service ?? 0, color: '#c084fc' },
    { key: 'daily', label: '日常劳动专题阐述', words: wb?.daily ?? 0, color: '#fb7185' },
    { key: 'discussions', label: '心得社区互动发帖', words: wb?.discussions ?? 0, color: '#fb923c' }
  ]
  const sum = raw.reduce((acc, r) => acc + r.words, 0)
  return raw.map((r) => ({
    ...r,
    percent: sum > 0 && r.words > 0 ? Math.max(1, Math.round((r.words * 1000) / sum) / 10) : 0
  }))
})

const activeSpectrumSegments = computed(() => {
  const active = fullSpectrumChannels.value.filter((c) => c.words > 0)
  if (active.length === 0) {
    return [{ key: 'empty', label: '待创作', words: 0, color: 'rgba(148,163,184,0.35)', percent: 100 }]
  }
  return active
})

const marqueePhotoList = computed(() => {
  const photos = metrics.value.highlightPhotos || []
  if (photos.length >= 3) {
    return [...photos, ...photos]
  }
  return photos
})

// ==================== 核心修复：直接监听图表 DOM 引用挂载 + ResizeObserver 确保 100% 渲染 ====================
watch(
  monthlyChartRef,
  (el) => {
    if (el) {
      observeAndMountMonthly(el)
    } else if (monthlyInstance) {
      monthlyInstance.dispose()
      monthlyInstance = null
    }
  },
  { flush: 'post' }
)

watch(
  radarChartRef,
  (el) => {
    if (el) {
      observeAndMountRadar(el)
    } else if (radarInstance) {
      radarInstance.dispose()
      radarInstance = null
    }
  },
  { flush: 'post' }
)

watch([currentAct, playMode], () => {
  startNumberAnimations()
  if (playMode.value === 'cinema' && scrollPaneRef.value) {
    scrollPaneRef.value.scrollTop = 0
  }
})

onMounted(async () => {
  selectedYear.value = authStore.currentSemester?.academicYear || yearOptions.value[0] || '2026-2027'
  chartResizeObserver = new ResizeObserver(() => {
    if (monthlyChartRef.value && !monthlyInstance && monthlyChartRef.value.clientWidth > 0) {
      mountMonthlyChart(monthlyChartRef.value)
    } else {
      monthlyInstance?.resize()
    }
    if (radarChartRef.value && !radarInstance && radarChartRef.value.clientWidth > 0) {
      mountRadarChart(radarChartRef.value)
    } else {
      radarInstance?.resize()
    }
  })
  initBokehParticles()
  startDirectorLoop()
  window.addEventListener('resize', handleResize)
  window.addEventListener('keydown', handleKeyShortcuts)
  await loadReport()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('keydown', handleKeyShortcuts)
  if (directorRafId) cancelAnimationFrame(directorRafId)
  if (countRafId) cancelAnimationFrame(countRafId)
  if (bokehRafId) cancelAnimationFrame(bokehRafId)
  if (posterPreviewUrl.value) URL.revokeObjectURL(posterPreviewUrl.value)
  chartResizeObserver?.disconnect()
  radarInstance?.dispose()
  monthlyInstance?.dispose()
})

function onActTransitionEnter() {
  nextTick(() => {
    if (monthlyChartRef.value) observeAndMountMonthly(monthlyChartRef.value)
    if (radarChartRef.value) observeAndMountRadar(radarChartRef.value)
  })
  setTimeout(() => {
    if (monthlyChartRef.value) observeAndMountMonthly(monthlyChartRef.value)
    if (radarChartRef.value) observeAndMountRadar(radarChartRef.value)
  }, 90)
}

function onActTransitionEntered() {
  if (monthlyChartRef.value) {
    observeAndMountMonthly(monthlyChartRef.value)
    monthlyInstance?.resize()
  }
  if (radarChartRef.value) {
    observeAndMountRadar(radarChartRef.value)
    radarInstance?.resize()
  }
}

function observeAndMountMonthly(el: HTMLDivElement) {
  chartResizeObserver?.observe(el)
  requestAnimationFrame(() => {
    if (el.clientWidth > 0 && el.clientHeight > 0) {
      mountMonthlyChart(el)
    }
  })
}

function observeAndMountRadar(el: HTMLDivElement) {
  chartResizeObserver?.observe(el)
  requestAnimationFrame(() => {
    if (el.clientWidth > 0 && el.clientHeight > 0) {
      mountRadarChart(el)
    }
  })
}

function handleResize() {
  radarInstance?.resize()
  monthlyInstance?.resize()
  resizeBokehCanvas()
}

function handleKeyShortcuts(ev: KeyboardEvent) {
  if (posterModalOpen.value && ev.code === 'Escape') {
    closePosterModal()
    return
  }
  if (playMode.value !== 'cinema') return
  const tag = (ev.target as HTMLElement | null)?.tagName
  if (tag === 'INPUT' || tag === 'TEXTAREA') return
  if (ev.code === 'Space') {
    ev.preventDefault()
    toggleAutoPlay()
  } else if (ev.code === 'ArrowRight') {
    stepAct(1)
  } else if (ev.code === 'ArrowLeft') {
    stepAct(-1)
  }
}

// ==================== 窗口内全景长卷章节定位与滚动跟随 ====================
function scrollToActInPane(idx: number) {
  scrollActiveIdx.value = idx
  const pane = scrollPaneRef.value
  const target = document.getElementById(`scroll-act-${idx}`)
  if (pane && target) {
    pane.scrollTo({
      top: Math.max(0, target.offsetTop - 12),
      behavior: 'smooth'
    })
  }
}

function onInternalPaneScroll() {
  if (playMode.value !== 'scroll' || !scrollPaneRef.value) return
  const st = scrollPaneRef.value.scrollTop + 140
  for (let i = acts.length - 1; i >= 0; i--) {
    const el = document.getElementById(`scroll-act-${i}`)
    if (el && el.offsetTop <= st) {
      scrollActiveIdx.value = i
      break
    }
  }
}

// ==================== 剧院自动播放导演计时引擎 ====================
function startDirectorLoop() {
  lastTickTime = performance.now()
  const loop = (now: number) => {
    const dt = Math.min(100, now - lastTickTime)
    lastTickTime = now

    if (
      playMode.value === 'cinema' &&
      isPlaying.value &&
      !posterModalOpen.value &&
      report.value &&
      !loading.value
    ) {
      const duration = activeMood.value.durationMs / playbackSpeed.value
      actProgress.value += dt / duration
      if (actProgress.value >= 1) {
        if (currentAct.value < acts.length - 1) {
          slideDirection.value = 'act-forward'
          currentAct.value += 1
          actProgress.value = 0
        } else {
          actProgress.value = 1
          isPlaying.value = false
        }
      }
    }
    directorRafId = requestAnimationFrame(loop)
  }
  directorRafId = requestAnimationFrame(loop)
}

function toggleAutoPlay() {
  if (!isPlaying.value && currentAct.value === acts.length - 1 && actProgress.value >= 1) {
    replayFromStart()
    return
  }
  isPlaying.value = !isPlaying.value
}

function jumpToAct(targetIdx: number, pause = false) {
  const clamped = Math.max(0, Math.min(acts.length - 1, targetIdx))
  slideDirection.value = clamped >= currentAct.value ? 'act-forward' : 'act-backward'
  currentAct.value = clamped
  actProgress.value = 0
  if (pause) {
    isPlaying.value = false
  }
}

function stepAct(delta: number) {
  const next = currentAct.value + delta
  if (next < 0) {
    jumpToAct(0)
  } else if (next >= acts.length) {
    replayFromStart()
  } else {
    jumpToAct(next)
  }
}

function replayFromStart() {
  slideDirection.value = 'act-forward'
  currentAct.value = 0
  actProgress.value = 0
  isPlaying.value = true
}

function cycleSpeed() {
  if (playbackSpeed.value === 1) playbackSpeed.value = 1.5
  else if (playbackSpeed.value === 1.5) playbackSpeed.value = 0.75
  else playbackSpeed.value = 1
}

function switchPlayMode(mode: 'cinema' | 'scroll') {
  playMode.value = mode
  if (mode === 'cinema') {
    actProgress.value = 0
    isPlaying.value = true
  } else {
    scrollActiveIdx.value = currentAct.value
  }
}

// ==================== 60FPS 随幕变色微光散景粒子画布 ====================
let resizeBokehCanvas = () => {}

function initBokehParticles() {
  const canvas = particleCanvasRef.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  if (!ctx) return

  interface BokehDot {
    x: number
    y: number
    r: number
    vx: number
    vy: number
    alpha: number
    phase: number
  }

  const dots: BokehDot[] = Array.from({ length: 42 }, () => ({
    x: Math.random() * 1400,
    y: Math.random() * 900,
    r: 1.2 + Math.random() * 3.2,
    vx: (Math.random() - 0.5) * 0.28,
    vy: -0.14 - Math.random() * 0.28,
    alpha: 0.16 + Math.random() * 0.45,
    phase: Math.random() * Math.PI * 2
  }))

  resizeBokehCanvas = () => {
    const parent = stageRootRef.value
    if (!parent || !canvas) return
    canvas.width = parent.clientWidth
    canvas.height = parent.clientHeight || 800
  }
  resizeBokehCanvas()

  const draw = (t: number) => {
    const w = canvas.width
    const h = canvas.height
    ctx.clearRect(0, 0, w, h)
    const rgb = activeMood.value.particleRgb

    for (const d of dots) {
      d.x += d.vx
      d.y += d.vy
      if (d.y < -10) d.y = h + 10
      if (d.x < -10) d.x = w + 10
      if (d.x > w + 10) d.x = -10

      const twinkle = d.alpha * (0.6 + 0.4 * Math.sin(t * 0.0018 + d.phase))
      ctx.beginPath()
      ctx.arc(d.x, d.y, d.r, 0, Math.PI * 2)
      ctx.fillStyle = `rgba(${rgb}, ${twinkle.toFixed(3)})`
      ctx.fill()
    }
    bokehRafId = requestAnimationFrame(draw)
  }
  bokehRafId = requestAnimationFrame(draw)
}

function onGlobalStageMove(ev: MouseEvent) {
  const el = stageRootRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  el.style.setProperty('--gx', `${ev.clientX - rect.left}px`)
  el.style.setProperty('--gy', `${ev.clientY - rect.top}px`)
}

function onHoloTilt(ev: MouseEvent) {
  const card = ev.currentTarget as HTMLElement | null
  if (!card) return
  const rect = card.getBoundingClientRect()
  const px = (ev.clientX - rect.left) / rect.width
  const py = (ev.clientY - rect.top) / rect.height
  const rx = ((0.5 - py) * 9).toFixed(2)
  const ry = ((px - 0.5) * 11).toFixed(2)
  card.style.setProperty('--rx', `${rx}deg`)
  card.style.setProperty('--ry', `${ry}deg`)
  card.style.setProperty('--fx', `${(px * 100).toFixed(1)}%`)
  card.style.setProperty('--fy', `${(py * 100).toFixed(1)}%`)
}

function resetHoloTilt(ev: MouseEvent) {
  const card = ev.currentTarget as HTMLElement | null
  if (!card) return
  card.style.setProperty('--rx', '0deg')
  card.style.setProperty('--ry', '0deg')
}

function startNumberAnimations() {
  if (countRafId) cancelAnimationFrame(countRafId)
  const m = metrics.value
  const targets = {
    enrolledDays: m.enrolledDays || 0,
    scoreTotal: Number(m.scoreTotal || 0),
    classPercentile: m.classPercentile ?? 68,
    totalWordCount: m.totalWordCount || 0,
    dailyLogCount: m.dailyLogCount || 0,
    eventSignupCount: m.eventSignupCount || 0,
    totalPhotoCount: m.totalPhotoCount || 0,
    learnedResourceCount: m.learnedResourceCount || 0,
    valueAddedCount: m.valueAddedCount || 0,
    discussionLikeTotal: m.discussionLikeTotal || 0
  }

  const duration = 860
  const start = performance.now()
  const tick = (now: number) => {
    const t = Math.min(1, (now - start) / duration)
    const ease = 1 - Math.pow(1 - t, 4)

    anim.enrolledDays = Math.round(targets.enrolledDays * ease)
    anim.scoreTotal = Number((targets.scoreTotal * ease).toFixed(1))
    anim.classPercentile = Math.round(targets.classPercentile * ease)
    anim.totalWordCount = Math.round(targets.totalWordCount * ease)
    anim.dailyLogCount = Math.round(targets.dailyLogCount * ease)
    anim.eventSignupCount = Math.round(targets.eventSignupCount * ease)
    anim.totalPhotoCount = Math.round(targets.totalPhotoCount * ease)
    anim.learnedResourceCount = Math.round(targets.learnedResourceCount * ease)
    anim.valueAddedCount = Math.round(targets.valueAddedCount * ease)
    anim.discussionLikeTotal = Math.round(targets.discussionLikeTotal * ease)

    if (t < 1) {
      countRafId = requestAnimationFrame(tick)
    }
  }
  countRafId = requestAnimationFrame(tick)
}

async function loadReport() {
  loading.value = true
  try {
    report.value = await annualReportApi.getReport(selectedYear.value)
    currentAct.value = 0
    actProgress.value = 0
    isPlaying.value = true
    await nextTick()
    startNumberAnimations()
    if (monthlyChartRef.value) observeAndMountMonthly(monthlyChartRef.value)
    if (radarChartRef.value) observeAndMountRadar(radarChartRef.value)
  } finally {
    loading.value = false
  }
}

async function handleRegenerate() {
  regenerating.value = true
  try {
    report.value = await annualReportApi.generateReport(selectedYear.value)
    notifySuccess('已重新聚合并同步本学年最新成长档案')
    actProgress.value = 0
    await nextTick()
    startNumberAnimations()
    if (monthlyChartRef.value) mountMonthlyChart(monthlyChartRef.value)
    if (radarChartRef.value) mountRadarChart(radarChartRef.value)
  } finally {
    regenerating.value = false
  }
}

// ==================== 图 1 修复：十二月脉搏双轴 ECharts 渲染 ====================
function mountMonthlyChart(el: HTMLDivElement) {
  if (monthlyInstance && monthlyInstance.getDom() !== el) {
    monthlyInstance.dispose()
    monthlyInstance = null
  }
  if (!monthlyInstance) {
    monthlyInstance = echarts.init(el)
  }

  const timeline =
    metrics.value.monthlyTimeline && metrics.value.monthlyTimeline.length
      ? metrics.value.monthlyTimeline
      : [
          { month: '9月', fullMonth: '2026-09', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '10月', fullMonth: '2026-10', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '11月', fullMonth: '2026-11', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '12月', fullMonth: '2026-12', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '1月', fullMonth: '2027-01', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '2月', fullMonth: '2027-02', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '3月', fullMonth: '2027-03', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '4月', fullMonth: '2027-04', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '5月', fullMonth: '2027-05', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '6月', fullMonth: '2027-06', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '7月', fullMonth: '2027-07', actionCount: 0, wordCount: 0, photoCount: 0 },
          { month: '8月', fullMonth: '2027-08', actionCount: 0, wordCount: 0, photoCount: 0 }
        ]

  monthlyInstance.setOption(
    {
      animationDuration: 950,
      animationEasing: 'cubicOut',
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(6, 18, 20, 0.94)',
        borderColor: 'rgba(52, 211, 153, 0.5)',
        textStyle: { color: '#f1f5f9', fontSize: 12.5 }
      },
      legend: {
        top: 2,
        right: 8,
        textStyle: { color: '#e2e8f0', fontSize: 12 },
        data: ['撰写字数', '实践行动频次']
      },
      grid: { top: 42, left: 52, right: 46, bottom: 30 },
      xAxis: {
        type: 'category',
        data: timeline.map((t) => t.month),
        axisLine: { lineStyle: { color: 'rgba(255, 255, 255, 0.22)' } },
        axisLabel: { color: '#cbd5e1', fontSize: 12 }
      },
      yAxis: [
        {
          type: 'value',
          name: '字数',
          minInterval: 10,
          nameTextStyle: { color: '#94a3b8', fontSize: 11 },
          splitLine: { lineStyle: { color: 'rgba(255, 255, 255, 0.09)', type: 'dashed' } },
          axisLabel: { color: '#cbd5e1', fontSize: 11 }
        },
        {
          type: 'value',
          name: '频次',
          minInterval: 1,
          nameTextStyle: { color: '#fde68a', fontSize: 11 },
          splitLine: { show: false },
          axisLabel: { color: '#fde68a', fontSize: 11 }
        }
      ],
      series: [
        {
          name: '撰写字数',
          type: 'bar',
          barMaxWidth: 24,
          showBackground: true,
          backgroundStyle: {
            color: 'rgba(255, 255, 255, 0.04)',
            borderRadius: [6, 6, 0, 0]
          },
          data: timeline.map((t) => t.wordCount),
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#34d399' },
              { offset: 1, color: 'rgba(16, 185, 129, 0.25)' }
            ])
          }
        },
        {
          name: '实践行动频次',
          type: 'line',
          yAxisIndex: 1,
          smooth: 0.38,
          symbol: 'circle',
          symbolSize: 8,
          data: timeline.map((t) => t.actionCount),
          lineStyle: { color: '#f3ce7a', width: 2.8 },
          itemStyle: { color: '#fde68a', borderColor: '#051517', borderWidth: 2 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(243, 206, 122, 0.3)' },
              { offset: 1, color: 'rgba(243, 206, 122, 0.02)' }
            ])
          }
        }
      ]
    },
    true
  )
  monthlyInstance.resize()
}

// ==================== 图 2 修复：五维个人 vs 班级双多边形雷达渲染 ====================
function mountRadarChart(el: HTMLDivElement) {
  if (radarInstance && radarInstance.getDom() !== el) {
    radarInstance.dispose()
    radarInstance = null
  }
  if (!radarInstance) {
    radarInstance = echarts.init(el)
  }

  const dims =
    metrics.value.radarDimensions && metrics.value.radarDimensions.length
      ? metrics.value.radarDimensions
      : [
          { name: '理论修养', percent: 20, classAvgPercent: 35, score: 6, maxScore: 30 },
          { name: '日常劳动', percent: 0, classAvgPercent: 35, score: 0, maxScore: 10 },
          { name: '服务担当', percent: 60, classAvgPercent: 35, score: 6, maxScore: 10 },
          { name: '专业实务', percent: 0, classAvgPercent: 35, score: 0, maxScore: 30 },
          { name: '个人增值', percent: 0, classAvgPercent: 25, score: 0, maxScore: 20 }
        ]

  radarInstance.setOption(
    {
      animationDuration: 1000,
      animationEasing: 'cubicOut',
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(14, 8, 28, 0.94)',
        borderColor: 'rgba(192, 132, 252, 0.5)',
        textStyle: { color: '#f8fafc', fontSize: 12.5 }
      },
      radar: {
        center: ['50%', '52%'],
        radius: '66%',
        indicator: dims.map((d) => ({ name: `${d.name}\n${d.percent}%`, max: 100 })),
        axisName: {
          color: '#f1f5f9',
          fontWeight: 600,
          fontSize: 12.5,
          lineHeight: 17
        },
        splitNumber: 4,
        splitLine: { lineStyle: { color: 'rgba(255, 255, 255, 0.16)' } },
        splitArea: {
          areaStyle: {
            color: ['rgba(139, 92, 246, 0.12)', 'rgba(15, 23, 42, 0.24)']
          }
        },
        axisLine: { lineStyle: { color: 'rgba(255, 255, 255, 0.2)' } }
      },
      series: [
        {
          type: 'radar',
          data: [
            {
              value: dims.map((d) => d.classAvgPercent ?? 75),
              name: '本班平均基准 (%)',
              symbol: 'circle',
              symbolSize: 6,
              lineStyle: { color: '#f3ce7a', width: 2.2, type: 'dashed' },
              itemStyle: { color: '#f3ce7a' },
              areaStyle: { color: 'rgba(243, 206, 122, 0.14)' }
            },
            {
              value: dims.map((d) => Math.max(4, d.percent)),
              name: '个人修养达成率 (%)',
              symbol: 'circle',
              symbolSize: 8,
              lineStyle: { color: '#d8b4fe', width: 3 },
              itemStyle: { color: '#f5d0fe', borderColor: '#7e22ce', borderWidth: 2 },
              areaStyle: { color: 'rgba(192, 132, 252, 0.36)' }
            }
          ]
        }
      ]
    },
    true
  )
  radarInstance.resize()
}

function rarityLabel(rarity: 'LEGENDARY' | 'EPIC' | 'RARE'): string {
  if (rarity === 'LEGENDARY') return '传说典藏'
  if (rarity === 'EPIC') return '史诗荣光'
  return '稀有印记'
}

function formatDelta(personal: number, classAvg: number): string {
  const diff = personal - classAvg
  if (diff > 0) return `+${diff}% 领先班均`
  if (diff === 0) return '持平班均'
  return `${diff}%`
}

function openImageViewer(urls: string[], index: number) {
  if (!urls.length) return
  wasPlayingBeforeModal = isPlaying.value
  isPlaying.value = false
  if (isMobile.value) {
    showImagePreview({
      images: urls,
      startPosition: index,
      closeable: true,
      onClose: () => {
        if (wasPlayingBeforeModal) isPlaying.value = true
      }
    })
  } else {
    viewerUrls.value = urls
    viewerIndex.value = index
    pcViewerVisible.value = true
  }
}

function onCloseLightbox() {
  pcViewerVisible.value = false
  if (wasPlayingBeforeModal) {
    isPlaying.value = true
  }
}

// ==================== 窗口内嵌黑金长图预览与下载 ====================
async function handleOpenPosterPreview() {
  if (!report.value) return
  generatingPoster.value = true
  try {
    const blob = await renderCollectorPosterPngBlob(report.value)
    latestPosterBlob = blob
    if (posterPreviewUrl.value) {
      URL.revokeObjectURL(posterPreviewUrl.value)
    }
    posterPreviewUrl.value = URL.createObjectURL(blob)
    wasPlayingBeforeModal = isPlaying.value
    isPlaying.value = false
    posterModalOpen.value = true
  } finally {
    generatingPoster.value = false
  }
}

function triggerPosterFileSave() {
  if (!report.value || !posterPreviewUrl.value) return
  const fileName = `${report.value.username}_${report.value.realName}_${report.value.yearLabel}_年度劳动成长典藏报告.png`
  const a = document.createElement('a')
  a.href = posterPreviewUrl.value
  a.download = fileName
  document.body.appendChild(a)
  a.click()
  a.remove()
  notifySuccess('高清黑金长图已保存至本地下载目录')
}

function closePosterModal() {
  posterModalOpen.value = false
  if (wasPlayingBeforeModal && playMode.value === 'cinema') {
    isPlaying.value = true
  }
}

async function handleDownloadPoster(alsoUploadArchive: boolean) {
  if (!report.value) return
  if (alsoUploadArchive) {
    archivingPoster.value = true
  } else {
    generatingPoster.value = true
  }

  try {
    const blob = latestPosterBlob || (await renderCollectorPosterPngBlob(report.value))
    latestPosterBlob = blob
    const fileName = `${report.value.username}_${report.value.realName}_${report.value.yearLabel}_年度劳动成长典藏报告.png`

    if (!alsoUploadArchive) {
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = fileName
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
      notifySuccess('黑金典藏版年度成长长图 (PNG) 已生成下载')
    } else {
      const file = new File([blob], fileName, { type: 'image/png' })
      const uploaded = await fileApi.upload(file, 'annual_poster')
      report.value = await annualReportApi.savePoster(report.value.yearLabel, uploaded.url)
      notifySuccess('黑金典藏长图已同步归档至云端存储')
    }
  } finally {
    generatingPoster.value = false
    archivingPoster.value = false
  }
}

function renderCollectorPosterPngBlob(rep: AnnualReportData): Promise<Blob> {
  const W = 820
  const H = 1820
  const dpr = 2
  const canvas = document.createElement('canvas')
  canvas.width = W * dpr
  canvas.height = H * dpr
  const ctx = canvas.getContext('2d')!
  ctx.scale(dpr, dpr)

  const m = rep.metrics
  const fontBase = '"PingFang SC", "Microsoft YaHei", sans-serif'

  const bg = ctx.createLinearGradient(0, 0, 0, H)
  bg.addColorStop(0, '#070912')
  bg.addColorStop(0.45, '#0c1326')
  bg.addColorStop(1, '#070a14')
  ctx.fillStyle = bg
  ctx.fillRect(0, 0, W, H)

  const glow1 = ctx.createRadialGradient(140, 120, 10, 140, 120, 340)
  glow1.addColorStop(0, 'rgba(243, 206, 122, 0.24)')
  glow1.addColorStop(1, 'rgba(243, 206, 122, 0)')
  ctx.fillStyle = glow1
  ctx.fillRect(0, 0, W, 480)

  const glow2 = ctx.createRadialGradient(690, 180, 10, 690, 180, 320)
  glow2.addColorStop(0, 'rgba(99, 102, 241, 0.22)')
  glow2.addColorStop(1, 'rgba(99, 102, 241, 0)')
  ctx.fillStyle = glow2
  ctx.fillRect(0, 0, W, 480)

  ctx.fillStyle = '#f3ce7a'
  ctx.font = `600 17px ${fontBase}`
  ctx.fillText(`SDUPSL CINEMA REPLAY · 山东政法学院 ${rep.yearLabel} 学年`, 48, 64)

  ctx.fillStyle = '#ffffff'
  ctx.font = `bold 38px ${fontBase}`
  ctx.fillText(`${rep.realName} · 年度劳动成长典藏`, 48, 120)

  ctx.fillStyle = '#94a3b8'
  ctx.font = `18px ${fontBase}`
  ctx.fillText(
    `${rep.deptName || '山东政法学院'} · ${rep.className || ''} · 学号 ${rep.username} · 同行第 ${m.enrolledDays} 天`,
    48,
    156
  )

  drawRoundedRect(ctx, W - 226, 54, 178, 114, 16, 'rgba(243, 206, 122, 0.12)', 'rgba(243, 206, 122, 0.55)')
  ctx.fillStyle = '#f3ce7a'
  ctx.textAlign = 'center'
  ctx.font = `bold 42px ${fontBase}`
  ctx.fillText(m.rankTier || 'A', W - 137, 108)
  ctx.fillStyle = '#fde68a'
  ctx.font = `600 15px ${fontBase}`
  ctx.fillText(`超越本班 ${m.classPercentile ?? 68}% 同学`, W - 137, 146)
  ctx.textAlign = 'left'

  drawRoundedRect(ctx, 40, 194, W - 80, 268, 18, 'rgba(15, 23, 42, 0.84)', 'rgba(255, 255, 255, 0.14)')
  ctx.fillStyle = '#f3ce7a'
  ctx.font = `bold 19px ${fontBase}`
  ctx.fillText('I · 知行量级遥测', 66, 232)

  const kpis = [
    { val: `${Number(m.scoreTotal).toFixed(1)} 分`, lbl: `综合评定 (班均 ${Number(m.classAvgScore ?? 78).toFixed(1)})` },
    { val: m.totalWordCount.toLocaleString(), lbl: '全年撰写感悟总字数' },
    { val: `${m.dailyLogCount} 篇`, lbl: `平时记录 (${m.stageUpdateTotal ?? 0}次追加)` },
    { val: `${m.eventSignupCount} 场`, lbl: '参与校内实践活动' },
    { val: `${m.totalPhotoCount} 帧`, lbl: '定格现场实拍影像' },
    { val: `${m.learnedResourceCount} 份`, lbl: '修读课程学习资源' },
    { val: `${m.valueAddedCount} 项`, lbl: '个人增值认证成果' },
    { val: `${m.unlockedAchievementCount ?? 0} 枚`, lbl: '点亮全息荣誉徽章' }
  ]
  kpis.forEach((k, idx) => {
    const col = idx % 4
    const row = Math.floor(idx / 4)
    const bx = 64 + col * 176
    const by = 252 + row * 96
    drawRoundedRect(ctx, bx, by, 164, 82, 12, 'rgba(30, 41, 59, 0.65)', 'rgba(255, 255, 255, 0.1)')
    ctx.fillStyle = '#f8fafc'
    ctx.font = `bold 24px ${fontBase}`
    ctx.fillText(k.val, bx + 14, by + 38)
    ctx.fillStyle = '#94a3b8'
    ctx.font = `13px ${fontBase}`
    ctx.fillText(k.lbl, bx + 14, by + 64)
  })

  drawRoundedRect(ctx, 40, 482, W - 80, 388, 18, 'rgba(15, 23, 42, 0.84)', 'rgba(255, 255, 255, 0.14)')
  ctx.fillStyle = '#c084fc'
  ctx.font = `bold 19px ${fontBase}`
  ctx.fillText('II · 五维修养棱镜（紫：个人达成 / 金：班级基准）', 66, 520)

  const cx = 238
  const cy = 695
  const maxR = 116
  const dims = m.radarDimensions.length
    ? m.radarDimensions
    : [
        { name: '理论修养', percent: 20, classAvgPercent: 35, score: 6, maxScore: 30 },
        { name: '日常劳动', percent: 0, classAvgPercent: 35, score: 0, maxScore: 10 },
        { name: '服务担当', percent: 60, classAvgPercent: 35, score: 6, maxScore: 10 },
        { name: '专业实务', percent: 0, classAvgPercent: 35, score: 0, maxScore: 30 },
        { name: '个人增值', percent: 0, classAvgPercent: 25, score: 0, maxScore: 20 }
      ]

  for (let level = 1; level <= 4; level++) {
    const r = (maxR * level) / 4
    ctx.beginPath()
    for (let i = 0; i < 5; i++) {
      const ang = -Math.PI / 2 + (i * 2 * Math.PI) / 5
      const px = cx + r * Math.cos(ang)
      const py = cy + r * Math.sin(ang)
      if (i === 0) ctx.moveTo(px, py)
      else ctx.lineTo(px, py)
    }
    ctx.closePath()
    ctx.strokeStyle = 'rgba(148, 163, 184, 0.22)'
    ctx.lineWidth = 1
    ctx.stroke()
  }

  ctx.beginPath()
  dims.forEach((d, i) => {
    const r = (maxR * Math.max(10, d.classAvgPercent ?? 75)) / 100
    const ang = -Math.PI / 2 + (i * 2 * Math.PI) / 5
    const px = cx + r * Math.cos(ang)
    const py = cy + r * Math.sin(ang)
    if (i === 0) ctx.moveTo(px, py)
    else ctx.lineTo(px, py)
  })
  ctx.closePath()
  ctx.strokeStyle = '#f3ce7a'
  ctx.lineWidth = 2
  ctx.stroke()

  ctx.beginPath()
  dims.forEach((d, i) => {
    const r = (maxR * Math.max(8, d.percent)) / 100
    const ang = -Math.PI / 2 + (i * 2 * Math.PI) / 5
    const px = cx + r * Math.cos(ang)
    const py = cy + r * Math.sin(ang)
    if (i === 0) ctx.moveTo(px, py)
    else ctx.lineTo(px, py)
  })
  ctx.closePath()
  ctx.fillStyle = 'rgba(192, 132, 252, 0.28)'
  ctx.fill()
  ctx.strokeStyle = '#c084fc'
  ctx.lineWidth = 2.6
  ctx.stroke()

  ctx.fillStyle = '#e2e8f0'
  ctx.font = `600 14px ${fontBase}`
  dims.forEach((d, i) => {
    const ang = -Math.PI / 2 + (i * 2 * Math.PI) / 5
    const lx = cx + (maxR + 34) * Math.cos(ang)
    const ly = cy + (maxR + 26) * Math.sin(ang)
    ctx.textAlign = 'center'
    ctx.fillText(`${d.name} ${d.percent}%`, lx, ly)
  })
  ctx.textAlign = 'left'

  ctx.fillStyle = '#f3ce7a'
  ctx.font = `bold 18px ${fontBase}`
  ctx.fillText('年度荣誉称号', 446, 566)
  ;(m.honorTags || []).slice(0, 3).forEach((tag, idx) => {
    const ty = 584 + idx * 46
    drawRoundedRect(ctx, 446, ty, 294, 36, 18, 'rgba(243, 206, 122, 0.14)', 'rgba(243, 206, 122, 0.45)')
    ctx.fillStyle = '#fde68a'
    ctx.font = `600 16px ${fontBase}`
    ctx.fillText(`✦  ${tag}`, 468, ty + 24)
  })

  if (m.signatureStory) {
    drawRoundedRect(ctx, 446, 734, 298, 110, 12, 'rgba(30, 41, 59, 0.7)', 'rgba(251, 113, 133, 0.32)')
    ctx.fillStyle = '#fb7185'
    ctx.font = `600 13px ${fontBase}`
    ctx.fillText(`年度代表作 · ${m.signatureStory.wordCount} 字`, 462, 760)
    ctx.fillStyle = '#f8fafc'
    ctx.font = `bold 16px ${fontBase}`
    drawWrappedText(ctx, `《${m.signatureStory.title}》`, 462, 788, 266, 24, 2)
  }

  drawRoundedRect(ctx, 40, 890, W - 80, 370, 18, 'rgba(15, 23, 42, 0.84)', 'rgba(255, 255, 255, 0.14)')
  ctx.fillStyle = '#34d399'
  ctx.font = `bold 19px ${fontBase}`
  ctx.fillText(
    `III · 十二月脉搏与全息成就（活跃 ${m.activeMonthsCount ?? 1} 个月${m.peakMonth ? ` · 峰值 ${m.peakMonth}` : ''}）`,
    66,
    928
  )

  const months = m.monthlyTimeline || []
  if (months.length > 0) {
    const maxW = Math.max(50, ...months.map((x) => x.wordCount))
    months.forEach((mt, i) => {
      const bx = 70 + i * 57
      const barH = Math.max(6, Math.round((mt.wordCount / maxW) * 86))
      const by = 1044 - barH
      drawRoundedRect(
        ctx,
        bx,
        by,
        34,
        barH,
        6,
        mt.wordCount > 0 ? 'rgba(52, 211, 153, 0.85)' : 'rgba(51, 65, 85, 0.5)'
      )
      ctx.fillStyle = '#94a3b8'
      ctx.font = `12px ${fontBase}`
      ctx.textAlign = 'center'
      ctx.fillText(mt.month, bx + 17, 1066)
    })
    ctx.textAlign = 'left'
  }

  const displayBadges = (m.achievements || []).slice(0, 4)
  displayBadges.forEach((ach, idx) => {
    const col = idx % 2
    const row = Math.floor(idx / 2)
    const ax = 66 + col * 348
    const ay = 1090 + row * 78
    drawRoundedRect(
      ctx,
      ax,
      ay,
      336,
      66,
      12,
      'rgba(30, 41, 59, 0.75)',
      ach.unlocked ? 'rgba(243, 206, 122, 0.45)' : 'rgba(148, 163, 184, 0.25)'
    )
    ctx.fillStyle = ach.unlocked ? '#fde68a' : '#cbd5e1'
    ctx.font = `bold 16px ${fontBase}`
    ctx.fillText(`${ach.unlocked ? '✦' : '◇'} ${ach.title}`, ax + 16, ay + 28)
    ctx.fillStyle = '#94a3b8'
    ctx.font = `13px ${fontBase}`
    ctx.fillText(`${ach.progressText} · 全校 ${ach.globalUnlockRate}% 拥有`, ax + 16, ay + 52)
  })

  drawRoundedRect(ctx, 40, 1280, W - 80, 456, 18, 'rgba(15, 23, 42, 0.88)', 'rgba(243, 206, 122, 0.34)')
  ctx.fillStyle = '#f3ce7a'
  ctx.font = `bold 19px ${fontBase}`
  ctx.fillText('IV · 师长朱印评鉴与年度结语', 66, 1318)

  drawRoundedRect(ctx, 66, 1340, W - 132, 166, 14, 'rgba(127, 29, 29, 0.24)', 'rgba(248, 113, 113, 0.4)')
  ctx.fillStyle = '#fca5a5'
  ctx.font = `bold 16px ${fontBase}`
  ctx.fillText('师长档案评语', 88, 1372)
  ctx.fillStyle = '#f8fafc'
  ctx.font = `18px "Songti SC", "STSong", ${fontBase}`
  drawWrappedText(ctx, rep.teacherQuote || '', 88, 1406, W - 176, 28, 3)

  ctx.fillStyle = '#f3ce7a'
  ctx.font = `bold 16px ${fontBase}`
  ctx.fillText('年度成长结语', 66, 1544)
  ctx.fillStyle = '#cbd5e1'
  ctx.font = `17.5px ${fontBase}`
  drawWrappedText(ctx, rep.summaryText || '', 66, 1578, W - 132, 28, 4)

  ctx.fillStyle = '#64748b'
  ctx.font = `15px ${fontBase}`
  ctx.textAlign = 'center'
  ctx.fillText('山东政法学院 · 大学生劳动教育修养评价与实践管理平台 · 典藏印记', W / 2, H - 36)
  ctx.textAlign = 'left'

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (blob) resolve(blob)
      else reject(new Error('Canvas 生成 PNG 失败'))
    }, 'image/png')
  })
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number,
  fill: string,
  stroke?: string
) {
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.lineTo(x + w - r, y)
  ctx.quadraticCurveTo(x + w, y, x + w, y + r)
  ctx.lineTo(x + w, y + h - r)
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h)
  ctx.lineTo(x + r, y + h)
  ctx.quadraticCurveTo(x, y + h, x, y + h - r)
  ctx.lineTo(x, y + r)
  ctx.quadraticCurveTo(x, y, x + r, y)
  ctx.closePath()
  ctx.fillStyle = fill
  ctx.fill()
  if (stroke) {
    ctx.strokeStyle = stroke
    ctx.lineWidth = 1.2
    ctx.stroke()
  }
}

function drawWrappedText(
  ctx: CanvasRenderingContext2D,
  text: string,
  x: number,
  y: number,
  maxWidth: number,
  lineHeight: number,
  maxLines: number
) {
  const chars = Array.from(text)
  let line = ''
  let lineCount = 0
  for (let i = 0; i < chars.length; i++) {
    const testLine = line + chars[i]
    if (ctx.measureText(testLine).width > maxWidth && line.length > 0) {
      lineCount++
      if (lineCount >= maxLines) {
        ctx.fillText(line.slice(0, -1) + '…', x, y + (lineCount - 1) * lineHeight)
        return
      }
      ctx.fillText(line, x, y + (lineCount - 1) * lineHeight)
      line = chars[i]
    } else {
      line = testLine
    }
  }
  if (line && lineCount < maxLines) {
    ctx.fillText(line, x, y + lineCount * lineHeight)
  }
}
</script>

<style scoped>
/* ==========================================================================
   窗口严格锁定版年度放映厅 — 左侧平台标题栏与顶栏永远不动
   ========================================================================== */
.cinema-stage {
  position: relative;
  flex: 1;
  height: calc(100vh - 92px);
  max-height: calc(100vh - 92px);
  border-radius: 22px;
  overflow: hidden;
  background-color: var(--act-bg, #070912);
  color: #f8fafc;
  padding: 16px 22px 16px;
  display: flex;
  flex-direction: column;
  transition: background-color 1.2s cubic-bezier(0.22, 1, 0.36, 1);
  box-shadow:
    0 24px 64px -14px rgba(0, 0, 0, 0.62),
    inset 0 1px 0 rgba(255, 255, 255, 0.14);
  isolation: isolate;
}

@media (max-width: 767px) {
  .cinema-stage {
    height: calc(100vh - 128px);
    max-height: calc(100vh - 128px);
    padding: 12px 12px 14px;
    border-radius: 16px;
  }
}

.cinema-stage::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(
    560px circle at var(--gx, 50%) var(--gy, 35%),
    rgba(255, 255, 255, 0.045),
    transparent 65%
  );
  pointer-events: none;
  z-index: 1;
}

/* 动态流体变色极光层 */
.cosmos-backdrop {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;
}

.chameleon-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(110px);
  transition: background 1.35s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform, background;
}

.orb-a {
  width: 620px;
  height: 620px;
  top: -180px;
  left: -100px;
  background: radial-gradient(circle, var(--act-orb-a), transparent 70%);
  animation: orbDrift1 16s ease-in-out infinite alternate;
}

.orb-b {
  width: 560px;
  height: 560px;
  top: 15%;
  right: -140px;
  background: radial-gradient(circle, var(--act-orb-b), transparent 70%);
  animation: orbDrift2 20s ease-in-out infinite alternate;
}

.orb-c {
  width: 640px;
  height: 640px;
  bottom: -220px;
  left: 28%;
  background: radial-gradient(circle, var(--act-orb-c), transparent 70%);
  animation: orbDrift1 24s ease-in-out infinite alternate-reverse;
}

@keyframes orbDrift1 {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(60px, 38px, 0) scale(1.12);
  }
}

@keyframes orbDrift2 {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(-55px, 44px, 0) scale(1.1);
  }
}

.bokeh-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  opacity: 0.85;
}

.fine-noise-veil {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.055) 1px, transparent 0);
  background-size: 28px 28px;
  mask-image: radial-gradient(ellipse at center, rgba(0, 0, 0, 0.7), transparent 85%);
}

/* ==================== 顶部固定剧院控制栏 ==================== */
.theater-chrome {
  position: relative;
  z-index: 20;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 14px;
}

.story-progress-rail {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8px;
}

.story-seg {
  border: none;
  background: transparent;
  padding: 2px 0;
  cursor: pointer;
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.seg-track {
  position: relative;
  display: block;
  width: 100%;
  height: 3.5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.14);
  overflow: hidden;
}

.seg-fill {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: var(--act-accent);
  box-shadow: 0 0 12px var(--act-accent);
  transition: background-color 0.8s ease;
}

.seg-caption {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.44);
  font-weight: 500;
  letter-spacing: 0.04em;
  transition: color 0.25s ease;
}

.story-seg.active .seg-caption,
.story-seg:hover .seg-caption {
  color: var(--act-accent);
  font-weight: 700;
}

.story-seg.done .seg-caption {
  color: rgba(255, 255, 255, 0.72);
}

.chrome-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  padding: 8px 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(22px) saturate(160%);
  -webkit-backdrop-filter: blur(22px) saturate(160%);
  border: 1px solid rgba(255, 255, 255, 0.11);
}

.cb-left,
.cb-right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.live-beacon {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--act-accent);
  box-shadow: 0 0 14px var(--act-accent);
  animation: beaconPulse 2s ease-in-out infinite;
}

.live-beacon.paused {
  animation: none;
  opacity: 0.45;
}

@keyframes beaconPulse {
  0%,
  100% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(1.35);
    opacity: 0.6;
  }
}

.brand-mark {
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #f1f5f9;
}

:deep(.cinema-year-select .el-select__wrapper) {
  background: rgba(255, 255, 255, 0.07) !important;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.16) inset !important;
  border-radius: 999px;
}

:deep(.cinema-year-select .el-select__selected-item) {
  color: #ffffff !important;
  font-weight: 600;
}

.mode-pill-switch {
  display: inline-flex;
  padding: 3px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.35);
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.mode-pill-switch button {
  border: none;
  background: transparent;
  color: rgba(255, 255, 255, 0.62);
  font-size: 12px;
  font-weight: 600;
  padding: 5px 13px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.22s ease;
}

.mode-pill-switch button.active {
  background: rgba(255, 255, 255, 0.18);
  color: #ffffff;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.25);
}

.glass-action-btn {
  border-radius: 999px;
  padding: 5px 13px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.16);
  color: #f1f5f9;
  transition: all 0.22s ease;
}

.glass-action-btn:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.15);
  transform: translateY(-1px);
}

.glass-action-btn.luxe-gold {
  background: linear-gradient(135deg, #f6d889 0%, #c89535 100%);
  border: none;
  color: #0b0f19;
  box-shadow: 0 6px 20px rgba(243, 206, 122, 0.32);
}

/* ==================== 窗口内锁定滚动容器 + 长卷左侧固定章节栏 ==================== */
.stage-window-body {
  position: relative;
  z-index: 10;
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 18px;
  overflow: hidden;
}

.pinned-chapter-rail {
  width: 158px;
  flex-shrink: 0;
  padding: 14px 10px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.045);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-self: flex-start;
}

.pcr-head {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: rgba(255, 255, 255, 0.45);
  padding: 2px 10px 8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  margin-bottom: 4px;
}

.pcr-item {
  border: none;
  background: transparent;
  color: rgba(255, 255, 255, 0.62);
  padding: 8px 10px;
  border-radius: 10px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 12.5px;
  text-align: left;
  transition: all 0.2s ease;
}

.pcr-item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #ffffff;
}

.pcr-item.active {
  background: var(--act-accent-soft);
  color: var(--act-accent);
  font-weight: 700;
  box-shadow: inset 2px 0 0 var(--act-accent);
}

.pcr-roman {
  width: 22px;
  font-size: 11px;
  opacity: 0.8;
}

.acts-viewport {
  flex: 1;
  min-width: 0;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 4px 6px 62px 2px;
  scroll-behavior: smooth;
}

.acts-viewport.is-scroll-pane {
  padding-bottom: 28px;
}

.acts-wrapper {
  max-width: 1160px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 48px;
}

/* ==================== 窗口内嵌黑金长图预览弹窗 ==================== */
.in-stage-poster-modal {
  position: absolute;
  inset: 0;
  z-index: 50;
  background: rgba(4, 7, 15, 0.84);
  backdrop-filter: blur(22px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 22px;
}

.poster-modal-box {
  width: 100%;
  max-width: 880px;
  height: 100%;
  background: rgba(12, 18, 34, 0.92);
  border: 1px solid rgba(243, 206, 122, 0.35);
  border-radius: 20px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-shadow: 0 28px 80px rgba(0, 0, 0, 0.75);
}

.pm-toolbar {
  flex-shrink: 0;
  padding: 12px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.pm-toolbar strong {
  color: #f3ce7a;
  font-size: 14.5px;
}

.pm-sub {
  margin-left: 10px;
  font-size: 12px;
  color: #94a3b8;
}

.pm-actions {
  display: flex;
  gap: 8px;
}

.pm-scroll-canvas {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 18px;
  display: flex;
  justify-content: center;
}

.pm-img {
  width: 100%;
  max-width: 660px;
  height: auto;
  border-radius: 14px;
  box-shadow: 0 18px 50px rgba(0, 0, 0, 0.65);
  align-self: flex-start;
}

.poster-fade-enter-active,
.poster-fade-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}

.poster-fade-enter-from,
.poster-fade-leave-to {
  opacity: 0;
  transform: scale(0.98);
}

/* ==================== 剧院幕次切换景深过渡 ==================== */
.act-forward-enter-active,
.act-backward-enter-active {
  transition:
    opacity 0.44s cubic-bezier(0.16, 1, 0.3, 1),
    transform 0.48s cubic-bezier(0.16, 1, 0.3, 1);
}

.act-forward-leave-active,
.act-backward-leave-active {
  transition:
    opacity 0.2s cubic-bezier(0.4, 0, 1, 1),
    transform 0.2s cubic-bezier(0.4, 0, 1, 1);
}

.act-forward-enter-from {
  opacity: 0;
  transform: translateY(16px) scale(0.985);
}

.act-forward-leave-to {
  opacity: 0;
  transform: translateY(-12px) scale(1.008);
}

.act-backward-enter-from {
  opacity: 0;
  transform: translateY(-16px) scale(0.985);
}

.act-backward-leave-to {
  opacity: 0;
  transform: translateY(12px) scale(1.008);
}

@keyframes staggerUp {
  from {
    opacity: 0;
    transform: translateY(16px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.stagger-1 {
  animation: staggerUp 0.55s cubic-bezier(0.16, 1, 0.3, 1) 0.04s both;
}
.stagger-2 {
  animation: staggerUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.12s both;
}
.stagger-3 {
  animation: staggerUp 0.65s cubic-bezier(0.16, 1, 0.3, 1) 0.2s both;
}
.stagger-4 {
  animation: staggerUp 0.7s cubic-bezier(0.16, 1, 0.3, 1) 0.28s both;
}

.scene-heading {
  margin-bottom: 18px;
}

.scene-heading.row-between {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 14px;
}

.act-pill {
  display: inline-flex;
  align-items: center;
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.15em;
  color: var(--act-accent);
  background: var(--act-accent-soft);
  border: 1px solid rgba(255, 255, 255, 0.16);
  box-shadow: 0 0 20px var(--act-accent-soft);
}

.scene-heading h2 {
  margin: 8px 0 0;
  font-size: clamp(21px, 2.4vw, 30px);
  font-weight: 800;
  letter-spacing: -0.02em;
  background: linear-gradient(180deg, #ffffff 30%, rgba(255, 255, 255, 0.74) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.conic-beam-card {
  position: relative;
  border-radius: 22px;
  background: rgba(18, 22, 36, 0.56);
  backdrop-filter: blur(26px) saturate(170%);
  -webkit-backdrop-filter: blur(26px) saturate(170%);
  border: 1px solid rgba(255, 255, 255, 0.16);
  box-shadow:
    0 22px 54px -12px rgba(0, 0, 0, 0.55),
    inset 0 1px 0 rgba(255, 255, 255, 0.24);
  overflow: hidden;
}

.holo-foil-glare {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(
    360px circle at var(--fx, 50%) var(--fy, 30%),
    rgba(255, 255, 255, 0.16),
    rgba(243, 206, 122, 0.06) 35%,
    transparent 70%
  );
  mix-blend-mode: screen;
  opacity: 0.85;
}

/* ==================== ACT I: 序章定级 ==================== */
.prologue-grid {
  display: grid;
  grid-template-columns: 1.25fr 0.95fr;
  gap: 32px;
  align-items: center;
  padding: 8px 0;
}

.act-index-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
}

.days-counter {
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.75);
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.sealed-tag {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
}

.monumental-name {
  margin: 0;
  font-size: clamp(42px, 5.4vw, 68px);
  line-height: 1.08;
  font-weight: 900;
  letter-spacing: -0.03em;
  background: linear-gradient(135deg, #ffffff 20%, #f6df9e 68%, #d4a146 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.editorial-subtitle {
  margin: 12px 0 0;
  font-size: clamp(15px, 1.7vw, 20px);
  color: rgba(255, 255, 255, 0.78) !important;
}

.dossier-line {
  margin: 18px 0 24px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.58);
}

.dossier-line i {
  font-style: normal;
  opacity: 0.35;
}

.laurel-ribbons {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.laurel-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 15px;
  border-radius: 999px;
  background: linear-gradient(135deg, rgba(243, 206, 122, 0.18), rgba(255, 255, 255, 0.04));
  border: 1px solid rgba(243, 206, 122, 0.42);
  color: #fef3c7;
  font-size: 13px;
  font-weight: 600;
}

.laurel-chip.subtle {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.16);
  color: #e2e8f0;
}

.spark-star {
  color: #facc15;
}

.holo-crest-card {
  padding: 24px 28px;
  transform: perspective(1000px) rotateX(var(--rx, 0deg)) rotateY(var(--ry, 0deg));
  transition: transform 0.18s ease-out;
  border-color: rgba(243, 206, 122, 0.38);
}

.crest-top-meta {
  display: flex;
  justify-content: space-between;
  font-size: 10.5px;
  letter-spacing: 0.16em;
  color: rgba(255, 255, 255, 0.52);
  font-weight: 700;
}

.crest-center {
  text-align: center;
  padding: 14px 0 18px;
}

.giant-tier-glyph {
  font-size: 80px;
  line-height: 1;
  font-weight: 900;
  background: linear-gradient(180deg, #fffbeb 10%, #f3ce7a 55%, #b78128 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  filter: drop-shadow(0 0 30px rgba(243, 206, 122, 0.42));
}

.tier-honor-title {
  margin-top: 6px;
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #fef3c7;
}

.crest-score-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(0, 0, 0, 0.28);
  border: 1px solid rgba(255, 255, 255, 0.08);
  margin-bottom: 14px;
}

.cs-lbl {
  display: block;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.52);
}

.cs-num {
  font-size: 30px;
  font-weight: 800;
  color: #ffffff;
}

.cs-num small {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.45);
}

.cs-divider {
  width: 1px;
  height: 34px;
  background: rgba(255, 255, 255, 0.12);
}

.cs-avg {
  text-align: right;
}

.cs-avg strong {
  font-size: 21px;
  color: #f3ce7a !important;
}

.surpass-meter .sm-head {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 7px;
  color: rgba(255, 255, 255, 0.78);
}

.surpass-meter .sm-head strong {
  color: #f3ce7a !important;
}

.sm-rail {
  height: 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
  overflow: hidden;
}

.sm-laser-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #6366f1, #38bdf8, #f3ce7a);
  box-shadow: 0 0 14px rgba(243, 206, 122, 0.55);
}

/* ==================== ACT II: 知行量级 ==================== */
.magnitude-asymmetric {
  display: grid;
  grid-template-columns: 1.05fr 1.35fr;
  gap: 20px;
  align-items: stretch;
}

.hero-word-monolith {
  padding: 26px 28px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transform: perspective(1000px) rotateX(var(--rx, 0deg)) rotateY(var(--ry, 0deg));
  transition: transform 0.18s ease-out;
  border-color: rgba(86, 204, 242, 0.36);
}

.mono-kicker {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: #7dd3fc;
}

.mono-giant-num {
  font-size: clamp(48px, 5.8vw, 76px);
  font-weight: 900;
  line-height: 1.05;
  margin: 12px 0 8px;
  background: linear-gradient(135deg, #ffffff 25%, #7dd3fc 75%, #38bdf8 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.mono-unit {
  font-size: 20px;
  font-weight: 600;
  margin-left: 6px;
}

.mono-desc {
  margin: 0 0 18px;
  font-size: 13.5px;
  line-height: 1.65;
  color: rgba(255, 255, 255, 0.72) !important;
}

.mono-highlight-quote {
  padding: 13px 16px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(125, 211, 252, 0.24);
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.mono-highlight-quote span {
  font-size: 10.5px;
  color: #7dd3fc;
  font-weight: 700;
}

.mono-highlight-quote strong {
  font-size: 14.5px;
}

.mono-highlight-quote small {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.58);
}

.telemetry-pods {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.glass-pod {
  padding: 18px 16px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(22px);
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.18);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  animation: staggerUp 0.55s cubic-bezier(0.16, 1, 0.3, 1) var(--delay, 0ms) both;
  transition: transform 0.22s ease, border-color 0.22s ease;
}

.glass-pod:hover {
  transform: translateY(-3px);
  border-color: rgba(86, 204, 242, 0.48);
}

.pod-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.75);
}

.pod-head small {
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgba(255, 255, 255, 0.35);
  font-weight: 700;
}

.pod-num {
  font-size: 32px;
  font-weight: 800;
  color: #ffffff;
  margin: 10px 0 6px;
}

.pod-num span {
  font-size: 13.5px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.55);
  margin-left: 4px;
}

.pod-foot {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.54);
  line-height: 1.45;
}

/* ==================== ACT III: 时间节律 (图1修复) ==================== */
.temporal-kpis {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.tk-pill {
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.14);
  font-size: 12.5px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.tk-pill.glow {
  border-color: rgba(52, 211, 153, 0.45);
  background: rgba(16, 185, 129, 0.16);
}

.temporal-split {
  display: grid;
  grid-template-columns: 1.45fr 1fr;
  gap: 18px;
  align-items: stretch;
}

.glass-chart-stage,
.prism-spectrum-card,
.glass-radar-pod,
.dimension-bars-pod {
  padding: 20px 22px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(24px);
  border: 1px solid rgba(255, 255, 255, 0.13);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.18);
}

.chart-stage-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
  font-size: 13.5px;
  font-weight: 600;
  color: #e2e8f0;
}

.chart-stage-title small {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.48);
  font-weight: 500;
}

.echart-box {
  width: 100%;
  height: 292px;
  min-height: 292px;
}

.prism-spectrum-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.psc-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.psc-head h3 {
  margin: 0;
  font-size: 15px;
}

.psc-head span {
  font-weight: 700;
  color: var(--act-accent);
}

.prism-bar {
  height: 11px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.35);
  overflow: hidden;
  display: flex;
  gap: 2px;
  margin-bottom: 14px;
}

.prism-seg {
  height: 100%;
  transition: width 0.8s cubic-bezier(0.16, 1, 0.3, 1);
}

.prism-list {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.pl-item {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
}

.pl-item.muted {
  opacity: 0.42;
}

.pl-name {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, 0.85);
}

.pl-name i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.pl-val em {
  font-style: normal;
  color: rgba(255, 255, 255, 0.48);
  margin-left: 6px;
  font-size: 11.5px;
}

.spectrum-foot-summary {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.spectrum-foot-summary div {
  padding: 8px 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.24);
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.6);
}

.spectrum-foot-summary strong {
  color: #f8fafc;
}

/* ==================== ACT IV: 五维棱镜 (图2修复) ==================== */
.legend-duo {
  display: flex;
  gap: 16px;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.82);
}

.legend-duo span {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.legend-duo i {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.ld-mine i {
  background: #d8b4fe;
  box-shadow: 0 0 10px #c084fc;
}

.ld-avg i {
  background: #f3ce7a;
}

.prism-radar-grid {
  display: grid;
  grid-template-columns: 1fr 1.2fr;
  gap: 18px;
  align-items: stretch;
}

.echart-radar-box {
  width: 100%;
  height: 325px;
  min-height: 325px;
}

.dimension-bars-pod {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 12px;
}

.dim-meter-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.dmr-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
}

.dmr-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.lead-badge {
  font-size: 11px;
  padding: 1px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.62);
}

.lead-badge.ahead {
  background: rgba(192, 132, 252, 0.22);
  border: 1px solid rgba(192, 132, 252, 0.45);
  color: #f3e8ff;
}

.dmr-nums small {
  color: rgba(255, 255, 255, 0.54);
  margin-left: 4px;
}

.dmr-track {
  position: relative;
  height: 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
}

.dmr-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #6366f1, #c084fc, #f472b6);
  box-shadow: 0 0 12px rgba(192, 132, 252, 0.45);
  transition: width 0.9s cubic-bezier(0.16, 1, 0.3, 1);
}

.dmr-benchmark-pin {
  position: absolute;
  top: -4px;
  bottom: -4px;
  width: 2.5px;
  background: #f3ce7a;
  box-shadow: 0 0 8px #f3ce7a;
}

.tri-labor-pills {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  padding-top: 4px;
}

.tlp {
  padding: 9px 12px;
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.26);
  border: 1px solid rgba(255, 255, 255, 0.09);
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.68);
}

/* ==================== ACT V: 8枚定制全息成就殿堂 (图3彻底升级) ==================== */
.pantheon-tally {
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.72);
}

.pantheon-tally strong {
  font-size: 26px;
  color: #fbbf24 !important;
  margin: 0 3px;
}

.holo-trophy-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.holo-trophy-card {
  position: relative;
  padding: 16px 18px;
  border-radius: 18px;
  background: rgba(24, 28, 42, 0.62);
  backdrop-filter: blur(22px);
  border: 1px solid rgba(255, 255, 255, 0.14);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 12px;
  transform: perspective(900px) rotateX(var(--rx, 0deg)) rotateY(var(--ry, 0deg));
  transition: transform 0.16s ease-out, border-color 0.25s ease, box-shadow 0.25s ease;
  animation: staggerUp 0.55s cubic-bezier(0.16, 1, 0.3, 1) var(--delay, 0ms) both;
}

.holo-trophy-card:hover {
  border-color: rgba(251, 191, 36, 0.48);
}

.holo-trophy-card.is-unlocked.tier-legendary {
  background: linear-gradient(135deg, rgba(245, 158, 11, 0.2), rgba(20, 16, 12, 0.72));
  border-color: rgba(251, 191, 36, 0.55);
  box-shadow: 0 14px 34px -10px rgba(245, 158, 11, 0.32);
}

.holo-trophy-card.is-unlocked.tier-epic {
  background: linear-gradient(135deg, rgba(168, 85, 247, 0.2), rgba(18, 14, 30, 0.72));
  border-color: rgba(192, 132, 252, 0.5);
  box-shadow: 0 14px 34px -10px rgba(168, 85, 247, 0.28);
}

.holo-trophy-card.is-unlocked.tier-rare {
  background: linear-gradient(135deg, rgba(56, 189, 248, 0.18), rgba(12, 20, 36, 0.72));
  border-color: rgba(56, 189, 248, 0.46);
}

.holo-trophy-card.is-locked {
  background: linear-gradient(135deg, rgba(30, 38, 54, 0.58), rgba(15, 20, 32, 0.72));
  border-color: rgba(148, 163, 184, 0.22);
}

.htc-body {
  display: flex;
  gap: 15px;
  align-items: center;
}

.htc-info {
  flex: 1;
  min-width: 0;
}

.htc-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.htc-head strong {
  font-size: 15px;
  color: #f8fafc !important;
}

.foil-tier-pill {
  font-size: 10.5px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 999px;
}

.foil-tier-pill.pill-legendary {
  background: rgba(245, 158, 11, 0.22);
  border: 1px solid rgba(251, 191, 36, 0.45);
  color: #fde68a;
}

.foil-tier-pill.pill-epic {
  background: rgba(168, 85, 247, 0.22);
  border: 1px solid rgba(192, 132, 252, 0.45);
  color: #e9d5ff;
}

.foil-tier-pill.pill-rare {
  background: rgba(56, 189, 248, 0.2);
  border: 1px solid rgba(56, 189, 248, 0.42);
  color: #bae6fd;
}

.htc-info p {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: rgba(226, 232, 240, 0.72) !important;
  line-height: 1.48;
}

.hrf-labels {
  display: flex;
  justify-content: space-between;
  font-size: 11.5px;
  color: rgba(203, 213, 225, 0.65);
  margin-bottom: 5px;
}

.hrf-labels .unlocked {
  color: #fde68a;
  font-weight: 700;
}

.hrf-rail {
  height: 4px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
  overflow: hidden;
}

.hrf-bar {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #fbbf24, #f472b6, #38bdf8);
}

/* ==================== ACT VI: 典藏代表作与光影胶片 ==================== */
.anthology-spread {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 18px;
  margin-bottom: 16px;
}

.editorial-manuscript {
  padding: 24px 26px;
  border-color: rgba(251, 113, 133, 0.34);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.ms-eyebrow {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.62);
}

.ms-cat {
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(251, 113, 133, 0.2);
  color: #fecdd3;
  font-weight: 600;
}

.serif-story-title {
  margin: 14px 0 10px;
  font-family: 'Songti SC', 'STSong', 'Noto Serif SC', Georgia, serif;
  font-size: 22px;
  line-height: 1.35;
  color: #ffffff !important;
}

.serif-excerpt {
  margin: 0;
  padding-left: 14px;
  border-left: 2px solid rgba(251, 113, 133, 0.55);
  font-family: 'Songti SC', 'STSong', 'Noto Serif SC', Georgia, serif;
  font-size: 14px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.82);
}

.mini-events-strip {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.mes-label {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.55);
  margin-bottom: 8px;
}

.mes-chips {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.mes-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.25);
  font-size: 12.5px;
}

.mes-chip em {
  font-style: normal;
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.1);
  color: #fecdd3;
  flex-shrink: 0;
}

.mes-chip small {
  margin-left: auto;
  color: rgba(255, 255, 255, 0.45);
}

.credentials-column {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cred-glass-box {
  padding: 18px 20px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(22px);
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.cgb-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.cgb-head h4 {
  margin: 0;
  font-size: 14.5px;
}

.cgb-head span {
  font-size: 12px;
  color: var(--act-accent);
  font-weight: 600;
}

.cred-scroll-list {
  display: flex;
  flex-direction: column;
  gap: 7px;
  max-height: 190px;
  overflow-y: auto;
}

.cred-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.24);
  font-size: 13px;
}

.cr-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.cr-badge {
  font-size: 10.5px;
  padding: 2px 7px;
  border-radius: 5px;
  background: rgba(243, 206, 122, 0.18);
  color: #fde68a;
  flex-shrink: 0;
}

.cr-view-btn {
  border: none;
  background: rgba(255, 255, 255, 0.1);
  color: #f8fafc;
  font-size: 11px;
  padding: 4px 9px;
  border-radius: 999px;
  cursor: pointer;
  flex-shrink: 0;
}

.comm-quote-row {
  padding: 9px 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.24);
  margin-top: 8px;
}

.cqr-top {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
}

.gold-mini {
  font-size: 10.5px;
  color: #fde68a;
}

.comm-quote-row p {
  margin: 4px 0 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.65) !important;
}

.cinema-filmstrip-marquee {
  overflow: hidden;
  border-radius: 18px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.marquee-track {
  display: flex;
  gap: 12px;
}

.marquee-track.is-marquee {
  width: max-content;
  animation: filmGlide 28s linear infinite;
}

.marquee-track.is-marquee:hover {
  animation-play-state: paused;
}

@keyframes filmGlide {
  from {
    transform: translateX(0);
  }
  to {
    transform: translateX(-50%);
  }
}

.cinema-frame {
  position: relative;
  width: 215px;
  height: 134px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
  cursor: zoom-in;
  border: 1px solid rgba(255, 255, 255, 0.18);
}

.cinema-frame img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.45s cubic-bezier(0.16, 1, 0.3, 1);
}

.cinema-frame:hover img {
  transform: scale(1.08);
}

.frame-glaze {
  position: absolute;
  inset: auto 0 0 0;
  padding: 7px 10px;
  background: linear-gradient(180deg, transparent, rgba(0, 0, 0, 0.82));
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #e2e8f0;
}

/* ==================== ACT VII: 终章印鉴 ==================== */
.finale-spread {
  display: grid;
  grid-template-columns: 0.95fr 1.15fr;
  gap: 20px;
}

.chronicle-glass-card {
  padding: 22px 24px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(24px);
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.chronicle-glass-card h3 {
  margin: 0 0 16px;
  font-size: 15.5px;
}

.luxe-timeline {
  display: flex;
  flex-direction: column;
}

.lt-item {
  display: flex;
  gap: 14px;
}

.lt-axis {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 14px;
  flex-shrink: 0;
}

.lt-orb {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #f3ce7a;
  box-shadow: 0 0 12px #f3ce7a;
  margin-top: 5px;
}

.lt-stem {
  flex: 1;
  width: 1.5px;
  background: linear-gradient(180deg, rgba(243, 206, 122, 0.45), rgba(255, 255, 255, 0.08));
  margin: 4px 0;
}

.lt-card {
  padding-bottom: 14px;
}

.ltc-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.55);
  margin-bottom: 3px;
}

.ltc-meta span {
  padding: 1px 7px;
  border-radius: 999px;
  background: rgba(243, 206, 122, 0.16);
  color: #fde68a;
}

.lt-card strong {
  font-size: 13.5px;
}

.lt-card p {
  margin: 3px 0 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.55) !important;
}

.mentor-scroll-card {
  padding: 26px 28px;
  border-color: rgba(243, 206, 122, 0.38);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 16px;
}

.vermilion-seal-box {
  padding: 20px 22px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(153, 27, 27, 0.28), rgba(15, 23, 42, 0.55));
  border: 1px solid rgba(248, 113, 113, 0.36);
}

.seal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.vermilion-stamp {
  display: inline-block;
  padding: 3px 10px;
  border: 1.5px solid #fca5a5;
  border-radius: 4px;
  color: #fecaca;
  font-size: 11.5px;
  font-weight: 800;
  letter-spacing: 0.18em;
}

.seal-sub {
  font-size: 10px;
  letter-spacing: 0.16em;
  color: rgba(254, 202, 202, 0.55);
}

.serif-mentor-quote {
  margin: 0;
  font-family: 'Songti SC', 'STSong', 'Noto Serif SC', Georgia, serif;
  font-size: 16px;
  line-height: 1.8;
  color: #ffffff;
}

.seal-signature {
  margin-top: 10px;
  text-align: right;
  font-size: 12px;
  color: #fca5a5;
}

.epilogue-box {
  padding: 16px 18px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.epi-kicker {
  font-size: 12px;
  font-weight: 700;
  color: #f3ce7a;
  margin-bottom: 6px;
}

.epi-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.75;
  color: rgba(255, 255, 255, 0.78) !important;
}

.finale-cta-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.cta-pill {
  padding: 9px 18px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.22s ease;
}

.cta-pill.ghost {
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: #ffffff;
}

.cta-pill.gold {
  background: linear-gradient(135deg, #f6d889, #c89535);
  border: none;
  color: #0b0f19;
  box-shadow: 0 8px 24px rgba(243, 206, 122, 0.35);
}

.cloud-link {
  margin-left: auto;
  font-size: 12.5px;
  color: #f3ce7a;
  text-decoration: none;
}

.glass-empty-hint {
  padding: 18px;
  border-radius: 14px;
  background: rgba(0, 0, 0, 0.22);
  border: 1px dashed rgba(255, 255, 255, 0.16);
  color: rgba(255, 255, 255, 0.55);
  font-size: 12.5px;
  text-align: center;
  line-height: 1.6;
}

/* ==================== 底部磨砂悬浮导演播控舱 ==================== */
.director-dock {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 12px;
  z-index: 30;
  display: flex;
  justify-content: center;
  pointer-events: none;
}

.dock-inner {
  pointer-events: auto;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(10, 14, 26, 0.78);
  backdrop-filter: blur(26px) saturate(180%);
  -webkit-backdrop-filter: blur(26px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.16);
  box-shadow:
    0 18px 44px rgba(0, 0, 0, 0.6),
    inset 0 1px 0 rgba(255, 255, 255, 0.22);
}

.dock-icon-btn {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.07);
  color: #e2e8f0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.18s ease;
}

.dock-icon-btn:hover {
  background: rgba(255, 255, 255, 0.18);
  color: #ffffff;
}

.dock-icon-btn svg {
  width: 17px;
  height: 17px;
}

.dock-play-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 14px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  background: rgba(255, 255, 255, 0.1);
  color: #ffffff;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.22s ease;
}

.dock-play-btn.playing {
  background: var(--act-accent);
  border-color: transparent;
  color: #090d16;
  box-shadow: 0 0 20px var(--act-accent-soft);
}

.dock-play-btn svg {
  width: 14px;
  height: 14px;
}

.dock-divider {
  width: 1px;
  height: 16px;
  background: rgba(255, 255, 255, 0.14);
  margin: 0 3px;
}

.dock-now-playing {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  padding: 0 4px;
}

.dnp-idx {
  color: rgba(255, 255, 255, 0.48);
}

.dnp-name {
  color: var(--act-accent) !important;
}

.dock-speed-btn {
  border: 1px solid rgba(255, 255, 255, 0.16);
  background: rgba(255, 255, 255, 0.06);
  color: #cbd5e1;
  font-size: 11.5px;
  font-weight: 700;
  padding: 3px 9px;
  border-radius: 999px;
  cursor: pointer;
}

/* ==================== 响应式自适应 ==================== */
@media (max-width: 1024px) {
  .prologue-grid,
  .magnitude-asymmetric,
  .temporal-split,
  .prism-radar-grid,
  .anthology-spread,
  .finale-spread {
    grid-template-columns: 1fr;
  }

  .telemetry-pods {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 680px) {
  .telemetry-pods,
  .holo-trophy-grid,
  .tri-labor-pills {
    grid-template-columns: 1fr;
  }

  .giant-tier-glyph {
    font-size: 60px;
  }
}
</style>
