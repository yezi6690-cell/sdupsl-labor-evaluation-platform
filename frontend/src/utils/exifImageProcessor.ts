export interface ProcessedImageResult {
  file: File
  previewDataUrl: string
  exifOrientation: number
  orientationDesc: string
  wasRotated: boolean
  originalSize: number
  compressedSize: number
  savedPercent: number
  originalWidth: number
  originalHeight: number
  outputWidth: number
  outputHeight: number
  durationMs: number
}

const ORIENTATION_LABELS: Record<number, string> = {
  1: '标准正向 (EXIF=1)',
  2: '水平镜像修正 (EXIF=2)',
  3: '倒置180°摆正 (EXIF=3)',
  4: '垂直翻转修正 (EXIF=4)',
  5: '转置镜像摆正 (EXIF=5)',
  6: '手机竖拍90°自动摆正 (EXIF=6)',
  7: '横向转置摆正 (EXIF=7)',
  8: '手机竖拍270°自动摆正 (EXIF=8)'
}

/**
 * 从原始图片二进制头部解析 JPEG EXIF Orientation 方向标记 (1~8)
 */
export async function readExifOrientation(file: File): Promise<number> {
  const slice = file.slice(0, 128 * 1024)
  const buffer = await slice.arrayBuffer()
  const view = new DataView(buffer)

  if (view.byteLength < 4 || view.getUint16(0, false) !== 0xffd8) {
    return 1
  }

  let offset = 2
  const length = view.byteLength
  while (offset + 4 <= length) {
    const marker = view.getUint16(offset, false)
    offset += 2

    if (marker === 0xffe1) {
      if (offset + 10 > length) return 1
      // 检查 "Exif\0\0" 标识 (0x45786966)
      if (view.getUint32(offset + 2, false) !== 0x45786966) {
        return 1
      }
      const tiffStart = offset + 8
      if (tiffStart + 8 > length) return 1

      const littleEndian = view.getUint16(tiffStart, false) === 0x4949
      const firstIfdOffset = view.getUint32(tiffStart + 4, littleEndian)
      const dirStart = tiffStart + firstIfdOffset
      if (dirStart + 2 > length) return 1

      const entries = view.getUint16(dirStart, littleEndian)
      for (let i = 0; i < entries; i++) {
        const entryOffset = dirStart + 2 + i * 12
        if (entryOffset + 10 > length) break
        if (view.getUint16(entryOffset, littleEndian) === 0x0112) {
          const val = view.getUint16(entryOffset + 8, littleEndian)
          return val >= 1 && val <= 8 ? val : 1
        }
      }
      return 1
    } else if ((marker & 0xff00) !== 0xff00) {
      break
    } else {
      if (offset + 2 > length) break
      offset += view.getUint16(offset, false)
    }
  }
  return 1
}

interface DecodedSource {
  source: CanvasImageSource
  rawWidth: number
  rawHeight: number
  needsManualMatrix: boolean
  cleanup: () => void
}

async function decodeImageRaw(file: File): Promise<DecodedSource> {
  if (typeof createImageBitmap === 'function') {
    try {
      const bitmap = await createImageBitmap(file, { imageOrientation: 'none' })
      return {
        source: bitmap,
        rawWidth: bitmap.width,
        rawHeight: bitmap.height,
        needsManualMatrix: true,
        cleanup: () => bitmap.close()
      }
    } catch {
      // 部分旧内核不支持 imageOrientation 选项，降级至浏览器默认解码
    }
  }

  return new Promise<DecodedSource>((resolve, reject) => {
    const objUrl = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      resolve({
        source: img,
        rawWidth: img.naturalWidth,
        rawHeight: img.naturalHeight,
        needsManualMatrix: false,
        cleanup: () => URL.revokeObjectURL(objUrl)
      })
    }
    img.onerror = () => {
      URL.revokeObjectURL(objUrl)
      reject(new Error('图片解码失败，请确认文件未损坏'))
    }
    img.src = objUrl
  })
}

function applyExifMatrix(
  ctx: CanvasRenderingContext2D,
  orientation: number,
  drawWidth: number,
  drawHeight: number
) {
  switch (orientation) {
    case 2:
      ctx.transform(-1, 0, 0, 1, drawWidth, 0)
      break
    case 3:
      ctx.transform(-1, 0, 0, -1, drawWidth, drawHeight)
      break
    case 4:
      ctx.transform(1, 0, 0, -1, 0, drawHeight)
      break
    case 5:
      ctx.transform(0, 1, 1, 0, 0, 0)
      break
    case 6:
      ctx.transform(0, 1, -1, 0, drawHeight, 0)
      break
    case 7:
      ctx.transform(0, -1, -1, 0, drawHeight, drawWidth)
      break
    case 8:
      ctx.transform(0, -1, 1, 0, 0, drawWidth)
      break
    default:
      break
  }
}

/**
 * 浏览器端自动 EXIF 旋转摆正 + HTML5 Canvas 等比缩放（最大边 <= 1920px）+ JPEG 0.85 无感压缩
 */
export async function processAndCompressImage(
  rawFile: File,
  maxEdge = 1920,
  jpegQuality = 0.85
): Promise<ProcessedImageResult> {
  const t0 = performance.now()
  const orientation = await readExifOrientation(rawFile)
  const decoded = await decodeImageRaw(rawFile)

  try {
    const swapAxes = decoded.needsManualMatrix && orientation >= 5 && orientation <= 8
    const uprightOrigW = swapAxes ? decoded.rawHeight : decoded.rawWidth
    const uprightOrigH = swapAxes ? decoded.rawWidth : decoded.rawHeight

    const longest = Math.max(uprightOrigW, uprightOrigH)
    const ratio = longest > maxEdge ? maxEdge / longest : 1

    const outW = Math.max(1, Math.round(uprightOrigW * ratio))
    const outH = Math.max(1, Math.round(uprightOrigH * ratio))
    const drawW = swapAxes ? outH : outW
    const drawH = swapAxes ? outW : outH

    const canvas = document.createElement('canvas')
    canvas.width = outW
    canvas.height = outH

    const ctx = canvas.getContext('2d')
    if (!ctx) {
      throw new Error('当前浏览器不支持 HTML5 Canvas 2D 上下文')
    }

    // 预铺纯白底色，防止透明 PNG 转为 JPEG 时背景变黑
    ctx.fillStyle = '#FFFFFF'
    ctx.fillRect(0, 0, outW, outH)
    ctx.imageSmoothingEnabled = true
    ctx.imageSmoothingQuality = 'high'

    ctx.save()
    if (decoded.needsManualMatrix && orientation !== 1) {
      applyExifMatrix(ctx, orientation, drawW, drawH)
    }
    ctx.drawImage(decoded.source, 0, 0, drawW, drawH)
    ctx.restore()

    const jpegBlob = await new Promise<Blob>((resolve, reject) => {
      canvas.toBlob(
        (b) => (b ? resolve(b) : reject(new Error('Canvas JPEG 压缩编码失败'))),
        'image/jpeg',
        jpegQuality
      )
    })

    const baseName = rawFile.name.replace(/\.[^/.]+$/, '') || 'photo'
    const outputFile = new File([jpegBlob], `${baseName}.jpg`, {
      type: 'image/jpeg',
      lastModified: Date.now()
    })
    const previewDataUrl = URL.createObjectURL(jpegBlob)
    const savedPercent =
      rawFile.size > 0
        ? Math.round(((rawFile.size - outputFile.size) / rawFile.size) * 1000) / 10
        : 0

    return {
      file: outputFile,
      previewDataUrl,
      exifOrientation: orientation,
      orientationDesc: ORIENTATION_LABELS[orientation] || `EXIF=${orientation}`,
      wasRotated: orientation !== 1,
      originalSize: rawFile.size,
      compressedSize: outputFile.size,
      savedPercent,
      originalWidth: decoded.rawWidth,
      originalHeight: decoded.rawHeight,
      outputWidth: outW,
      outputHeight: outH,
      durationMs: Math.round(performance.now() - t0)
    }
  } finally {
    decoded.cleanup()
  }
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}
