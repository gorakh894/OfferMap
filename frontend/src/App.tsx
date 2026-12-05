import { Suspense, lazy } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { LocationProvider } from './context/LocationContext';
import { ToastProvider } from './context/ToastContext';
import { ProtectedRoute } from './routes/ProtectedRoute';
import { ErrorBoundary } from './components/common/ErrorBoundary';
import { LandingPage } from './pages/customer/LandingPage';

const ExploreOffersPage = lazy(() =>
  import('./pages/customer/ExploreOffersPage').then((m) => ({ default: m.ExploreOffersPage }))
);
const InteractiveMapPage = lazy(() =>
  import('./pages/customer/InteractiveMapPage').then((m) => ({ default: m.InteractiveMapPage }))
);
const OfferDetailsPage = lazy(() =>
  import('./pages/customer/OfferDetailsPage').then((m) => ({ default: m.OfferDetailsPage }))
);
const ShopDetailsPage = lazy(() =>
  import('./pages/customer/ShopDetailsPage').then((m) => ({ default: m.ShopDetailsPage }))
);
const MallsDirectoryPage = lazy(() =>
  import('./pages/customer/MallsDirectoryPage').then((m) => ({ default: m.MallsDirectoryPage }))
);
const MallDetailsPage = lazy(() =>
  import('./pages/customer/MallsDirectoryPage').then((m) => ({ default: m.MallDetailsPage }))
);
const FavoritesPage = lazy(() =>
  import('./pages/customer/FavoritesPage').then((m) => ({ default: m.FavoritesPage }))
);
const CustomerProfilePage = lazy(() =>
  import('./pages/customer/CustomerProfilePage').then((m) => ({ default: m.CustomerProfilePage }))
);
const LoginPage = lazy(() =>
  import('./pages/customer/LoginPage').then((m) => ({ default: m.LoginPage }))
);
const RegisterPage = lazy(() =>
  import('./pages/customer/RegisterPage').then((m) => ({ default: m.RegisterPage }))
);
const ForgotPasswordPage = lazy(() =>
  import('./pages/customer/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage }))
);
const ResetPasswordPage = lazy(() =>
  import('./pages/customer/ForgotPasswordPage').then((m) => ({ default: m.ResetPasswordPage }))
);
const UnauthorizedPage = lazy(() =>
  import('./pages/customer/ForgotPasswordPage').then((m) => ({ default: m.UnauthorizedPage }))
);

const RetailerDashboardPage = lazy(() =>
  import('./pages/retailer/RetailerDashboardPage').then((m) => ({ default: m.RetailerDashboardPage }))
);
const ShopManagementPage = lazy(() =>
  import('./pages/retailer/ShopManagementPage').then((m) => ({ default: m.ShopManagementPage }))
);
const ManageOffersPage = lazy(() =>
  import('./pages/retailer/ManageOffersPage').then((m) => ({ default: m.ManageOffersPage }))
);
const OfferFormPage = lazy(() =>
  import('./pages/retailer/OfferFormPage').then((m) => ({ default: m.OfferFormPage }))
);

const OrganizationDashboardPage = lazy(() =>
  import('./pages/organization/OrganizationDashboardPage').then((m) => ({ default: m.OrganizationDashboardPage }))
);
const BranchDashboardPage = lazy(() =>
  import('./pages/branch/BranchDashboardPage').then((m) => ({ default: m.BranchDashboardPage }))
);
const AcceptInvitationPage = lazy(() =>
  import('./pages/branch/AcceptInvitationPage').then((m) => ({ default: m.AcceptInvitationPage }))
);
const MallDashboardPage = lazy(() =>
  import('./pages/mall/MallDashboardPage').then((m) => ({ default: m.MallDashboardPage }))
);
const AdminDashboardPage = lazy(() =>
  import('./pages/admin/AdminDashboardPage').then((m) => ({ default: m.AdminDashboardPage }))
);

function RouteLoadingFallback() {
  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center">
      <div className="h-8 w-8 rounded-full border-2 border-brand-600 border-t-transparent animate-spin" />
    </div>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <ToastProvider>
        <AuthProvider>
          <LocationProvider>
            <BrowserRouter>
              <Suspense fallback={<RouteLoadingFallback />}>
                <Routes>
              {/* Public & Customer Discovery Routes */}
              <Route path="/" element={<LandingPage />} />
              <Route path="/explore" element={<ExploreOffersPage />} />
              <Route path="/map" element={<InteractiveMapPage />} />
              <Route path="/offers/:id" element={<OfferDetailsPage />} />
              <Route path="/shops/:id" element={<ShopDetailsPage />} />
              <Route path="/malls" element={<MallsDirectoryPage />} />
              <Route path="/malls/:id" element={<MallDetailsPage />} />

              {/* Auth Routes */}
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/reset-password" element={<ResetPasswordPage />} />
              <Route path="/branch/accept-invitation" element={<AcceptInvitationPage />} />
              <Route path="/unauthorized" element={<UnauthorizedPage />} />

              {/* Authenticated User Routes */}
              <Route element={<ProtectedRoute />}>
                <Route path="/favorites" element={<FavoritesPage />} />
                <Route path="/profile" element={<CustomerProfilePage />} />
              </Route>

              {/* Retailer & Branch Offer Form Routes */}
              <Route
                element={
                  <ProtectedRoute
                    allowedRoles={['INDEPENDENT_RETAILER', 'BRANCH_MANAGER', 'MALL_ADMIN', 'PLATFORM_ADMIN']}
                  />
                }
              >
                <Route path="/retailer/offers/new" element={<OfferFormPage />} />
                <Route path="/retailer/offers/:offerId/edit" element={<OfferFormPage />} />
              </Route>

              {/* Independent Retailer Portal */}
              <Route element={<ProtectedRoute allowedRoles={['INDEPENDENT_RETAILER', 'PLATFORM_ADMIN']} />}>
                <Route path="/retailer/dashboard" element={<RetailerDashboardPage />} />
                <Route path="/retailer/shops" element={<ShopManagementPage />} />
                <Route path="/retailer/offers" element={<ManageOffersPage />} />
              </Route>

              {/* Organization Admin Portal */}
              <Route element={<ProtectedRoute allowedRoles={['ORGANIZATION_ADMIN', 'PLATFORM_ADMIN']} />}>
                <Route path="/organization/dashboard" element={<OrganizationDashboardPage />} />
              </Route>

              {/* Branch Manager Portal */}
              <Route element={<ProtectedRoute allowedRoles={['BRANCH_MANAGER', 'PLATFORM_ADMIN']} />}>
                <Route path="/branch/dashboard" element={<BranchDashboardPage />} />
              </Route>

              {/* Mall Admin Portal */}
              <Route element={<ProtectedRoute allowedRoles={['MALL_ADMIN', 'PLATFORM_ADMIN']} />}>
                <Route path="/mall/dashboard" element={<MallDashboardPage />} />
              </Route>

              {/* Platform Admin Portal */}
              <Route element={<ProtectedRoute allowedRoles={['PLATFORM_ADMIN']} />}>
                <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
              </Route>

                  <Route path="*" element={<Navigate to="/" replace />} />
                </Routes>
              </Suspense>
            </BrowserRouter>
          </LocationProvider>
        </AuthProvider>
      </ToastProvider>
    </ErrorBoundary>
  );
}
