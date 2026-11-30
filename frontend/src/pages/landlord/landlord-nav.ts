import type { SidebarNavItem } from '../../components/layout/SidebarLayout'

export const LANDLORD_NAV_ITEMS: SidebarNavItem[] = [
  { to: '/landlord/dashboard', icon: 'bi-grid-1x2', label: 'Dashboard' },
  { to: '/landlord/spaces', icon: 'bi-shop', label: 'I miei locali' },
  { to: '/landlord/spaces/new', icon: 'bi-plus-lg', label: 'Aggiungi Locale' },
  { to: '/landlord/bookings', icon: 'bi-calendar-check', label: 'Prenotazioni ricevute' },
  { to: '/landlord/tax-report', icon: 'bi-file-earmark-text', label: 'Report Fiscale' },
  { to: '/profile', icon: 'bi-person', label: 'Profilo' },
]