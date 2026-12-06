import { useMemo } from 'react'
import Autocomplete from '@mui/material/Autocomplete'
import TextField from '@mui/material/TextField'
import { listarTerceros, type TerceroContable } from '../../api/client'
import { etiquetaTercero, valorTercero } from './maestros'
import { useRecursoEmpresa } from './useRecursoEmpresa'

type SelectorTerceroProps = {
  empresaId: number | null
  value: string
  onChange: (id: string, nombre: string) => void
  label?: string
  required?: boolean
  error?: boolean
  helperText?: string
}

export default function SelectorTercero({
  empresaId,
  value,
  onChange,
  label = 'Tercero',
  required,
  error,
  helperText,
}: SelectorTerceroProps) {
  const terceros = useRecursoEmpresa(empresaId, listarTerceros)
  const seleccionado = useMemo(
    () => terceros.datos.find((tercero) => valorTercero(tercero) === value) ?? null,
    [terceros.datos, value],
  )

  return (
    <Autocomplete<TerceroContable>
      options={terceros.datos}
      loading={terceros.cargando}
      value={seleccionado}
      getOptionLabel={etiquetaTercero}
      isOptionEqualToValue={(opcion, actual) => valorTercero(opcion) === valorTercero(actual)}
      onChange={(_, tercero) => onChange(tercero ? valorTercero(tercero) : '', String(tercero?.nombre ?? ''))}
      noOptionsText="No hay terceros registrados"
      renderInput={(params) => (
        <TextField
          {...params}
          label={label}
          required={required}
          error={error}
          helperText={helperText ?? terceros.error ?? 'Seleccione un tercero del maestro contable.'}
        />
      )}
    />
  )
}
