import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import type { UserRole } from '../types';

interface ProtectedRouteProps {
  allowedRoles?: UserRole[];
}

export function ProtectedRoute({ allowedRoles }: ProtectedRouteProps) {
  const { user, isLoading, isAuthenticated } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return (
      <div className="min-h-[60vh] flex items-center justify-center">
        <div className="h-10 w-10 rounded-full border-4 border-brand-200 border-t-brand-600 animate-spin" />
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <Outlet />;
}

export function getDefaultDashboardPath(role: UserRole): string {
  switch (role) {
    case 'INDEPENDENT_RETAILER':
      return '/retailer/dashboard';
    case 'ORGANIZATION_ADMIN':
      return '/organization/dashboard';
    case 'BRANCH_MANAGER':
      return '/branch/dashboard';
    case 'MALL_ADMIN':
      return '/mall/dashboard';
    case 'PLATFORM_ADMIN':
      return '/admin/dashboard';
    case 'CUSTOMER':
    default:
      return '/explore';
  }
}
