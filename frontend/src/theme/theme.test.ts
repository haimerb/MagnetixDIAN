import { describe, expect, it } from 'vitest'
import type { Branding } from '../api/client'
import theme, { createAppTheme, type ThemeMode } from './theme'
import { contraste, mezclar } from './wcag'

const MIN_AA = 4.5
const MODOS: ThemeMode[] = ['light', 'dark']
const COLORES = ['primary', 'secondary', 'success', 'error', 'warning', 'info'] as const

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
    expect(contraste(theme.palette.secondary.dark, theme.palette.background.default)).toBeGreaterThanOrEqual(MIN_AA)
    expect(contraste(theme.palette.warning.main, theme.palette.background.default)).toBeGreaterThanOrEqual(MIN_AA)
    expect(contraste(theme.palette.error.main, theme.palette.background.default)).toBeGreaterThanOrEqual(MIN_AA)
  })

  it('cumple contraste AA en chips de advertencia y error', () => {
    const claro = theme.palette
    const oscuro = createAppTheme('dark').palette
    expect(
      contraste(claro.warning.main, mezclar(claro.warning.main, claro.background.paper, 0.12)),
    ).toBeGreaterThanOrEqual(MIN_AA)
    expect(
      contraste(claro.error.main, mezclar(claro.error.main, claro.background.paper, 0.12)),
    ).toBeGreaterThanOrEqual(MIN_AA)
    expect(
      contraste(oscuro.error.main, mezclar(oscuro.error.main, oscuro.background.paper, 0.12)),
    ).toBeGreaterThanOrEqual(MIN_AA)
  })

  it('mantiene legible el texto blanco sobre el hero', () => {
    expect(contraste(theme.palette.common.white, theme.palette.hero.main)).toBeGreaterThanOrEqual(MIN_AA)
    expect(contraste(theme.palette.common.white, theme.palette.hero.dark)).toBeGreaterThanOrEqual(MIN_AA)
  })

  describe.each(MODOS)('tokens WCAG AA en modo %s', (modo) => {
    const paleta = createAppTheme(modo).palette

    it('mantiene texto principal y secundario sobre ambos fondos', () => {
      for (const fondo of [paleta.background.default, paleta.background.paper]) {
        expect(contraste(paleta.text.primary, fondo)).toBeGreaterThanOrEqual(MIN_AA)
        expect(contraste(paleta.text.secondary, fondo)).toBeGreaterThanOrEqual(MIN_AA)
      }
    })

    it.each(COLORES)('mantiene texto AA sobre el color %s', (color) => {
      expect(contraste(paleta[color].contrastText, paleta[color].main)).toBeGreaterThanOrEqual(MIN_AA)
    })

    it('mantiene texto AA sobre clay', () => {
      expect(contraste(paleta.clay.contrastText, paleta.clay.main)).toBeGreaterThanOrEqual(MIN_AA)
    })
  })

  it('elige texto AA para colores de marca personalizados', () => {
    for (const color of ['#999999', '#0E5C55', '#D98A2B']) {
      const branding = { primaryColor: color, accentColor: color } as Branding
      const personalizado = createAppTheme('light', branding)
      expect(contraste(personalizado.palette.primary.contrastText, color)).toBeGreaterThanOrEqual(MIN_AA)
      expect(contraste(personalizado.palette.secondary.contrastText, color)).toBeGreaterThanOrEqual(MIN_AA)
    }
  })
})
