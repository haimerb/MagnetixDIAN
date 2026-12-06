import { ThemeProvider } from '@mui/material/styles'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  listarComprasErp,
  listarExistenciasErp,
  listarRecepcionesErp,
  recibirCompraErp,
} from '../../api/erp/erp'
import theme from '../../theme/theme'
import ComprasPage from './ComprasPage'

vi.mock('../../features/auth/useEmpresaActiva', () => ({
  useEmpresaActiva: () => ({ empresaId: 1, cargando: false }),
}))

vi.mock('../../api/erp/erp', () => ({
  crearCompraErp: vi.fn(),
  listarComprasErp: vi.fn(),
  listarExistenciasErp: vi.fn(),
  listarRecepcionesErp: vi.fn(),
  recibirCompraErp: vi.fn(),
}))

vi.mock('../../features/erp/SelectorTercero', () => ({
  default: ({ label, onChange }: { label: string; onChange: (id: string, nombre: string) => void }) => (
    <input aria-label={label} onChange={(e) => onChange(e.target.value, 'Proveedor de prueba')} />
  ),
}))

vi.mock('../../features/erp/SelectorProducto', () => ({
  default: ({ label, onChange }: { label: string; onChange: (id: string) => void }) => (
    <input aria-label={label} onChange={(e) => onChange(e.target.value)} />
  ),
}))

function renderPage() {
  return render(
    <ThemeProvider theme={theme}>
      <ComprasPage />
    </ThemeProvider>,
  )
}

describe('ComprasPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(listarComprasErp).mockResolvedValue([
      {
        id: 7, empresaId: 1, numero: 'C-7', proveedorId: '9001', proveedorNombre: 'ACME',
        fecha: '2026-01-01', estado: 'BORRADOR', subtotal: 1000000, impuestos: 190000,
        total: 1190000, observaciones: null, createdAt: '2026-01-01', updatedAt: '2026-01-01',
      },
    ])
    vi.mocked(listarRecepcionesErp).mockResolvedValue([])
    vi.mocked(listarExistenciasErp).mockResolvedValue([
      { empresaId: 1, productoId: 'P-1', bodega: 'Principal', existencia: 10, costoPromedio: 1000, updatedAt: '2026-01-01' },
    ])
    vi.mocked(recibirCompraErp).mockResolvedValue({
      id: 1, empresaId: 1, numero: 'R-1', compraId: 7, bodega: 'Principal', estado: 'REGISTRADA',
      total: 7500, fecha: '2026-01-01', observaciones: null, createdAt: '2026-01-01', updatedAt: '2026-01-01', lineas: [],
    })
  })

  it('permite agregar y quitar líneas de recepción', async () => {
    const usuario = userEvent.setup()
    renderPage()

    expect(await screen.findByLabelText('Producto 1')).toBeInTheDocument()
    await usuario.click(screen.getByRole('button', { name: 'Agregar línea' }))
    expect(screen.getByLabelText('Producto 2')).toBeInTheDocument()

    await usuario.click(screen.getAllByRole('button', { name: 'Quitar' })[0])
    expect(screen.queryByLabelText('Producto 2')).not.toBeInTheDocument()
  })

  it('registra una recepción con las líneas capturadas', async () => {
    const usuario = userEvent.setup()
    renderPage()

    await usuario.type(await screen.findByLabelText('Número de recepción'), 'REC-1')
    await usuario.type(screen.getByLabelText('Producto 1'), 'P-1')
    await usuario.clear(screen.getByLabelText('Cantidad'))
    await usuario.type(screen.getByLabelText('Cantidad'), '3')
    await usuario.clear(screen.getByLabelText('Costo unitario'))
    await usuario.type(screen.getByLabelText('Costo unitario'), '2500')
    await usuario.click(screen.getByRole('button', { name: 'Registrar recepción' }))

    await waitFor(() => expect(recibirCompraErp).toHaveBeenCalledTimes(1))
    expect(recibirCompraErp).toHaveBeenCalledWith(
      1,
      7,
      expect.objectContaining({
        numero: 'REC-1',
        lineas: [{ productoId: 'P-1', descripcion: null, cantidad: 3, costoUnitario: 2500 }],
      }),
    )
  })
})
