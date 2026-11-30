import { Navigate, Route, Routes } from 'react-router-dom'
import { AppShell } from '../components/layout/AppShell'
import { AccountSettingsPage } from '../pages/account/AccountSettingsPage'
import { PublicProfilePage } from '../pages/account/PublicProfilePage'
import { AdminSpaceValidationPage } from '../pages/admin/AdminSpaceValidationPage'
import { ForgotPasswordPage } from '../pages/auth/ForgotPasswordPage'
import { LoginPage } from '../pages/auth/LoginPage'
import { RegisterPage } from '../pages/auth/RegisterPage'
import { SavedEventsPage } from '../pages/citizen/SavedEventsPage'
import { BookingCheckoutPage } from '../pages/creator/BookingCheckoutPage'
import { CreatorBookingsPage } from '../pages/creator/CreatorBookingsPage'
import { LeaveReviewPage } from '../pages/creator/LeaveReviewPage'
import { ManagePopupEventPage } from '../pages/creator/ManagePopupEventPage'
import { EventDetailPage } from '../pages/explore/EventDetailPage'
import { ExploreListPage } from '../pages/explore/ExploreListPage'
import { ExploreMapPage } from '../pages/explore/ExploreMapPage'
import { SpaceDetailPage } from '../pages/explore/SpaceDetailPage'
import { AddSpacePage } from '../pages/landlord/AddSpacePage'
import { EditSpacePage } from '../pages/landlord/EditSpacePage'
import { LandlordBookingsPage } from '../pages/landlord/LandlordBookingsPage'
import { LandlordDashboardPage } from '../pages/landlord/LandlordDashboardPage'
import { LandlordSpacesPage } from '../pages/landlord/LandlordSpacesPage'
import { LandlordTaxReportPage } from '../pages/landlord/LandlordTaxReportPage'
import { MunicipalityDashboardPage } from '../pages/municipality/MunicipalityDashboardPage'
import { RoleGuard } from './RoleGuard'

export function AppRouter() {
  return (
    <Routes>
      {/* Full-screen authentication routes */}
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />

      {/* Persistent AppShell for all public & authenticated application routes */}
      <Route element={<AppShell />}>
        {/* Public exploration routes */}
        <Route path="/" element={<ExploreMapPage />} />
        <Route path="/explore" element={<ExploreListPage />} />
        <Route path="/events/:id" element={<EventDetailPage />} />
        <Route path="/spaces/:id" element={<SpaceDetailPage />} />
        <Route path="/users/:id" element={<PublicProfilePage />} />

        {/* Authenticated common routes */}
        <Route element={<RoleGuard />}>
          <Route path="/profile" element={<AccountSettingsPage />} />
        </Route>

        {/* Citizen routes */}
        <Route element={<RoleGuard allowedRoles={['CITIZEN']} />}>
          <Route path="/saved" element={<SavedEventsPage />} />
        </Route>

        {/* Creator routes */}
        <Route element={<RoleGuard allowedRoles={['CREATOR']} />}>
          <Route path="/creator/bookings" element={<CreatorBookingsPage />} />
          <Route path="/creator/bookings/:id/checkout" element={<BookingCheckoutPage />} />
          <Route path="/creator/bookings/:id/event" element={<ManagePopupEventPage />} />
          <Route path="/creator/bookings/:id/review" element={<LeaveReviewPage />} />
        </Route>

        {/* Landlord routes */}
        <Route element={<RoleGuard allowedRoles={['LANDLORD']} />}>
          <Route path="/landlord/dashboard" element={<LandlordDashboardPage />} />
          <Route path="/landlord/spaces" element={<LandlordSpacesPage />} />
          <Route path="/landlord/spaces/new" element={<AddSpacePage />} />
          <Route path="/landlord/spaces/:id/edit" element={<EditSpacePage />} />
          <Route path="/landlord/bookings" element={<LandlordBookingsPage />} />
          <Route path="/landlord/tax-report" element={<LandlordTaxReportPage />} />
        </Route>

        {/* Admin routes */}
        <Route element={<RoleGuard allowedRoles={['ADMIN']} />}>
          <Route path="/admin/validation" element={<AdminSpaceValidationPage />} />
        </Route>

        {/* Public Entity (Municipality of Trento) routes */}
        <Route element={<RoleGuard allowedRoles={['PUBLIC_ENTITY']} />}>
          <Route path="/municipality/dashboard" element={<MunicipalityDashboardPage />} />
        </Route>
      </Route>

      {/* Fallback */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}