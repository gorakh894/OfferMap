import { useCallback, useEffect, useState } from 'react';
import { Building2, GitBranch, LayoutDashboard, Plus, Trash2, UserPlus, Users } from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatCard, StatusBadge, EmptyState } from '../../components/common/UiPrimitives';
import { LocationPickerMap } from '../../components/maps/LocationPickerMap';
import { shopService, type BranchStaff } from '../../services/shopService';
import { adminService, type OrganizationAnalytics } from '../../services/adminService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { SUPPORTED_CITIES } from '../../utils/constants';
import type { Organization, Shop } from '../../types';

const ORG_NAV = [
  { label: 'Organization Portal', to: '/organization/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> },
];

export function OrganizationDashboardPage() {
  const { showToast } = useToast();
  const [orgs, setOrgs] = useState<Organization[]>([]);
  const [selectedOrg, setSelectedOrg] = useState<Organization | null>(null);
  const [branches, setBranches] = useState<Shop[]>([]);
  const [analytics, setAnalytics] = useState<OrganizationAnalytics | null>(null);
  const [branchManagers, setBranchManagers] = useState<Record<string, BranchStaff[]>>({});

  const [showOrgForm, setShowOrgForm] = useState(false);
  const [orgName, setOrgName] = useState('');
  const [orgEmail, setOrgEmail] = useState('');
  const [orgPhone, setOrgPhone] = useState('');
  const [orgGst, setOrgGst] = useState('');
  const [orgDesc, setOrgDesc] = useState('');

  const [showBranchForm, setShowBranchForm] = useState(false);
  const [bName, setBName] = useState('');
  const [bCode, setBCode] = useState('');
  const [bAddress, setBAddress] = useState('');
  const [bCity, setBCity] = useState('Nashik');
  const [bArea, setBArea] = useState('College Road');
  const [bLat, setBLat] = useState(20.0063);
  const [bLng, setBLng] = useState(73.7582);

  const [inviteEmails, setInviteEmails] = useState<Record<string, string>>({});

  const loadOrgData = useCallback(async (org: Organization) => {
    try {
      const [br, an] = await Promise.all([
        shopService.getOrganizationBranches(org.id),
        adminService.getOrganizationAnalytics(org.id),
      ]);
      setBranches(br);
      setAnalytics(an);
      const staffMap: Record<string, BranchStaff[]> = {};
      await Promise.all(
        br.map(async (b) => {
          staffMap[b.id] = await shopService.listBranchManagers(b.id);
        })
      );
      setBranchManagers(staffMap);
    } catch {
      // ignore
    }
  }, []);

  const refresh = useCallback(async () => {
    try {
      const list = await shopService.getMyOrganizations();
      setOrgs(list);
      if (list.length > 0) {
        const target = selectedOrg ? list.find((o) => o.id === selectedOrg.id) || list[0] : list[0];
        setSelectedOrg(target);
        await loadOrgData(target);
      } else {
        setShowOrgForm(true);
      }
    } catch {
      // ignore
    }
  }, [loadOrgData, selectedOrg]);

  useEffect(() => {
    void refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleCreateOrg = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const created = await shopService.createOrganization({
        name: orgName,
        contactEmail: orgEmail,
        contactPhone: orgPhone,
        gstNumber: orgGst,
        description: orgDesc,
      });
      showToast('Organization registered and pending admin verification', 'success');
      setShowOrgForm(false);
      setSelectedOrg(created);
      await refresh();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleCreateBranch = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedOrg) return;
    try {
      await shopService.createBranch(selectedOrg.id, {
        name: bName,
        branchCode: bCode,
        address: bAddress,
        area: bArea,
        city: bCity,
        latitude: bLat,
        longitude: bLng,
      });
      showToast('Branch added and submitted for verification', 'success');
      setShowBranchForm(false);
      setBName('');
      setBCode('');
      setBAddress('');
      await loadOrgData(selectedOrg);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleInviteManager = async (branchId: string) => {
    const email = inviteEmails[branchId]?.trim();
    if (!email) return;
    try {
      await shopService.assignBranchManager(branchId, email);
      showToast(`Invitation sent to ${email}`, 'success');
      setInviteEmails((prev) => ({ ...prev, [branchId]: '' }));
      if (selectedOrg) await loadOrgData(selectedOrg);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleRemoveManager = async (branchId: string, staffId: string) => {
    try {
      await shopService.removeBranchManager(branchId, staffId);
      showToast('Branch manager assignment removed', 'info');
      if (selectedOrg) await loadOrgData(selectedOrg);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const cityObj = SUPPORTED_CITIES.find((c) => c.name === bCity) || SUPPORTED_CITIES[0];

  return (
    <DashboardLayout
      title="Retail Chain Organization"
      subtitle="Manage branches, assign branch managers, and monitor consolidated branch analytics."
      navItems={ORG_NAV}
      actions={
        selectedOrg ? (
          <button
            type="button"
            onClick={() => setShowBranchForm((v) => !v)}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
          >
            <Plus className="w-4 h-4" /> Add Branch
          </button>
        ) : null
      }
    >
      <div className="space-y-6">
        {showOrgForm && (
          <form onSubmit={handleCreateOrg} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Register Retail Chain Organization</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <input
                required
                value={orgName}
                onChange={(e) => setOrgName(e.target.value)}
                placeholder="Organization Name (e.g., Sahyadri Fresh Mart)"
                className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <input
                required
                type="email"
                value={orgEmail}
                onChange={(e) => setOrgEmail(e.target.value)}
                placeholder="Contact Email"
                className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <input
                value={orgPhone}
                onChange={(e) => setOrgPhone(e.target.value)}
                placeholder="Contact Phone"
                className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <input
                value={orgGst}
                onChange={(e) => setOrgGst(e.target.value)}
                placeholder="GST Number (Optional)"
                className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
            </div>
            <textarea
              rows={2}
              value={orgDesc}
              onChange={(e) => setOrgDesc(e.target.value)}
              placeholder="Organization description"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
            />
            <button type="submit" className="px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
              Register Organization
            </button>
          </form>
        )}

        {selectedOrg && (
          <>
            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card flex flex-wrap items-center justify-between gap-4">
              <div>
                <div className="flex items-center gap-2.5">
                  <Building2 className="w-5 h-5 text-brand-600" />
                  <h2 className="text-xl font-extrabold text-slate-900">{selectedOrg.name}</h2>
                  <StatusBadge status={selectedOrg.verificationStatus} />
                </div>
                <p className="mt-1 text-sm text-slate-600">{selectedOrg.description}</p>
              </div>
              {orgs.length > 1 && (
                <select
                  value={selectedOrg.id}
                  onChange={(e) => {
                    const next = orgs.find((o) => o.id === e.target.value);
                    if (next) {
                      setSelectedOrg(next);
                      void loadOrgData(next);
                    }
                  }}
                  className="px-3 py-2 rounded-xl border border-slate-200 text-sm font-semibold"
                >
                  {orgs.map((o) => (
                    <option key={o.id} value={o.id}>{o.name}</option>
                  ))}
                </select>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
              <StatCard label="Total Branches" value={analytics?.totalBranches ?? 0} icon={<GitBranch className="w-5 h-5" />} />
              <StatCard label="Active Verified Branches" value={analytics?.activeBranches ?? 0} icon={<Building2 className="w-5 h-5" />} />
              <StatCard label="Branch Offers" value={analytics?.totalOffers ?? 0} icon={<Users className="w-5 h-5" />} />
              <StatCard label="Consolidated Views" value={analytics?.totalViews ?? 0} subtext={`${analytics?.totalDirectionsClicks ?? 0} directions clicks`} icon={<LayoutDashboard className="w-5 h-5" />} />
            </div>

            {showBranchForm && (
              <form onSubmit={handleCreateBranch} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
                <h3 className="text-lg font-bold text-slate-900">Create New Branch</h3>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                  <input
                    required
                    value={bName}
                    onChange={(e) => setBName(e.target.value)}
                    placeholder="Branch Name (e.g., Mart — Indira Nagar)"
                    className="sm:col-span-2 px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                  />
                  <input
                    value={bCode}
                    onChange={(e) => setBCode(e.target.value)}
                    placeholder="Branch Code (optional)"
                    className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                  />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                  <select
                    value={bCity}
                    onChange={(e) => setBCity(e.target.value)}
                    className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
                  >
                    {SUPPORTED_CITIES.map((c) => <option key={c.name} value={c.name}>{c.name}</option>)}
                  </select>
                  <select
                    value={bArea}
                    onChange={(e) => {
                      const found = cityObj.areas.find((a) => a.name === e.target.value);
                      setBArea(e.target.value);
                      if (found) {
                        setBLat(found.latitude);
                        setBLng(found.longitude);
                      }
                    }}
                    className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
                  >
                    {cityObj.areas.filter((a) => !a.name.startsWith('All ')).map((a) => (
                      <option key={a.name} value={a.name}>{a.name}</option>
                    ))}
                  </select>
                  <input
                    required
                    value={bAddress}
                    onChange={(e) => setBAddress(e.target.value)}
                    placeholder="Branch Street Address"
                    className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                  />
                </div>
                <LocationPickerMap latitude={bLat} longitude={bLng} onChange={(lat, lng) => { setBLat(lat); setBLng(lng); }} />
                <div className="flex gap-3">
                  <button type="submit" className="px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
                    Create Branch
                  </button>
                  <button type="button" onClick={() => setShowBranchForm(false)} className="px-4 py-2.5 rounded-xl border border-slate-200 text-sm font-semibold">
                    Cancel
                  </button>
                </div>
              </form>
            )}

            <div className="space-y-4">
              <h3 className="text-lg font-bold text-slate-900">Branches & Branch Managers</h3>
              <p className="text-xs text-slate-500">
                Note: Branch managers publish and manage branch-specific offers for their assigned branch only.
              </p>
              {branches.length === 0 ? (
                <EmptyState title="No branches yet" description="Add your first branch and assign a branch manager." />
              ) : (
                branches.map((branch) => {
                  const managers = branchManagers[branch.id] || [];
                  const perf = analytics?.branchPerformance.find((p) => p.branchId === branch.id);
                  return (
                    <div key={branch.id} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
                      <div className="flex flex-wrap items-start justify-between gap-3">
                        <div>
                          <div className="flex items-center gap-2">
                            <h4 className="text-lg font-bold text-slate-900">{branch.name}</h4>
                            <StatusBadge status={branch.verificationStatus} />
                          </div>
                          <p className="text-xs text-slate-500 mt-0.5">
                            {branch.address}, {branch.area}, {branch.city} {branch.branchCode ? `• Code: ${branch.branchCode}` : ''}
                          </p>
                        </div>
                        {perf && (
                          <div className="text-xs text-slate-600 font-semibold">
                            {perf.activeOffers} active offers • {perf.totalViews} views • {perf.directionsClicks} directions
                          </div>
                        )}
                      </div>

                      <div className="pt-3 border-t border-slate-100">
                        <div className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Assigned Managers</div>
                        <div className="space-y-2 mb-3">
                          {managers.length === 0 ? (
                            <p className="text-xs text-slate-500">No manager assigned yet.</p>
                          ) : (
                            managers.map((m) => (
                              <div key={m.id} className="flex items-center justify-between gap-2 bg-slate-50 rounded-xl px-3 py-2 text-xs">
                                <div>
                                  <span className="font-semibold text-slate-900">{m.invitedEmail}</span>{' '}
                                  <span className="text-slate-500">({m.status})</span>
                                </div>
                                <button
                                  type="button"
                                  onClick={() => handleRemoveManager(branch.id, m.id)}
                                  className="text-rose-600 hover:text-rose-800 p-1"
                                  title="Remove branch manager"
                                >
                                  <Trash2 className="w-3.5 h-3.5" />
                                </button>
                              </div>
                            ))
                          )}
                        </div>

                        <div className="flex gap-2">
                          <input
                            type="email"
                            value={inviteEmails[branch.id] || ''}
                            onChange={(e) => setInviteEmails((prev) => ({ ...prev, [branch.id]: e.target.value }))}
                            placeholder="Invite branch manager by email..."
                            className="flex-1 px-3 py-2 rounded-xl border border-slate-200 text-xs"
                          />
                          <button
                            type="button"
                            onClick={() => handleInviteManager(branch.id)}
                            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-brand-600 text-white text-xs font-semibold hover:bg-brand-700"
                          >
                            <UserPlus className="w-3.5 h-3.5" /> Invite Manager
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </>
        )}
      </div>
    </DashboardLayout>
  );
}
