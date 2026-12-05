import { ThemeProvider } from '@mui/material/styles'
import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import theme from '../../theme/theme'
import GraficoBarras from './GraficoBarras'

function renderGrafico(props: Partial<Parameters<typeof GraficoBarras>[0]> = {}) {
  return render(
    <ThemeProvider theme={theme}>
      <GraficoBarras
        titulo="Resumen financiero"
        etiquetas={['Ingresos', 'Egresos']}
        series={[
          { nombre: 'Ingresos', tono: 'success', valores: [1000, 0] },
          { nombre: 'Egresos', tono: 'error', valores: [0, 600] },
        ]}
        formatearValor={(valor) => `$${Math.round(valor)}`}
        {...props}
      />
    </ThemeProvider>,
  )
}

describe('GraficoBarras', () => {
  it('renderiza el título, leyenda y etiquetas', () => {
    renderGrafico()

    expect(screen.getByText('Resumen financiero')).toBeTruthy()
    expect(screen.getAllByText('Ingresos').length).toBeGreaterThanOrEqual(2)
    expect(screen.getAllByText('Egresos').length).toBeGreaterThanOrEqual(2)
    expect(screen.getByRole('img', { name: 'Resumen financiero' })).toBeTruthy()
  })

  it('usa el aria-label personalizado', () => {
    renderGrafico({ ariaLabel: 'Gráfica de ingresos y egresos' })
    expect(screen.getByRole('img', { name: 'Gráfica de ingresos y egresos' })).toBeTruthy()
  })

  it('no falla con valores en cero', () => {
    renderGrafico({ series: [{ nombre: 'Caja', tono: 'info', valores: [0, 0] }] })
    expect(screen.getByRole('img')).toBeTruthy()
  })

  it('no falla con valores negativos', () => {
    renderGrafico({
      etiquetas: ['Utilidad'],
      series: [{ nombre: 'Utilidad', tono: 'warning', valores: [-250] }],
    })
    expect(screen.getByRole('img')).toBeTruthy()
  })
})
