import React, { createContext, useContext, useState } from 'react';
import { SUPPORTED_CITIES } from '../utils/constants';

export interface SelectedLocation {
  city: string;
  area: string;
  latitude: number;
  longitude: number;
  usingGps: boolean;
}

interface LocationContextValue {
  location: SelectedLocation;
  radiusKm: number;
  setRadiusKm: (r: number) => void;
  selectCityArea: (city: string, area?: string) => void;
  requestGpsLocation: () => Promise<{ ok: boolean; error?: string }>;
}

const DEFAULT_CITY = SUPPORTED_CITIES[0];

const LocationContext = createContext<LocationContextValue | undefined>(undefined);

export function LocationProvider({ children }: { children: React.ReactNode }) {
  const [location, setLocation] = useState<SelectedLocation>({
    city: DEFAULT_CITY.name,
    area: DEFAULT_CITY.areas[0].name,
    latitude: DEFAULT_CITY.latitude,
    longitude: DEFAULT_CITY.longitude,
    usingGps: false,
  });
  const [radiusKm, setRadiusKm] = useState<number>(5);

  const selectCityArea = (cityName: string, areaName?: string) => {
    const cityObj = SUPPORTED_CITIES.find((c) => c.name === cityName) || DEFAULT_CITY;
    const areaObj = areaName
      ? cityObj.areas.find((a) => a.name === areaName) || cityObj.areas[0]
      : cityObj.areas[0];
    setLocation({
      city: cityObj.name,
      area: areaObj.name,
      latitude: areaObj.latitude,
      longitude: areaObj.longitude,
      usingGps: false,
    });
  };

  const requestGpsLocation = (): Promise<{ ok: boolean; error?: string }> => {
    return new Promise((resolve) => {
      if (!navigator.geolocation) {
        resolve({ ok: false, error: 'Geolocation is not supported by your browser. Using manual city selection.' });
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          setLocation((prev) => ({
            ...prev,
            area: 'Current Location',
            latitude: pos.coords.latitude,
            longitude: pos.coords.longitude,
            usingGps: true,
          }));
          resolve({ ok: true });
        },
        () => {
          resolve({
            ok: false,
            error: 'Location permission denied. You can continue browsing using manual city & area selection.',
          });
        },
        { enableHighAccuracy: true, timeout: 8000 }
      );
    });
  };

  return (
    <LocationContext.Provider value={{ location, radiusKm, setRadiusKm, selectCityArea, requestGpsLocation }}>
      {children}
    </LocationContext.Provider>
  );
}

export function useUserLocation(): LocationContextValue {
  const ctx = useContext(LocationContext);
  if (!ctx) {
    throw new Error('useUserLocation must be used inside LocationProvider');
  }
  return ctx;
}
