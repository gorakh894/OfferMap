import { MapContainer, TileLayer, Marker, useMapEvents, useMap } from 'react-leaflet';
import L from 'leaflet';
import { useEffect } from 'react';

interface LocationPickerMapProps {
  latitude: number;
  longitude: number;
  onChange: (lat: number, lng: number) => void;
}

const pinIcon = L.divIcon({
  className: 'offermap-picker-pin',
  html: `<div style="
    width:26px;
    height:26px;
    border-radius:9999px 9999px 9999px 0;
    background:#4F46E5;
    transform:rotate(-45deg) translate(-35%,-65%);
    border:3px solid #ffffff;
    box-shadow:0 4px 12px rgba(49,46,129,0.4);
  "></div>`,
  iconSize: [0, 0],
  iconAnchor: [0, 0],
});

function ClickHandler({ onChange }: { onChange: (lat: number, lng: number) => void }) {
  useMapEvents({
    click(e) {
      onChange(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6)));
    },
  });
  return null;
}

function Recenter({ latitude, longitude }: { latitude: number; longitude: number }) {
  const map = useMap();
  useEffect(() => {
    map.setView([latitude, longitude], map.getZoom(), { animate: true });
  }, [latitude, longitude, map]);
  return null;
}

export function LocationPickerMap({ latitude, longitude, onChange }: LocationPickerMapProps) {
  return (
    <div className="space-y-2">
      <div className="h-64 w-full rounded-xl overflow-hidden border border-slate-200 bg-slate-100">
        <MapContainer center={[latitude, longitude]} zoom={14} className="w-full h-full">
          <TileLayer
            attribution='&copy; OpenStreetMap contributors'
            url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
          />
          <Recenter latitude={latitude} longitude={longitude} />
          <ClickHandler onChange={onChange} />
          <Marker
            position={[latitude, longitude]}
            icon={pinIcon}
            draggable
            eventHandlers={{
              dragend(e) {
                const pos = e.target.getLatLng();
                onChange(Number(pos.lat.toFixed(6)), Number(pos.lng.toFixed(6)));
              },
            }}
          />
        </MapContainer>
      </div>
      <p className="text-xs text-slate-500">
        Click anywhere on the map or drag the pin to set exact shop coordinates ({latitude.toFixed(5)}, {longitude.toFixed(5)}).
      </p>
    </div>
  );
}
