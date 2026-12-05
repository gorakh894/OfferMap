import { useEffect, useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Loader2, Tag, LayoutDashboard, Store } from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { ImageUploader } from '../../components/forms/ImageUploader';
import { offerService } from '../../services/offerService';
import { shopService } from '../../services/shopService';
import { getApiErrorMessage } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { Category, Shop } from '../../types';

const offerSchema = z.object({
  shopId: z.string().min(1, 'Please select a shop or branch'),
  title: z.string().min(3, 'Title is required (min 3 chars)').max(200),
  description: z.string().min(10, 'Description must be at least 10 characters'),
  categoryId: z.string().min(1, 'Category is required'),
  discountType: z.enum(['PERCENTAGE', 'FIXED_AMOUNT', 'BOGO', 'SPECIAL_PROMOTION']),
  discountValue: z.string().optional(),
  discountLabel: z.string().optional(),
  promoCode: z.string().max(50).optional(),
  termsAndConditions: z.string().optional(),
  startDate: z.string().min(1, 'Start date is required'),
  expiryDate: z.string().min(1, 'Expiry date is required'),
  status: z.enum(['DRAFT', 'ACTIVE', 'PAUSED']),
});

type OfferFormValues = z.infer<typeof offerSchema>;

function toDatetimeLocal(iso?: string): string {
  const d = iso ? new Date(iso) : new Date();
  const offset = d.getTimezoneOffset() * 60000;
  return new Date(d.getTime() - offset).toISOString().slice(0, 16);
}

export function OfferFormPage() {
  const { offerId } = useParams<{ offerId: string }>();
  const [searchParams] = useSearchParams();
  const isEditing = Boolean(offerId);

  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [shops, setShops] = useState<Shop[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [imageUrl, setImageUrl] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const isBranchRole = user?.role === 'BRANCH_MANAGER';
  const backPath = isBranchRole ? '/branch/dashboard' : '/retailer/offers';

  const {
    register,
    handleSubmit,
    watch,
    reset,
    formState: { errors },
  } = useForm<OfferFormValues>({
    resolver: zodResolver(offerSchema),
    defaultValues: {
      shopId: searchParams.get('shopId') || '',
      discountType: 'PERCENTAGE',
      status: 'ACTIVE',
      startDate: toDatetimeLocal(),
      expiryDate: toDatetimeLocal(new Date(Date.now() + 14 * 86400000).toISOString()),
    },
  });

  const discountType = watch('discountType');

  useEffect(() => {
    Promise.all([
      isBranchRole ? shopService.getMyBranches() : shopService.getMyShops(),
      offerService.getCategories(),
    ])
      .then(([s, c]) => {
        setShops(s);
        setCategories(c);
        if (!isEditing && s.length > 0 && !searchParams.get('shopId')) {
          reset((prev) => ({
            ...prev,
            shopId: s[0].id,
            categoryId: c[0]?.id || '',
            status: s[0].verificationStatus === 'VERIFIED' ? 'ACTIVE' : 'DRAFT',
          }));
        }
      })
      .catch(() => {});
  }, [isBranchRole, isEditing, reset, searchParams]);

  useEffect(() => {
    if (!offerId) return;
    offerService
      .getOffer(offerId)
      .then((o) => {
        setImageUrl(o.imageUrl || '');
        reset({
          shopId: o.shopId,
          title: o.title,
          description: o.description,
          categoryId: o.categoryId,
          discountType: o.discountType,
          discountValue: o.discountValue !== undefined && o.discountValue !== null ? String(o.discountValue) : '',
          discountLabel: o.discountLabel,
          promoCode: o.promoCode || '',
          termsAndConditions: o.termsAndConditions || '',
          startDate: toDatetimeLocal(o.startDate),
          expiryDate: toDatetimeLocal(o.expiryDate),
          status: o.status === 'ACTIVE' || o.status === 'PAUSED' || o.status === 'DRAFT' ? o.status : 'DRAFT',
        });
      })
      .catch((err) => showToast(getApiErrorMessage(err), 'error'));
  }, [offerId, reset, showToast]);

  const onSubmit = async (values: OfferFormValues) => {
    setSubmitting(true);
    try {
      const payload = {
        title: values.title,
        description: values.description,
        categoryId: values.categoryId,
        discountType: values.discountType,
        discountValue: values.discountValue ? Number(values.discountValue) : undefined,
        discountLabel: values.discountLabel || undefined,
        promoCode: values.promoCode || undefined,
        termsAndConditions: values.termsAndConditions || undefined,
        imageUrl: imageUrl || undefined,
        startDate: new Date(values.startDate).toISOString(),
        expiryDate: new Date(values.expiryDate).toISOString(),
        status: values.status,
      };

      if (isEditing && offerId) {
        await offerService.updateOffer(offerId, payload);
        showToast('Offer updated successfully!', 'success');
      } else if (isBranchRole) {
        await offerService.createBranchOffer(values.shopId, payload);
        showToast('Branch offer published!', 'success');
      } else {
        await offerService.createOffer(values.shopId, payload);
        showToast('Offer created!', 'success');
      }
      navigate(backPath);
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Failed to save offer'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const navItems = isBranchRole
    ? [{ label: 'Branch Dashboard', to: '/branch/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> }]
    : [
        { label: 'Overview', to: '/retailer/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> },
        { label: 'My Shops', to: '/retailer/shops', icon: <Store className="w-4 h-4" /> },
        { label: 'Manage Offers', to: '/retailer/offers', icon: <Tag className="w-4 h-4" /> },
      ];

  return (
    <DashboardLayout
      title={isEditing ? 'Edit Offer' : 'Create New Offer'}
      subtitle="Configure discount details, validity dates, and terms."
      navItems={navItems}
    >
      <form
        onSubmit={handleSubmit(onSubmit)}
        className="bg-white rounded-2xl border border-slate-200 p-6 sm:p-8 shadow-card space-y-5 max-w-3xl"
      >
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">
              {isBranchRole ? 'Assigned Branch' : 'Shop'}
            </label>
            <select
              disabled={isEditing}
              {...register('shopId')}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white disabled:bg-slate-100"
            >
              <option value="">Select shop...</option>
              {shops.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name} ({s.verificationStatus})
                </option>
              ))}
            </select>
            {errors.shopId && <p className="mt-1 text-xs text-rose-600">{errors.shopId.message}</p>}
          </div>

          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Category</label>
            <select
              {...register('categoryId')}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
            >
              <option value="">Select category...</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
            {errors.categoryId && <p className="mt-1 text-xs text-rose-600">{errors.categoryId.message}</p>}
          </div>
        </div>

        <div>
          <label className="block text-sm font-semibold text-slate-700 mb-1">Offer Title</label>
          <input
            type="text"
            {...register('title')}
            placeholder="e.g., Flat 35% OFF Festive Collection"
            className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
          />
          {errors.title && <p className="mt-1 text-xs text-rose-600">{errors.title.message}</p>}
        </div>

        <div>
          <label className="block text-sm font-semibold text-slate-700 mb-1">Description</label>
          <textarea
            rows={3}
            {...register('description')}
            placeholder="Describe what customers get and which items are included..."
            className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
          />
          {errors.description && <p className="mt-1 text-xs text-rose-600">{errors.description.message}</p>}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Discount Type</label>
            <select
              {...register('discountType')}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
            >
              <option value="PERCENTAGE">Percentage Discount (%)</option>
              <option value="FIXED_AMOUNT">Fixed Amount (₹)</option>
              <option value="BOGO">Buy One Get One</option>
              <option value="SPECIAL_PROMOTION">Special Promotion</option>
            </select>
          </div>

          {(discountType === 'PERCENTAGE' || discountType === 'FIXED_AMOUNT') && (
            <div>
              <label className="block text-sm font-semibold text-slate-700 mb-1">
                {discountType === 'PERCENTAGE' ? 'Discount %' : 'Amount (₹)'}
              </label>
              <input
                type="number"
                step="0.01"
                {...register('discountValue')}
                placeholder={discountType === 'PERCENTAGE' ? '30' : '500'}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
            </div>
          )}

          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Badge Label (Optional)</label>
            <input
              type="text"
              {...register('discountLabel')}
              placeholder="Auto-generated if blank"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
            />
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Start Date & Time</label>
            <input
              type="datetime-local"
              {...register('startDate')}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Expiry Date & Time</label>
            <input
              type="datetime-local"
              {...register('expiryDate')}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Status</label>
            <select
              {...register('status')}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm bg-white"
            >
              <option value="ACTIVE">ACTIVE (Public if verified)</option>
              <option value="DRAFT">DRAFT</option>
              <option value="PAUSED">PAUSED</option>
            </select>
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-semibold text-slate-700 mb-1">Store Promo Code (Optional)</label>
            <input
              type="text"
              {...register('promoCode')}
              placeholder="e.g. NASHIK25"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
            />
          </div>
          <ImageUploader label="Offer Banner Image (Optional)" value={imageUrl} folder="offers" onChange={setImageUrl} />
        </div>

        <div>
          <label className="block text-sm font-semibold text-slate-700 mb-1">Terms & Conditions</label>
          <textarea
            rows={2}
            {...register('termsAndConditions')}
            placeholder="Minimum purchase amount, valid days, exclusions..."
            className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
          />
        </div>

        <div className="flex items-center gap-3 pt-2">
          <button
            type="submit"
            disabled={submitting}
            className="inline-flex items-center gap-2 px-6 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700 disabled:opacity-60"
          >
            {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
            {isEditing ? 'Update Offer' : 'Publish Offer'}
          </button>
          <button
            type="button"
            onClick={() => navigate(backPath)}
            className="px-5 py-2.5 rounded-xl border border-slate-200 text-sm font-semibold text-slate-700"
          >
            Cancel
          </button>
        </div>
      </form>
    </DashboardLayout>
  );
}
