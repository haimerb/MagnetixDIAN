import type { ReactNode } from 'react'
import AccountBalanceOutlinedIcon from '@mui/icons-material/AccountBalanceOutlined'
import AccountBalanceWalletOutlinedIcon from '@mui/icons-material/AccountBalanceWalletOutlined'
import ApartmentOutlinedIcon from '@mui/icons-material/ApartmentOutlined'
import AssessmentOutlinedIcon from '@mui/icons-material/AssessmentOutlined'
import ShowChartOutlinedIcon from '@mui/icons-material/ShowChartOutlined'
import DescriptionOutlinedIcon from '@mui/icons-material/DescriptionOutlined'
import FactCheckOutlinedIcon from '@mui/icons-material/FactCheckOutlined'
import IntegrationInstructionsOutlinedIcon from '@mui/icons-material/IntegrationInstructionsOutlined'
import Inventory2OutlinedIcon from '@mui/icons-material/Inventory2Outlined'
import LockResetOutlinedIcon from '@mui/icons-material/LockResetOutlined'
import PaymentsOutlinedIcon from '@mui/icons-material/PaymentsOutlined'
import PointOfSaleOutlinedIcon from '@mui/icons-material/PointOfSaleOutlined'
import ReceiptLongOutlinedIcon from '@mui/icons-material/ReceiptLongOutlined'
import ShoppingCartOutlinedIcon from '@mui/icons-material/ShoppingCartOutlined'
import SpaceDashboardOutlinedIcon from '@mui/icons-material/SpaceDashboardOutlined'
import WidgetsOutlinedIcon from '@mui/icons-material/WidgetsOutlined'

export type EnlaceNavegacion = {
  to: string
  label: string
}

export type ElementoNavegacion = EnlaceNavegacion & {
  icon: ReactNode
  children?: EnlaceNavegacion[]
  rol?: string
}

export type ComandoNavegacion = EnlaceNavegacion & {
  rol?: string
}

export const NAVEGACION: ElementoNavegacion[] = [
  {
    to: '/app',
    label: 'Inicio',
    icon: <SpaceDashboardOutlinedIcon />,
  },
  {
    to: '/app/facturacion',
    label: 'Facturación',
    icon: <ReceiptLongOutlinedIcon />,
  },
  {
    to: '/app/contabilidad',
    label: 'Contabilidad',
    icon: <AccountBalanceOutlinedIcon />,
  },
  {
    to: '/app/contabilidad/asentar-facturacion',
    label: 'Asentar facturación',
    icon: <FactCheckOutlinedIcon />,
  },
  {
    to: '/app/erp',
    label: 'ERP',
    icon: <WidgetsOutlinedIcon />,
    children: [
      { to: '/app/erp/ventas', label: 'Ventas' },
      { to: '/app/erp/compras', label: 'Compras' },
      { to: '/app/erp/inventario', label: 'Inventario' },
      { to: '/app/erp/tesoreria', label: 'Tesorería' },
      { to: '/app/erp/nomina', label: 'Nómina' },
      { to: '/app/erp/documentos-soporte', label: 'Documento Soporte' },
      { to: '/app/erp/exogena', label: 'Exógena' },
      { to: '/app/erp/integraciones', label: 'Integraciones' },
    ],
  },
  {
    to: '/app/tesoreria',
    label: 'Tesorería',
    icon: <AccountBalanceWalletOutlinedIcon />,
  },
  {
    to: '/app/ventas',
    label: 'Ventas',
    icon: <PointOfSaleOutlinedIcon />,
  },
  {
    to: '/app/compras',
    label: 'Compras',
    icon: <ShoppingCartOutlinedIcon />,
  },
  {
    to: '/app/inventario',
    label: 'Inventario',
    icon: <Inventory2OutlinedIcon />,
  },
  {
    to: '/app/nomina',
    label: 'Nómina',
    icon: <PaymentsOutlinedIcon />,
  },
  {
    to: '/app/documento-soporte',
    label: 'Documento Soporte',
    icon: <DescriptionOutlinedIcon />,
  },
  {
    to: '/app/proyectos',
    label: 'Proyectos',
    icon: <WidgetsOutlinedIcon />,
  },
  {
    to: '/app/reportes',
    label: 'Reportes',
    icon: <AssessmentOutlinedIcon />,
  },
  {
    to: '/app/analytics',
    label: 'Analytics / BI',
    icon: <ShowChartOutlinedIcon />,
  },
  {
    to: '/app/admin',
    label: 'Admin',
    icon: <LockResetOutlinedIcon />,
    rol: 'ROLE_ADMIN',
  },
  {
    to: '/app/empresa',
    label: 'Empresa',
    icon: <ApartmentOutlinedIcon />,
  },
]

const ICONOS_HIJOS: Record<string, ReactNode> = {
  '/app/erp/ventas': <PointOfSaleOutlinedIcon fontSize="small" />,
  '/app/erp/compras': <ShoppingCartOutlinedIcon fontSize="small" />,
  '/app/erp/inventario': <Inventory2OutlinedIcon fontSize="small" />,
  '/app/erp/tesoreria': <AccountBalanceWalletOutlinedIcon fontSize="small" />,
  '/app/erp/nomina': <PaymentsOutlinedIcon fontSize="small" />,
  '/app/erp/documentos-soporte': <DescriptionOutlinedIcon fontSize="small" />,
  '/app/erp/exogena': <AssessmentOutlinedIcon fontSize="small" />,
  '/app/erp/integraciones': <IntegrationInstructionsOutlinedIcon fontSize="small" />,
}

export function iconoNavegacion(to: string) {
  return ICONOS_HIJOS[to]
}

export function esRutaActiva(to: string, pathname: string) {
  if (to === '/app') return pathname === '/app'
  if (to === '/app/contabilidad') return pathname === '/app/contabilidad'
  return pathname === to || pathname.startsWith(`${to}/`)
}

export function comandosNavegacion(): ComandoNavegacion[] {
  return NAVEGACION.flatMap((elemento) => [
    { to: elemento.to, label: elemento.label, ...(elemento.rol ? { rol: elemento.rol } : {}) },
    ...(elemento.children ?? []),
  ]).filter((enlace) => enlace.to !== '/app/erp')
}
