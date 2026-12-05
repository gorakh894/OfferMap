import React, { useState } from 'react';
import { Upload, Loader2 } from 'lucide-react';
import { offerService } from '../../services/offerService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';

interface ImageUploaderProps {
  label: string;
  value?: string;
  folder?: string;
  onChange: (url: string) => void;
}

export function ImageUploader({ label, value, folder = 'general', onChange }: ImageUploaderProps) {
  const [uploading, setUploading] = useState(false);
  const { showToast } = useToast();

  const handleFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const url = await offerService.uploadImage(file, folder);
      onChange(url);
      showToast('Image uploaded successfully', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Failed to upload image'), 'error');
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="space-y-2">
      <label className="block text-sm font-semibold text-slate-700">{label}</label>
      <div className="flex flex-col sm:flex-row gap-3 items-start sm:items-center">
        <label className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-200 bg-white text-sm font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer transition shrink-0">
          {uploading ? <Loader2 className="w-4 h-4 animate-spin text-brand-600" /> : <Upload className="w-4 h-4 text-brand-600" />}
          <span>{uploading ? 'Uploading...' : 'Upload Image'}</span>
          <input
            type="file"
            accept="image/png,image/jpeg,image/webp"
            onChange={handleFile}
            disabled={uploading}
            className="hidden"
          />
        </label>
        <input
          type="url"
          value={value || ''}
          onChange={(e) => onChange(e.target.value)}
          placeholder="Or paste an image URL (https://...)"
          className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />
      </div>
      {value && (
        <img
          src={value}
          alt={label}
          className="h-24 w-40 object-cover rounded-xl border border-slate-200"
        />
      )}
    </div>
  );
}
