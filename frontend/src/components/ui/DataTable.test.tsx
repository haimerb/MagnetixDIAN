import { ThemeProvider } from '@mui/material/styles'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import theme from '../../theme/theme'
import DataTable, { type ColumnaDataTable } from './DataTable'
import { descargarBlob } from '../../utils/descargarArchivo'

vi.mock('../../utils/descargarArchivo', () => ({
  descargarBlob: vi.fn(),
}))

type Registro = { id: number; nombre: string; total: number }

const columnas: ColumnaDataTable<Registro>[] = [
  { id: 'nombre', label: 'Nombre' },
  {
    id: 'total',
    label: 'Total',
    align: 'right',
    valorOrden: (fila) => fila.total,
    render: (fila) => fila.total,
  },
]

const registros: Registro[] = [
  { id: 1, nombre: 'Alfa', total: 30 },
  { id: 2, nombre: 'Bravo', total: 10 },
  { id: 3, nombre: 'Charlie', total: 20 },
]

type PropsPrueba = {
  filas?: Registro[]
  paginar?: boolean
  filasPorPagina?: number
  tituloVacio?: string
}

function renderTabla(props: PropsPrueba = {}) {
  return render(
    <ThemeProvider theme={theme}>
      <DataTable<Registro>
        ariaLabel="Registros de prueba"
        columnas={columnas}
        filas={registros}
        clave={(fila) => fila.id}
        {...props}
      />
    </ThemeProvider>,
  )
}

describe('DataTable', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('filtra registros desde el buscador', async () => {
    renderTabla()
    expect(screen.getByText('Alfa')).toBeTruthy()

    await userEvent.type(screen.getByLabelText('Buscar'), 'bravo')

    expect(screen.queryByText('Alfa')).toBeNull()
    expect(screen.getByText('Bravo')).toBeTruthy()
  })

  it('ordena por columna al hacer clic en el encabezado', async () => {
    renderTabla()

    await userEvent.click(screen.getByText('Total'))

    const filas = screen.getAllByRole('row').slice(1)
    const primera = filas[0].textContent ?? ''
    expect(primera).toContain('10')
  })

  it('pagina en cliente', async () => {
    const muchos = Array.from({ length: 12 }, (_, indice) => ({
      id: indice + 1,
      nombre: `Registro ${indice + 1}`,
      total: indice + 1,
    }))
    renderTabla({ filas: muchos, paginar: true, filasPorPagina: 10 })

    expect(screen.queryByText('Registro 11')).toBeNull()
    await userEvent.click(screen.getByRole('button', { name: /next page/i }))
    expect(await screen.findByText('Registro 11')).toBeTruthy()
  })

  it('permite ocultar columnas', async () => {
    renderTabla()
    expect(screen.getByRole('columnheader', { name: 'Total' })).toBeTruthy()

    await userEvent.click(screen.getByLabelText('Columnas visibles'))
    await userEvent.click(screen.getByRole('checkbox', { name: 'Total' }))

    await waitFor(() => {
      expect(screen.queryByRole('columnheader', { name: 'Total' })).toBeNull()
    })
  })

  it('exporta a CSV', async () => {
    renderTabla()

    await userEvent.click(screen.getByRole('button', { name: 'CSV' }))

    expect(descargarBlob).toHaveBeenCalledTimes(1)
    const [blob, nombre] = vi.mocked(descargarBlob).mock.calls[0]
    expect(blob).toBeInstanceOf(Blob)
    expect(nombre).toMatch(/\.csv$/)
  })

  it('muestra el estado vacío', () => {
    renderTabla({ filas: [], tituloVacio: 'Sin registros' })
    expect(screen.getByText('Sin registros')).toBeTruthy()
  })
})
