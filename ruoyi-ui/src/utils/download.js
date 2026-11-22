/**
 * 通用 blob 下载工具。
 * responseType=blob 时后端错误会以 JSON blob 返回，不能直接当成文件保存。
 */

function readBlobError(blob) {
  return new Promise(resolve => {
    const reader = new FileReader()
    reader.onload = () => {
      try {
        resolve((JSON.parse(reader.result) || {}).msg || '下载失败')
      } catch (e) {
        resolve('下载失败')
      }
    }
    reader.onerror = () => resolve('下载失败')
    reader.readAsText(blob)
  })
}

/** 保存 blob 为本地文件；返回 Promise，失败时 reject 后端 msg。 */
export function saveBlob(blob, fileName) {
  if (blob && blob.type && /json/i.test(blob.type)) {
    return readBlobError(blob).then(msg => Promise.reject(new Error(msg)))
  }
  const url = URL.createObjectURL(blob instanceof Blob ? blob : new Blob([blob]))
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
  return Promise.resolve()
}
