import axios from 'axios';

export interface UserInfo {
  id: string;
  email?: string;
  phone?: string;
  nickname?: string;
  avatarUrl?: string;
  contact?: string;
  roles: string[];
  status: string;
}

const api = axios.create({
  baseURL: '/api',
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers = config.headers ?? {};
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export async function signup(payload: {
  email?: string;
  phone?: string;
  password: string;
  nickname?: string;
}) {
  return api.post('/user/signup', payload);
}

export async function login(payload: { identifier: string; password: string }) {
  const res = await api.post<{ token: string }>('/user/login', payload);
  localStorage.setItem('token', res.data.token);
  return res.data;
}

export async function fetchMe() {
  const res = await api.get<UserInfo>('/user/info');
  return res.data;
}

export async function updateMe(payload: {
  nickname?: string;
  avatarUrl?: string;
  contact?: string;
  password?: string;
}) {
  return api.put('/user/info', payload);
}

export async function fetchUsers() {
  const res = await api.get<UserInfo[]>('/user/list');
  return res.data;
}

export async function setUserRole(payload: { userId: string; roles: string[] }) {
  return api.put('/user/role', payload);
}

export async function setUserStatus(payload: { userId: string; status: string }) {
  return api.put('/user/status', payload);
}

