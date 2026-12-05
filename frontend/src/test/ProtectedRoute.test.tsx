import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from '../routes/ProtectedRoute';
import type { UserProfile } from '../types';

const mockUseAuth = vi.fn();

vi.mock('../context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

describe('ProtectedRoute', () => {
  it('redirects unauthenticated users to /login', () => {
    mockUseAuth.mockReturnValue({ user: null, isLoading: false, isAuthenticated: false });

    render(
      <MemoryRouter initialEntries={['/retailer/dashboard']}>
        <Routes>
          <Route path="/login" element={<div>Login Screen</div>} />
          <Route element={<ProtectedRoute allowedRoles={['INDEPENDENT_RETAILER']} />}>
            <Route path="/retailer/dashboard" element={<div>Retailer Portal</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    );

    expect(screen.getByText('Login Screen')).toBeInTheDocument();
  });

  it('redirects CUSTOMER away from admin routes to /unauthorized', () => {
    const customer: UserProfile = {
      id: 'u1',
      email: 'c@offermap.in',
      fullName: 'Customer',
      role: 'CUSTOMER',
      status: 'ACTIVE',
      emailVerified: true,
      preferredCity: 'Nashik',
      createdAt: new Date().toISOString(),
    };
    mockUseAuth.mockReturnValue({ user: customer, isLoading: false, isAuthenticated: true });

    render(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <Routes>
          <Route path="/unauthorized" element={<div>Access Restricted</div>} />
          <Route element={<ProtectedRoute allowedRoles={['PLATFORM_ADMIN']} />}>
            <Route path="/admin/dashboard" element={<div>Admin Console</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    );

    expect(screen.getByText('Access Restricted')).toBeInTheDocument();
  });

  it('renders protected content for authorized role', () => {
    const admin: UserProfile = {
      id: 'u2',
      email: 'admin@offermap.in',
      fullName: 'Admin',
      role: 'PLATFORM_ADMIN',
      status: 'ACTIVE',
      emailVerified: true,
      preferredCity: 'Nashik',
      createdAt: new Date().toISOString(),
    };
    mockUseAuth.mockReturnValue({ user: admin, isLoading: false, isAuthenticated: true });

    render(
      <MemoryRouter initialEntries={['/admin/dashboard']}>
        <Routes>
          <Route element={<ProtectedRoute allowedRoles={['PLATFORM_ADMIN']} />}>
            <Route path="/admin/dashboard" element={<div>Admin Console</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    );

    expect(screen.getByText('Admin Console')).toBeInTheDocument();
  });
});
