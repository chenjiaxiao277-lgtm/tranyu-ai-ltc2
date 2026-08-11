import { Request, Response, NextFunction } from 'express';
import jwt from 'jsonwebtoken';
import { randomBytes, scrypt as _scrypt, timingSafeEqual } from 'crypto';
import { promisify } from 'util';
import { store } from './store';
import { User, UserRole } from './types';

const JWT_SECRET = process.env.JWT_SECRET || 'dev-secret';
const JWT_EXPIRES_IN = '2h';

export interface AuthRequest extends Request {
  user?: User;
}

const scrypt = promisify(_scrypt);

export async function hashPassword(password: string): Promise<string> {
  const salt = randomBytes(16).toString('hex');
  const derivedKey = (await scrypt(password, salt, 64)) as Buffer;
  return `${salt}:${derivedKey.toString('hex')}`;
}

export async function verifyPassword(
  password: string,
  hash: string,
): Promise<boolean> {
  const [salt, key] = hash.split(':');
  if (!salt || !key) return false;
  const derivedKey = (await scrypt(password, salt, 64)) as Buffer;
  const keyBuffer = Buffer.from(key, 'hex');
  return timingSafeEqual(derivedKey, keyBuffer);
}

export function signToken(user: User): string {
  return jwt.sign(
    {
      sub: user.id,
      roles: user.roles,
      status: user.status,
    },
    JWT_SECRET,
    { expiresIn: JWT_EXPIRES_IN },
  );
}

export function authMiddleware(
  req: AuthRequest,
  res: Response,
  next: NextFunction,
) {
  const authHeader = req.headers.authorization;
  if (!authHeader?.startsWith('Bearer ')) {
    return res.status(401).json({ message: '未登录' });
  }
  const token = authHeader.slice(7);
  try {
    const payload = jwt.verify(token, JWT_SECRET) as {
      sub: string;
      roles: UserRole[];
      status: string;
    };
    const user = store.findUserById(payload.sub);
    if (!user) {
      return res.status(401).json({ message: '用户不存在' });
    }
    if (user.status !== 'active') {
      return res.status(403).json({ message: '用户状态异常' });
    }
    req.user = user;
    next();
  } catch (e) {
    return res.status(401).json({ message: '无效的令牌' });
  }
}

export function requireRoles(roles: UserRole[]) {
  return (req: AuthRequest, res: Response, next: NextFunction) => {
    const user = req.user;
    if (!user) {
      return res.status(401).json({ message: '未登录' });
    }
    if (!user.roles.some((r) => roles.includes(r))) {
      return res.status(403).json({ message: '权限不足' });
    }
    next();
  };
}
