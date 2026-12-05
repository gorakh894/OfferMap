import { useEffect, useState } from 'react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatusBadge } from '../../components/common/UiPrimitives';
import { LocationPickerMap } from '../../components/maps/LocationPickerMap';
import { ImageUploader } from '../../components/forms/ImageUploader';
import { RETAILER_NAV } from './RetailerDashboardPage';
import { shopService } from '../../services/shopService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import { SUPPORTED_CITIES } from '../../utils/constants';
import type { Shop } from '../../types';

export function ShopManagementPage() {
  const { showToast } = useToast();
  const [shops, setShops] = useState<Shop[]>([]);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [address, setAddress] = useState('');
  const [city, setCity] = useState('Nashik');
  const [area, setArea] = useState('College Road');
  const [pincode, setPincode] = useState('422005');
  const [phone, setPhone] = useState('');
  const [openingHours, setOpeningHours] = useState('10:00 AM - 9:30 PM');
  const [latitude, setLatitude] = useState(20.0063);
  const [longitude, setLongitude] = useState(73.7582);
  const [logoUrl, setLogoUrl] = useState('');
  const [saving, setSaving] = useState(false);

  const cityObj = SUPPORTED_CITIES.find((c) => c.name === city) || SUPPORTED_CITIES[0];

  const loadShops = () => {
    shopService.getMyShops().then((list) => {
      setShops(list);
      if (list.length === 0) setShowForm(true);
    }).catch(() => {});
  };

  useEffect(() => {
    loadShops();
  }, []);

  const startEdit = (shop: Shop) => {
    setEditingId(shop.id);
    setName(shop.name);
    setDescription(shop.description || '');
    setAddress(shop.address);
    setCity(shop.city);
    setArea(shop.area);
    setPincode(shop.pincode || '');
    setPhone(shop.phone || '');
    setOpeningHours(shop.openingHours || '');
    setLatitude(shop.latitude);
    setLongitude(shop.longitude);
    setLogoUrl(shop.logoUrl || '');
    setShowForm(true);
  };

  const resetForm = () => {
    setEditingId(null);
    setName('');
    setDescription('');
    setAddress('');
    setCity('Nashik');
    setArea('College Road');
    setLatitude(20.0063);
    setLongitude(73.7582);
    setLogoUrl('');
    setShowForm(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        name,
        description,
        address,
        area,
        city,
        state: cityObj.state,
        pincode,
        latitude,
        longitude,
        phone,
        openingHours,
        logoUrl: logoUrl || undefined,
      };
      if (editingId) {
        await shopService.updateShop(editingId, payload);
        showToast('Shop profile updated', 'success');
      } else {
        await shopService.createShop(payload);
        showToast('Shop registered and submitted for verification!', 'success');
      }
      setShowForm(false);
      loadShops();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleResubmit = async (shopId: string) => {
    try {
      await shopService.submitVerification(shopId);
      showToast('Verification resubmitted', 'success');
      loadShops();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <DashboardLayout
      title="My Shops"
      subtitle="Register your store, pin exact map coordinates, and manage verification."
      navItems={RETAILER_NAV}
      actions={
        <button
          type="button"
          onClick={resetForm}
          className="px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
        >
          + Register Shop
        </button>
      }
    >
      <div className="space-y-6">
        {showForm && (
          <form onSubmit={handleSave} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
            <h2 className="text-lg font-bold text-slate-900">
              {editingId ? 'Edit Shop Profile' : 'Register New Shop'}
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">Shop Name</label>
                <input
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g., Kulkarni Heritage Boutique"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                />
              </div>
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">Phone</label>
                <input
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                  placeholder="0253-2571122"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                />
              </div>
            </div>

            <div>
              <label className="block text-sm font-semibold text-slate-700 mb-1">Description</label>
              <textarea
                rows={2}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">City</label>
                <select
                  value={city}
                  onChange={(e) => setCity(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
                >
                  {SUPPORTED_CITIES.map((c) => (
                    <option key={c.name} value={c.name}>{c.name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">Area / Locality</label>
                <select
                  value={area}
                  onChange={(e) => {
                    const selected = cityObj.areas.find((a) => a.name === e.target.value);
                    setArea(e.target.value);
                    if (selected) {
                      setLatitude(selected.latitude);
                      setLongitude(selected.longitude);
                    }
                  }}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
                >
                  {cityObj.areas.filter((a) => !a.name.startsWith('All ')).map((a) => (
                    <option key={a.name} value={a.name}>{a.name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">Pincode</label>
                <input
                  value={pincode}
                  onChange={(e) => setPincode(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">Street Address</label>
                <input
                  required
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  placeholder="Shop No, Building, Landmark"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                />
              </div>
              <div>
                <label className="block text-sm font-semibold text-slate-700 mb-1">Opening Hours</label>
                <input
                  value={openingHours}
                  onChange={(e) => setOpeningHours(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
                />
              </div>
            </div>

            <ImageUploader label="Shop Logo / Cover Image" value={logoUrl} folder="shops" onChange={setLogoUrl} />

            <div>
              <label className="block text-sm font-semibold text-slate-700 mb-2">Exact Map Location</label>
              <LocationPickerMap
                latitude={latitude}
                longitude={longitude}
                onChange={(lat, lng) => {
                  setLatitude(lat);
                  setLongitude(lng);
                }}
              />
            </div>

            <div className="flex gap-3">
              <button
                type="submit"
                disabled={saving}
                className="px-6 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700 disabled:opacity-60"
              >
                {saving ? 'Saving...' : editingId ? 'Save Changes' : 'Submit Shop'}
              </button>
              <button
                type="button"
                onClick={() => setShowForm(false)}
                className="px-5 py-2.5 rounded-xl border border-slate-200 text-sm font-semibold text-slate-700"
              >
                Cancel
              </button>
            </div>
          </form>
        )}

        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          {shops.map((shop) => (
            <div key={shop.id} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-3">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h3 className="text-lg font-bold text-slate-900">{shop.name}</h3>
                  <p className="text-xs text-slate-500">{shop.address}, {shop.area}, {shop.city}</p>
                </div>
                <StatusBadge status={shop.verificationStatus} />
              </div>
              {shop.rejectionReason && (
                <p className="text-xs text-rose-700 bg-rose-50 border border-rose-200 rounded-xl p-2.5">
                  Rejection note: {shop.rejectionReason}
                </p>
              )}
              <div className="flex flex-wrap gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => startEdit(shop)}
                  className="px-3.5 py-1.5 rounded-xl border border-slate-200 text-xs font-semibold hover:bg-slate-50"
                >
                  Edit Profile & Pin
                </button>
                {shop.verificationStatus === 'REJECTED' && (
                  <button
                    type="button"
                    onClick={() => handleResubmit(shop.id)}
                    className="px-3.5 py-1.5 rounded-xl bg-brand-600 text-white text-xs font-semibold"
                  >
                    Resubmit Verification
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>
    </DashboardLayout>
  );
}
