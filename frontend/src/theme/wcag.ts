export const TEXTO_CLARO = '#ffffff'
export const TEXTO_OSCURO = '#0F1D1B'

export function rgb(color: string): [number, number, number] {
  const hex = color.replace('#', '')
  const completo = hex.length === 3 ? hex.split('').map((c) => c + c).join('') : hex
  return [
    parseInt(completo.slice(0, 2), 16),
    parseInt(completo.slice(2, 4), 16),
    parseInt(completo.slice(4, 6), 16),
  ]
}

export function luminancia(color: string): number {
  const [r, g, b] = rgb(color).map((valor) => {
    const canal = valor / 255
    return canal <= 0.03928 ? canal / 12.92 : ((canal + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

export function contraste(a: string, b: string): number {
  const l1 = luminancia(a)
  const l2 = luminancia(b)
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05)
}

export function mezclar(frente: string, fondo: string, alfa: number): string {
  const f = rgb(frente)
  const b = rgb(fondo)
  return `#${f
    .map((valor, indice) => Math.round(valor * alfa + b[indice] * (1 - alfa)).toString(16).padStart(2, '0'))
    .join('')}`
}

export function textoContraste(fondo: string): string {
  return contraste(TEXTO_OSCURO, fondo) >= contraste(TEXTO_CLARO, fondo) ? TEXTO_OSCURO : TEXTO_CLARO
}
