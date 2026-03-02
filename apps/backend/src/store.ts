import { randomUUID } from 'crypto';
import { AuditLog, User, UserRole, UserStatus } from './types';

class InMemoryStore {
  users: User[] = [];
  logs: AuditLog[] = [];

  constructor() {
    // seed an admin user for convenience
    const now = new Date();
    this.users.push({
      id: randomUUID(),
      email: 'admin@example.com',
      passwordHash: '',
      roles: ['admin'],
      status: 'active',
      createdAt: now,
      updatedAt: now,
    });
  }

  createUser(data: {
    email?: string;
    phone?: string;
    passwordHash: string;
    nickname?: string;
    avatarUrl?: string;
    contact?: string;
  }): User {
    const now = new Date();
    const user: User = {
      id: randomUUID(),
      roles: ['user'],
      status: 'pending',
      createdAt: now,
      updatedAt: now,
      ...data,
    };
    this.users.push(user);
    return user;
  }

  findUserByEmailOrPhone(identifier: string): User | undefined {
    return this.users.find(
      (u) => u.email === identifier || u.phone === identifier,
    );
  }

  findUserById(id: string): User | undefined {
    return this.users.find((u) => u.id === id);
  }

  listUsers(): User[] {
    return [...this.users];
  }

  updateUser(
    id: string,
    patch: Partial<
      Omit<User, 'id' | 'createdAt' | 'updatedAt' | 'roles' | 'status'>
    >,
  ): User | undefined {
    const user = this.findUserById(id);
    if (!user) return undefined;
    Object.assign(user, patch);
    user.updatedAt = new Date();
    return user;
  }

  setUserRoles(id: string, roles: UserRole[]): User | undefined {
    const user = this.findUserById(id);
    if (!user) return undefined;
    user.roles = roles;
    user.updatedAt = new Date();
    return user;
  }

  setUserStatus(id: string, status: UserStatus): User | undefined {
    const user = this.findUserById(id);
    if (!user) return undefined;
    user.status = status;
    user.updatedAt = new Date();
    return user;
  }

  addLog(log: Omit<AuditLog, 'id' | 'createdAt'>): AuditLog {
    const entry: AuditLog = {
      id: randomUUID(),
      createdAt: new Date(),
      ...log,
    };
    this.logs.push(entry);
    return entry;
  }

  listLogs(): AuditLog[] {
    return [...this.logs];
  }
}

export const store = new InMemoryStore();
