export interface CityAreaOption {
  name: string;
  latitude: number;
  longitude: number;
}

export interface CityConfig {
  name: string;
  state: string;
  latitude: number;
  longitude: number;
  areas: CityAreaOption[];
}

export const SUPPORTED_CITIES: CityConfig[] = [
  {
    name: 'Nashik',
    state: 'Maharashtra',
    latitude: 19.9975,
    longitude: 73.7898,
    areas: [
      { name: 'All Nashik', latitude: 19.9975, longitude: 73.7898 },
      { name: 'College Road', latitude: 20.0063, longitude: 73.7582 },
      { name: 'Gangapur Road', latitude: 20.0145, longitude: 73.7492 },
      { name: 'Indira Nagar', latitude: 19.9748, longitude: 73.7811 },
      { name: 'Pathardi Phata', latitude: 19.9565, longitude: 73.7662 },
      { name: 'MG Road', latitude: 20.0021, longitude: 73.7859 },
      { name: 'Panchavati', latitude: 20.0112, longitude: 73.7966 },
      { name: 'Cidco', latitude: 19.9693, longitude: 73.7544 },
      { name: 'Nashik Road', latitude: 19.9532, longitude: 73.8336 },
      { name: 'Satpur', latitude: 20.0014, longitude: 73.7224 },
      { name: 'Ambad', latitude: 19.9486, longitude: 73.7392 },
      { name: 'Untwadi', latitude: 19.9918, longitude: 73.7606 },
    ],
  },
  {
    name: 'Pune',
    state: 'Maharashtra',
    latitude: 18.5204,
    longitude: 73.8567,
    areas: [
      { name: 'All Pune', latitude: 18.5204, longitude: 73.8567 },
      { name: 'FC Road', latitude: 18.5228, longitude: 73.8414 },
      { name: 'Kothrud', latitude: 18.5074, longitude: 73.8077 },
      { name: 'Viman Nagar', latitude: 18.5679, longitude: 73.9143 },
    ],
  },
];

export const RADIUS_OPTIONS_KM = [1, 2, 5, 10, 15, 25];
