import { ThemeProvider } from '@mui/material/styles'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { listarCuentasPuc, listarTerceros } from '../../api/client'
import theme from '../../theme/theme'
import SelectorCuenta from './SelectorCuenta'
import SelectorProducto from './SelectorProducto'
import SelectorTercero from './SelectorTercero'

vi.mock('../../api/client', () => ({
  listarTerceros: vi.fn(),
  listarCuentasPuc: vi.fn(),
}))

function renderConTema(ui: React.ReactNode) {
  return render(<ThemeProvider theme={theme}>{ui}</ThemeProvider>)
}

describe('selectores de maestros', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(listarTerceros).mockResolvedValue([
      { id: 1, nombre: 'ACME', nit: '9001' },
      { id: 2, nombre: 'Proveedor SAS', nit: '9002' },
    ])
    vi.mocked(listarCuentasPuc).mockResolvedValue([
      { id: 1, codigo: '1105', nombre: 'Caja', tipo: 'ACTIVO', naturaleza: 'DEBITO', activa: true },
      { id: 2, codigo: '4105', nombre: 'Ingresos', tipo: 'INGRESO', naturaleza: 'CREDITO', activa: true },
    ])
  })

  it('carga terceros y permite seleccionar uno', async () => {
    const onChange = vi.fn()
    renderConTema(<SelectorTercero empresaId={1} value="" onChange={onChange} />)

    const input = await screen.findByRole('combobox')
    fireEvent.mouseDown(input)
    fireEvent.click(await screen.findByText('ACME · 9001'))

    expect(onChange).toHaveBeenCalledWith('9001', 'ACME')
  })

  it('carga cuentas del PUC y permite seleccionar una', async () => {
    const onChange = vi.fn()
    renderConTema(<SelectorCuenta empresaId={1} value="" onChange={onChange} />)

    const input = await screen.findByRole('combobox')
    fireEvent.mouseDown(input)
    fireEvent.click(await screen.findByText('1105 Caja'))

    expect(onChange).toHaveBeenCalledWith('1105', 'Caja')
  })

  it('permite escribir un producto libre', async () => {
    const onChange = vi.fn()
    renderConTema(
      <SelectorProducto opciones={[{ id: 'P-1', descripcion: 'Teclado' }]} value="" onChange={onChange} />,
    )

    const input = screen.getByRole('combobox')
    fireEvent.change(input, { target: { value: 'P-9' } })

    await waitFor(() => expect(onChange).toHaveBeenCalledWith('P-9'))
  })
})
