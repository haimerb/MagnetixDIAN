import { useMemo } from 'react'
import Autocomplete from '@mui/material/Autocomplete'
import TextField from '@mui/material/TextField'
import { etiquetaProducto, type ProductoOpcion } from './maestros'

type SelectorProductoProps = {
  opciones: ProductoOpcion[]
  value: string
  onChange: (id: string, descripcion?: string) => void
  label?: string
  required?: boolean
  error?: boolean
  helperText?: string
  disabled?: boolean
}

export default function SelectorProducto({
  opciones,
  value,
  onChange,
  label = 'Producto',
  required,
  error,
  helperText,
  disabled,
}: SelectorProductoProps) {
  const seleccionado = useMemo(
    () => (value ? (opciones.find((opcion) => opcion.id === value) ?? { id: value }) : null),
    [opciones, value],
  )

  return (
    <Autocomplete<ProductoOpcion, false, false, true>
      freeSolo
      disabled={disabled}
      options={opciones}
      value={seleccionado}
      getOptionLabel={(opcion) => (typeof opcion === 'string' ? opcion : etiquetaProducto(opcion))}
      isOptionEqualToValue={(opcion, actual) => opcion.id === actual.id}
      onChange={(_, producto) => {
        if (typeof producto === 'string') {
          onChange(producto.trim())
          return
        }
        onChange(producto?.id ?? '', producto?.descripcion ?? undefined)
      }}
      onInputChange={(_, texto, motivo) => {
        if (motivo === 'input') onChange(texto.trim())
      }}
      noOptionsText="Escriba un código de producto"
      renderInput={(params) => (
        <TextField
          {...params}
          label={label}
          required={required}
          error={error}
          helperText={helperText ?? 'Seleccione un producto existente o escriba su código.'}
        />
      )}
    />
  )
}
