import Box from '@mui/material/Box'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useTheme } from '@mui/material/styles'

export type TonoGrafico = 'primary' | 'secondary' | 'success' | 'warning' | 'error' | 'info'

export type SerieGrafico = {
  nombre: string
  tono: TonoGrafico
  valores: number[]
}

type GraficoBarrasProps = {
  titulo: string
  etiquetas: string[]
  series: SerieGrafico[]
  ariaLabel?: string
  formatearValor?: (valor: number) => string
  altura?: number
  tonosPorEtiqueta?: TonoGrafico[]
}

const ANCHO = 640
const MARGEN = { superior: 16, derecha: 16, inferior: 48, izquierda: 56 }

export default function GraficoBarras({
  titulo,
  etiquetas,
  series,
  ariaLabel,
  formatearValor = (valor) => String(valor),
  altura = 260,
  tonosPorEtiqueta,
}: GraficoBarrasProps) {
  const theme = useTheme()
  const valores = series.flatMap((serie) => serie.valores)
  const maximo = Math.max(0, ...valores)
  const minimo = Math.min(0, ...valores)
  const rango = maximo - minimo || 1
  const areaAncho = ANCHO - MARGEN.izquierda - MARGEN.derecha
  const areaAlto = altura - MARGEN.superior - MARGEN.inferior
  const lineaBase = MARGEN.superior + (maximo / rango) * areaAlto
  const escala = (valor: number) => (valor / rango) * areaAlto

  const anchoGrupo = etiquetas.length > 0 ? areaAncho / etiquetas.length : areaAncho
  const separacion = 4
  const anchoBarra = series.length > 0 ? (anchoGrupo * 0.7 - separacion * (series.length - 1)) / series.length : 0

  const marcas = Array.from({ length: 5 }, (_, indice) => {
    const valor = minimo + (rango / 4) * indice
    return { valor, y: MARGEN.superior + areaAlto - (valor - minimo) / rango * areaAlto }
  })

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Stack direction="row" spacing={2} sx={{ alignItems: 'center', justifyContent: 'space-between', mb: 1, flexWrap: 'wrap' }}>
        <Typography component="h2" variant="h6">
          {titulo}
        </Typography>
        <Stack direction="row" spacing={2} sx={{ flexWrap: 'wrap' }}>
          {!tonosPorEtiqueta && series.map((serie) => (
            <Stack key={serie.nombre} direction="row" spacing={0.5} sx={{ alignItems: 'center' }}>
              <Box
                aria-hidden="true"
                sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: theme.palette[serie.tono].main }}
              />
              <Typography variant="caption" color="text.secondary">
                {serie.nombre}
              </Typography>
            </Stack>
          ))}
        </Stack>
      </Stack>
      <Box sx={{ width: '100%', overflowX: 'auto' }}>
        <svg
          role="img"
          aria-label={ariaLabel ?? titulo}
          viewBox={`0 0 ${ANCHO} ${altura}`}
          preserveAspectRatio="xMidYMid meet"
          style={{ width: '100%', height: 'auto', display: 'block' }}
        >
          {marcas.map((marca) => (
            <g key={marca.y}>
              <line
                x1={MARGEN.izquierda}
                x2={ANCHO - MARGEN.derecha}
                y1={marca.y}
                y2={marca.y}
                stroke={theme.palette.divider}
                strokeWidth={1}
              />
              <text
                x={MARGEN.izquierda - 8}
                y={marca.y + 4}
                textAnchor="end"
                fontSize={11}
                fill={theme.palette.text.secondary}
              >
                {formatearValor(marca.valor)}
              </text>
            </g>
          ))}
          <line
            x1={MARGEN.izquierda}
            x2={ANCHO - MARGEN.derecha}
            y1={lineaBase}
            y2={lineaBase}
            stroke={theme.palette.text.secondary}
            strokeWidth={1}
          />
          {etiquetas.map((etiqueta, indice) => {
            const anchoTotalSeries = series.length * anchoBarra + (series.length - 1) * separacion
            const inicio = MARGEN.izquierda + indice * anchoGrupo + (anchoGrupo - anchoTotalSeries) / 2
            return (
              <g key={etiqueta}>
                {series.map((serie, indiceSerie) => {
                  const valor = serie.valores[indice] ?? 0
                  const alto = Math.abs(escala(valor))
                  const x = inicio + indiceSerie * (anchoBarra + separacion)
                  const y = valor >= 0 ? lineaBase - alto : lineaBase
                  const tono = tonosPorEtiqueta?.[indice] ?? serie.tono
                  return (
                    <rect
                      key={serie.nombre}
                      x={x}
                      y={y}
                      width={Math.max(anchoBarra, 0)}
                      height={alto}
                      rx={2}
                      fill={theme.palette[tono].main}
                    >
                      <title>{`${serie.nombre} · ${etiqueta}: ${formatearValor(valor)}`}</title>
                    </rect>
                  )
                })}
                <text
                  x={MARGEN.izquierda + indice * anchoGrupo + anchoGrupo / 2}
                  y={altura - MARGEN.inferior + 20}
                  textAnchor="middle"
                  fontSize={11}
                  fill={theme.palette.text.secondary}
                >
                  {etiqueta}
                </text>
              </g>
            )
          })}
        </svg>
      </Box>
    </Paper>
  )
}
