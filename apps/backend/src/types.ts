export type UserRole = 'admin' | 'user' | 'guest';

export type UserStatus = 'active' | 'disabled' | 'pending';

export interface User {
  id: string;
  email?: string;
  phone?: string;
  passwordHash: string;
  nickname?: string;
  avatarUrl?: string;
  contact?: string;
  roles: UserRole[];
  status: UserStatus;
  createdAt: Date;
  updatedAt: Date;
}

export interface AuditLog {
  id: string;
  userId: string | null;
  action: string;
  detail?: string;
  createdAt: Date;
  ip?: string;
}
