import { useMemo } from 'react'
import Autocomplete from '@mui/material/Autocomplete'
import TextField from '@mui/material/TextField'
import { listarCuentasPuc, type CuentaPuc } from '../../api/client'
import { etiquetaCuenta } from './maestros'
import { useRecursoEmpresa } from './useRecursoEmpresa'

type SelectorCuentaProps = {
  empresaId: number | null
  value: string
  onChange: (codigo: string, nombre: string) => void
  opciones?: CuentaPuc[]
  label?: string
  size?: 'small' | 'medium'
  required?: boolean
  error?: boolean
  helperText?: string
}

export default function SelectorCuenta({
  empresaId,
  value,
  onChange,
  opciones,
  label = 'Cuenta',
  size,
  required,
  error,
  helperText,
}: SelectorCuentaProps) {
  const recurso = useRecursoEmpresa(opciones ? null : empresaId, listarCuentasPuc)
  const cuentas = opciones ?? recurso.datos
  const seleccionada = useMemo(
    () => cuentas.find((cuenta) => cuenta.codigo === value) ?? null,
    [cuentas, value],
  )

  return (
    <Autocomplete<CuentaPuc>
      options={cuentas}
      loading={recurso.cargando}
      value={seleccionada}
      getOptionLabel={etiquetaCuenta}
      isOptionEqualToValue={(opcion, actual) => opcion.codigo === actual.codigo}
      onChange={(_, cuenta) => onChange(cuenta?.codigo ?? '', cuenta?.nombre ?? '')}
      noOptionsText="No hay cuentas en el PUC"
      renderInput={(params) => (
        <TextField
          {...params}
          label={label}
          size={size}
          required={required}
          error={error}
          helperText={helperText ?? recurso.error ?? 'Seleccione una cuenta del PUC.'}
        />
      )}
    />
  )
}
