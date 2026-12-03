import { describe, expect, it } from 'vitest'
import theme, { createAppTheme } from './theme'

function rgb(color: string): [number, number, number] {
  const hex = color.replace('#', '')
  const completo = hex.length === 3 ? hex.split('').map((c) => c + c).join('') : hex
  return [
    parseInt(completo.slice(0, 2), 16),
    parseInt(completo.slice(2, 4), 16),
    parseInt(completo.slice(4, 6), 16),
  ]
}

function luminancia(color: string): number {
  const [r, g, b] = rgb(color).map((valor) => {
    const canal = valor / 255
    return canal <= 0.03928 ? canal / 12.92 : ((canal + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function contraste(a: string, b: string): number {
  const l1 = luminancia(a)
  const l2 = luminancia(b)
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05)
}

function mezclar(frente: string, fondo: string, alfa: number): string {
  const f = rgb(frente)
  const b = rgb(fondo)
  return `#${f
    .map((valor, indice) => Math.round(valor * alfa + b[indice] * (1 - alfa)).toString(16).padStart(2, '0'))
    .join('')}`
}

describe('theme', () => {
  it('define los colores de marca (petroleo y ambar)', () => {
    expect(theme.palette.primary.main).toBe('#0E5C55')
    expect(theme.palette.secondary.main).toBe('#D98A2B')
  })

  it('usa Space Grotesk en los titulos e Inter en el texto', () => {
    expect(theme.typography.h1.fontFamily).toContain('Space Grotesk')
    expect(theme.typography.body1.fontFamily).toContain('Inter')
  })

  it('el tema claro usa fondo claro y el oscuro fondo oscuro', () => {
    expect(createAppTheme('light').palette.mode).toBe('light')
    const oscuro = createAppTheme('dark')
    expect(oscuro.palette.mode).toBe('dark')
    expect(oscuro.palette.background.default).toBe('#0C1614')
    expect(oscuro.palette.background.default).not.toBe(theme.palette.background.default)
  })

  it('cumple contraste AA en textos de estado y acentos sobre fondos claros', () => {
    expect(contraste(theme.palette.secondary.dark, theme.palette.background.default)).toBeGreaterThanOrEqual(4.5)
    expect(contraste(theme.palette.warning.main, theme.palette.background.default)).toBeGreaterThanOrEqual(4.5)
    expect(contraste(theme.palette.error.main, theme.palette.background.default)).toBeGreaterThanOrEqual(4.5)
  })

  it('cumple contraste AA en chips de advertencia y error', () => {
    const claro = theme.palette
    const oscuro = createAppTheme('dark').palette
    expect(
      contraste(claro.warning.main, mezclar(claro.warning.main, claro.background.paper, 0.12)),
    ).toBeGreaterThanOrEqual(4.5)
    expect(
      contraste(claro.error.main, mezclar(claro.error.main, claro.background.paper, 0.12)),
    ).toBeGreaterThanOrEqual(4.5)
    expect(
      contraste(oscuro.error.main, mezclar(oscuro.error.main, oscuro.background.paper, 0.12)),
    ).toBeGreaterThanOrEqual(4.5)
  })

  it('mantiene legible el texto blanco sobre el hero', () => {
    expect(contraste(theme.palette.common.white, theme.palette.hero.main)).toBeGreaterThanOrEqual(4.5)
    expect(contraste(theme.palette.common.white, theme.palette.hero.dark)).toBeGreaterThanOrEqual(4.5)
  })
})
