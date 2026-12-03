export function descargarBlob(blob: Blob, nombreArchivo: string): void {
  const objectUrl = URL.createObjectURL(blob)
  const enlace = window.document.createElement('a')
  enlace.href = objectUrl
  enlace.download = nombreArchivo
  enlace.click()
  URL.revokeObjectURL(objectUrl)
}
