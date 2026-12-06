import { ThemeProvider } from '@mui/material/styles'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  listarExistenciasErp,
  listarInventarioErp,
  registrarMovimientoInventarioErp,
  trasladarInventarioErp,
} from '../../api/erp/erp'
import type { TrasladoInventarioErp } from '../../api/erp/erp'
import theme from '../../theme/theme'
import InventarioPage from './InventarioPage'

vi.mock('../../features/auth/useEmpresaActiva', () => ({
  useEmpresaActiva: () => ({ empresaId: 1, cargando: false }),
}))

vi.mock('../../api/erp/erp', () => ({
  listarExistenciasErp: vi.fn(),
  listarInventarioErp: vi.fn(),
  registrarMovimientoInventarioErp: vi.fn(),
  trasladarInventarioErp: vi.fn(),
}))

vi.mock('../../features/erp/SelectorProducto', () => ({
  default: ({ label, onChange }: { label: string; onChange: (id: string) => void }) => (
    <input aria-label={label} onChange={(e) => onChange(e.target.value)} />
  ),
}))

function renderPage() {
  return render(
    <ThemeProvider theme={theme}>
      <InventarioPage />
    </ThemeProvider>,
  )
}

describe('InventarioPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(listarInventarioErp).mockResolvedValue([])
    vi.mocked(listarExistenciasErp).mockResolvedValue([
      { empresaId: 1, bodega: 'Principal', productoId: 'P-1', existencia: 10, costoPromedio: 1000, updatedAt: '2026-01-01' },
    ])
    vi.mocked(trasladarInventarioErp).mockResolvedValue({
      salida: {
        id: 1, empresaId: 1, tipo: 'SALIDA', bodega: 'Principal', productoId: 'P-1',
        descripcion: null, cantidad: 3, costoUnitario: 1000, costoPromedio: 1000,
        existenciaAnterior: 10, existenciaNueva: 7, fecha: '2026-01-01',
        referenciaTipo: 'TRASLADO', referenciaId: null, estado: 'REGISTRADO',
        observaciones: null, createdAt: '2026-01-01',
      },
      entrada: {
        id: 2, empresaId: 1, tipo: 'ENTRADA', bodega: 'Sucursal', productoId: 'P-1',
        descripcion: null, cantidad: 3, costoUnitario: 1000, costoPromedio: 1000,
        existenciaAnterior: 0, existenciaNueva: 3, fecha: '2026-01-01',
        referenciaTipo: 'TRASLADO', referenciaId: '1', estado: 'REGISTRADO',
        observaciones: null, createdAt: '2026-01-01',
      },
    } as TrasladoInventarioErp)
  })

  it('registra un traslado entre bodegas', async () => {
    const usuario = userEvent.setup()
    renderPage()

    await usuario.clear(await screen.findByLabelText('Bodega destino'))
    await usuario.type(screen.getByLabelText('Bodega destino'), 'Sucursal')
    await usuario.type(screen.getByLabelText('Producto del traslado'), 'P-1')
    await usuario.clear(screen.getByLabelText('Cantidad a trasladar'))
    await usuario.type(screen.getByLabelText('Cantidad a trasladar'), '3')
    await usuario.click(screen.getByRole('button', { name: 'Registrar traslado' }))

    await waitFor(() => expect(trasladarInventarioErp).toHaveBeenCalledTimes(1))
    expect(trasladarInventarioErp).toHaveBeenCalledWith(
      1,
      expect.objectContaining({
        bodegaOrigen: 'Principal',
        bodegaDestino: 'Sucursal',
        productoId: 'P-1',
        cantidad: 3,
      }),
    )
    expect(await screen.findByText(/Traslado registrado/)).toBeInTheDocument()
    expect(registrarMovimientoInventarioErp).not.toHaveBeenCalled()
  })

  it('muestra error si las bodegas coinciden', async () => {
    const usuario = userEvent.setup()
    renderPage()

    await usuario.clear(await screen.findByLabelText('Bodega destino'))
    await usuario.type(screen.getByLabelText('Bodega destino'), 'Principal')
    await usuario.type(screen.getByLabelText('Producto del traslado'), 'P-1')
    await usuario.click(screen.getByRole('button', { name: 'Registrar traslado' }))

    expect(await screen.findByText('Las bodegas deben ser diferentes.')).toBeInTheDocument()
    expect(trasladarInventarioErp).not.toHaveBeenCalled()
  })
})
