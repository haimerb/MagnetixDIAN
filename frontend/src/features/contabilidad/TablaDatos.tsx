import type { ReactNode } from 'react'
import DataTable, { type ColumnaDataTable } from '../../components/ui/DataTable'

export type ColumnaTabla = {
  id: string
  label: string
  align?: 'left' | 'right'
}

export type FilaTabla = {
  id: string | number
  celdas: Record<string, ReactNode>
}

type TablaDatosProps = {
  ariaLabel: string
  columnas: ColumnaTabla[]
  filas: FilaTabla[]
  cargando?: boolean
  minWidth?: number
  tituloVacio?: string
  descripcionVacio?: string
  iconoVacio?: ReactNode
  onSeleccionar?: (id: string | number) => void
  seleccionado?: string | number | null
  paginar?: boolean
  filasPorPagina?: number
}

function textoCelda(fila: FilaTabla, id: string): string {
  const valor = fila.celdas[id]
  return typeof valor === 'string' || typeof valor === 'number' ? String(valor) : ''
}

export default function TablaDatos({
  ariaLabel,
  columnas,
  filas,
  cargando = false,
  minWidth = 640,
  tituloVacio = 'Sin información',
  descripcionVacio,
  iconoVacio,
  onSeleccionar,
  seleccionado,
  paginar = false,
  filasPorPagina,
}: TablaDatosProps) {
  const columnasDataTable: ColumnaDataTable<FilaTabla>[] = columnas.map((columna) => ({
    id: columna.id,
    label: columna.label,
    align: columna.align,
    render: (fila) => fila.celdas[columna.id] ?? '—',
    valorOrden: (fila) => {
      const valor = fila.celdas[columna.id]
      return typeof valor === 'string' || typeof valor === 'number' ? valor : ''
    },
    valorTexto: (fila) => textoCelda(fila, columna.id),
  }))

  return (
    <DataTable
      ariaLabel={ariaLabel}
      columnas={columnasDataTable}
      filas={filas}
      clave={(fila) => fila.id}
      cargando={cargando}
      minWidth={minWidth}
      tituloVacio={tituloVacio}
      descripcionVacio={descripcionVacio}
      iconoVacio={iconoVacio}
      onSeleccionar={onSeleccionar ? (fila) => onSeleccionar(fila.id) : undefined}
      seleccionado={seleccionado}
      paginar={paginar}
      filasPorPagina={filasPorPagina}
    />
  )
}
