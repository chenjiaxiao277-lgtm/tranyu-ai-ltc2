import { Request, Response, NextFunction } from 'express';
import jwt from 'jsonwebtoken';
import bcrypt from 'bcryptjs';
import { store } from './store';
import { User, UserRole } from './types';

const JWT_SECRET = process.env.JWT_SECRET || 'dev-secret';
const JWT_EXPIRES_IN = '2h';

export interface AuthRequest extends Request {
  user?: User;
}

export async function hashPassword(password: string): Promise<string> {
  const salt = await bcrypt.genSalt(10);
  return bcrypt.hash(password, salt);
}

export async function verifyPassword(
  password: string,
  hash: string,
): Promise<boolean> {
  return bcrypt.compare(password, hash);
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
