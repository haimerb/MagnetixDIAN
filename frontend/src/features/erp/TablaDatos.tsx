import type { ReactNode } from 'react'
import DataTable, { type ColumnaDataTable } from '../../components/ui/DataTable'

export type ColumnaDatos<T> = {
  id: string
  label: string
  render: (fila: T) => ReactNode
  align?: 'left' | 'right'
  sortable?: boolean
  valorOrden?: (fila: T) => string | number | null | undefined
}

type TablaDatosProps<T> = {
  columnas: ColumnaDatos<T>[]
  datos: T[]
  clave: (fila: T) => string | number
  cargando: boolean
  error: string | null
  mensajeVacio?: string
  paginar?: boolean
  filasPorPagina?: number
}

export default function TablaDatos<T>({
  columnas,
  datos,
  clave,
  cargando,
  error,
  mensajeVacio = 'No hay registros disponibles.',
  paginar = false,
  filasPorPagina,
}: TablaDatosProps<T>) {
  const columnasDataTable: ColumnaDataTable<T>[] = columnas.map((columna) => ({
    id: columna.id,
    label: columna.label,
    render: columna.render,
    align: columna.align,
    sortable: columna.sortable ?? true,
    valorOrden: columna.valorOrden,
  }))

  return (
    <DataTable
      ariaLabel="Tabla de registros"
      columnas={columnasDataTable}
      filas={datos}
      clave={clave}
      cargando={cargando}
      error={error}
      tituloVacio="Sin registros"
      descripcionVacio={mensajeVacio}
      paginar={paginar}
      filasPorPagina={filasPorPagina}
    />
  )
}
