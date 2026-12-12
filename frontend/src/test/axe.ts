import axe from 'axe-core'
import { expect } from 'vitest'

const REGLAS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']

export async function expectSinViolacionesAxe(container: HTMLElement) {
  const resultado = await axe.run(container, {
    runOnly: { type: 'tag', values: REGLAS },
    rules: {
      'color-contrast': { enabled: false },
    },
  })

  const violaciones = resultado.violations.map((violacion) => ({
    id: violacion.id,
    impacto: violacion.impact,
    descripcion: violacion.help,
    nodos: violacion.nodes.map((nodo) => nodo.target.join(' ')),
  }))

  expect(violaciones, JSON.stringify(violaciones, null, 2)).toEqual([])
}
