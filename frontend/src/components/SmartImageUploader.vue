<template>
  <div class="smart-uploader">
    <div
      v-if="items.length < maxCount"
      class="drop-zone"
      :class="{ 'is-dragover': isDragOver, 'is-mobile': isMobile }"
      @dragover.prevent="isDragOver = true"
      @dragleave.prevent="isDragOver = false"
      @drop.prevent="onDropFiles"
      @click="triggerGalleryInput"
    >
      <input
        ref="galleryInputRef"
        type="file"
        accept="image/*"
        :multiple="maxCount > 1"
        class="hidden-input"
        @change="onInputFiles"
      />
      <input
        ref="cameraInputRef"
        type="file"
        accept="image/*"
        capture="environment"
        class="hidden-input"
        @change="onInputFiles"
      />

      <div class="drop-content">
        <div class="drop-icon-circle">
          <el-icon :size="20"><UploadFilled /></el-icon>
        </div>
        <div class="drop-title">
          {{ isMobile ? '点击选择照片或直接拍照' : '拖拽照片到此处，或点击选择上传' }}
        </div>
        <div class="drop-hint">
          支持 JPG / PNG / WebP，自动修正拍摄方向并优化画质（最多 {{ maxCount }} 张）
        </div>
        <div v-if="isMobile" class="mobile-btn-row" @click.stop>
          <van-button size="small" type="primary" icon="photograph" @click="triggerCameraInput">
            拍照上传
          </van-button>
          <van-button size="small" plain type="primary" icon="photo-o" @click="triggerGalleryInput">
            相册选择
          </van-button>
        </div>
      </div>
    </div>

    <div v-if="items.length > 0" class="thumb-grid">
      <div v-for="(item, idx) in items" :key="item.uid" class="thumb-card">
        <div class="thumb-img-wrap" @click="openPreview(idx)">
          <img :src="item.url || item.localPreview" :alt="item.name" class="thumb-img" />
          <div v-if="item.uploading" class="thumb-mask">
            <span>上传中...</span>
          </div>
          <span v-if="item.wasRotated" class="exif-badge">已正姿</span>
        </div>

        <div class="thumb-meta">
          <div class="meta-name" :title="item.name">{{ item.name }}</div>
          <div v-if="item.originalSize" class="meta-stats tabular-nums">
            <span class="orig-size">{{ formatFileSize(item.originalSize) }}</span>
            <span class="arrow">→</span>
            <span class="comp-size">{{ formatFileSize(item.compressedSize || 0) }}</span>
            <span v-if="item.savedPercent && item.savedPercent > 0" class="save-pill">
              -{{ item.savedPercent }}%
            </span>
          </div>
          <div v-else class="meta-ready">已上传就绪 · 点击放大</div>
          <div v-if="item.errorMsg" class="meta-err">{{ item.errorMsg }}</div>
        </div>

        <button type="button" class="remove-btn" title="移除图片" @click="removeItem(idx)">
          ×
        </button>
      </div>
    </div>

    <el-image-viewer
      v-if="pcViewerVisible"
      :url-list="previewUrls"
      :initial-index="pcViewerIndex"
      @close="pcViewerVisible = false"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { showImagePreview } from 'vant'
import { fileApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import {
  formatFileSize,
  processAndCompressImage,
  type ProcessedImageResult
} from '@/utils/exifImageProcessor'
import { notifySuccess } from '@/utils/http'

export interface UploadedImageMetric {
  uid: string
  name: string
  url: string
  localPreview?: string
  uploading?: boolean
  wasRotated?: boolean
  orientationDesc?: string
  originalSize?: number
  compressedSize?: number
  savedPercent?: number
  resolutionText?: string
  durationMs?: number
  errorMsg?: string
}

const props = withDefaults(
  defineProps<{
    modelValue?: string[]
    bizType?: string
    maxCount?: number
    maxEdge?: number
    quality?: number
  }>(),
  {
    modelValue: () => [],
    bizType: 'practice_img',
    maxCount: 5,
    maxEdge: 1920,
    quality: 0.85
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', urls: string[]): void
  (e: 'processed', metric: ProcessedImageResult & { remoteUrl: string }): void
}>()

const { isMobile } = useViewport()
const galleryInputRef = ref<HTMLInputElement | null>(null)
const cameraInputRef = ref<HTMLInputElement | null>(null)
const isDragOver = ref(false)
const items = ref<UploadedImageMetric[]>([])

const pcViewerVisible = ref(false)
const pcViewerIndex = ref(0)

watch(
  () => props.modelValue,
  (urls) => {
    const currentUrls = items.value.filter((i) => i.url).map((i) => i.url)
    if (JSON.stringify(urls) !== JSON.stringify(currentUrls)) {
      items.value = (urls || []).map((u, idx) => ({
        uid: `init-${idx}-${Date.now()}`,
        name: u.split('/').pop() || `image-${idx + 1}.jpg`,
        url: u
      }))
    }
  },
  { immediate: true }
)

const previewUrls = computed(() =>
  items.value.map((i) => i.url || i.localPreview || '').filter(Boolean)
)

function triggerGalleryInput() {
  galleryInputRef.value?.click()
}

function triggerCameraInput() {
  cameraInputRef.value?.click()
}

function onInputFiles(ev: Event) {
  const input = ev.target as HTMLInputElement
  if (input.files && input.files.length > 0) {
    handleBatchFiles(Array.from(input.files))
    input.value = ''
  }
}

function onDropFiles(ev: DragEvent) {
  isDragOver.value = false
  if (ev.dataTransfer?.files?.length) {
    handleBatchFiles(Array.from(ev.dataTransfer.files))
  }
}

async function handleBatchFiles(rawFiles: File[]) {
  const remain = props.maxCount - items.value.length
  const slice = rawFiles.filter((f) => f.type.startsWith('image/')).slice(0, Math.max(0, remain))
  for (const rawFile of slice) {
    await compressAndUploadSingle(rawFile)
  }
}

async function compressAndUploadSingle(rawFile: File) {
  const uid = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
  const entry: UploadedImageMetric = {
    uid,
    name: rawFile.name,
    url: '',
    uploading: true,
    originalSize: rawFile.size
  }
  items.value.push(entry)

  try {
    const processed = await processAndCompressImage(rawFile, props.maxEdge, props.quality)
    entry.localPreview = processed.previewDataUrl
    entry.compressedSize = processed.compressedSize
    entry.savedPercent = processed.savedPercent
    entry.wasRotated = processed.wasRotated
    entry.orientationDesc = processed.orientationDesc
    entry.durationMs = processed.durationMs
    entry.resolutionText = `${processed.originalWidth}×${processed.originalHeight} → ${processed.outputWidth}×${processed.outputHeight}`

    const remote = await fileApi.upload(processed.file, props.bizType)
    entry.url = remote.url
    entry.uploading = false
    syncUrlsToParent()
    emit('processed', { ...processed, remoteUrl: remote.url })
    notifySuccess(`照片已上传（${formatFileSize(processed.compressedSize)}）`)
  } catch (err: unknown) {
    entry.uploading = false
    entry.errorMsg = err instanceof Error ? err.message : '图片处理或上传失败'
  }
}

function removeItem(idx: number) {
  const removed = items.value.splice(idx, 1)[0]
  if (removed?.localPreview) {
    URL.revokeObjectURL(removed.localPreview)
  }
  syncUrlsToParent()
}

function syncUrlsToParent() {
  const urls = items.value.map((i) => i.url).filter(Boolean)
  emit('update:modelValue', urls)
}

function openPreview(index: number) {
  if (!previewUrls.value.length) return
  if (isMobile.value) {
    showImagePreview({
      images: previewUrls.value,
      startPosition: index
    })
  } else {
    pcViewerIndex.value = index
    pcViewerVisible.value = true
  }
}
</script>

<style scoped>
.smart-uploader {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hidden-input {
  display: none;
}

.drop-zone {
  border: 1.5px dashed var(--border-outer);
  border-radius: 12px;
  background: var(--bg-subtle);
  padding: 18px 16px;
  text-align: center;
  cursor: pointer;
  transition: all 0.18s ease;
}

.drop-zone:hover,
.drop-zone.is-dragover {
  border-color: var(--aura-primary);
  background: var(--surface-tint);
}

.drop-icon-circle {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  color: var(--aura-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 8px;
}

.drop-title {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary);
}

.drop-hint {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 3px;
}

.mobile-btn-row {
  margin-top: 12px;
  display: flex;
  justify-content: center;
  gap: 10px;
}

.thumb-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 10px;
}

.thumb-card {
  position: relative;
  display: flex;
  gap: 10px;
  padding: 8px 10px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  align-items: center;
}

.thumb-img-wrap {
  position: relative;
  width: 60px;
  height: 60px;
  border-radius: 7px;
  overflow: hidden;
  flex-shrink: 0;
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  cursor: zoom-in;
}

.thumb-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-mask {
  position: absolute;
  inset: 0;
  background: rgba(15, 23, 42, 0.65);
  color: #fff;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.exif-badge {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(15, 23, 42, 0.82);
  color: #fff;
  font-size: 9.5px;
  text-align: center;
  padding: 1px 0;
}

.thumb-meta {
  flex: 1;
  min-width: 0;
  padding-right: 14px;
}

.meta-name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta-stats {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 3px;
  font-size: 11.5px;
}

.orig-size {
  color: var(--text-muted);
  text-decoration: line-through;
}

.arrow {
  color: var(--text-muted);
}

.comp-size {
  color: var(--status-ok-text);
  font-weight: 600;
}

.save-pill {
  background: var(--status-ok-bg);
  border: 1px solid var(--status-ok-border);
  color: var(--status-ok-text);
  padding: 0 5px;
  border-radius: 4px;
  font-size: 10.5px;
  font-weight: 600;
}

.meta-ready {
  font-size: 11.5px;
  color: var(--text-muted);
  margin-top: 3px;
}

.meta-err {
  font-size: 11px;
  color: var(--status-danger-text);
  margin-top: 3px;
}

.remove-btn {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 20px;
  height: 20px;
  border: 1px solid var(--border-outer);
  border-radius: 50%;
  background: var(--bg-surface);
  color: var(--text-muted);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
  transition: all 0.15s ease;
}

.remove-btn:hover {
  background: var(--status-danger-bg);
  border-color: var(--status-danger-border);
  color: var(--status-danger-text);
}
</style>
