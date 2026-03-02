import { Router } from 'express';
import rateLimit from 'express-rate-limit';
import { z } from 'zod';
import { authMiddleware, hashPassword, signToken, verifyPassword, requireRoles, AuthRequest } from './auth';
import { store } from './store';

const router = Router();

const signupSchema = z.object({
  email: z.string().email().optional(),
  phone: z.string().min(6).max(20).optional(),
  password: z.string().min(8),
  nickname: z.string().min(1).max(50).optional(),
});

const loginSchema = z.object({
  identifier: z.string().min(3),
  password: z.string().min(1),
});

const updateInfoSchema = z.object({
  nickname: z.string().min(1).max(50).optional(),
  avatarUrl: z.string().url().optional(),
  contact: z.string().max(100).optional(),
  password: z.string().min(8).optional(),
});

const setRoleSchema = z.object({
  userId: z.string(),
  roles: z.array(z.enum(['admin', 'user', 'guest'])),
});

const setStatusSchema = z.object({
  userId: z.string(),
  status: z.enum(['active', 'disabled', 'pending']),
});

const authLimiter = rateLimit({
  windowMs: 60 * 1000,
  max: 20,
});

router.post('/user/signup', authLimiter, async (req, res) => {
  const parsed = signupSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ message: '参数错误', errors: parsed.error.flatten() });
  }
  const { email, phone, password, nickname } = parsed.data;
  if (!email && !phone) {
    return res.status(400).json({ message: '邮箱或手机号必填其一' });
  }
  if (email && store.findUserByEmailOrPhone(email)) {
    return res.status(409).json({ message: '邮箱已被注册' });
  }
  if (phone && store.findUserByEmailOrPhone(phone)) {
    return res.status(409).json({ message: '手机号已被注册' });
  }
  const passwordHash = await hashPassword(password);
  const user = store.createUser({ email, phone, passwordHash, nickname });
  store.addLog({ userId: user.id, action: 'signup', detail: '用户注册', ip: req.ip });
  return res.status(201).json({ id: user.id, status: user.status });
});

router.post('/user/login', authLimiter, async (req, res) => {
  const parsed = loginSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ message: '参数错误' });
  }
  const { identifier, password } = parsed.data;
  const user = store.findUserByEmailOrPhone(identifier);
  if (!user || !user.passwordHash) {
    return res.status(401).json({ message: '账号或密码错误' });
  }

  const ok = await verifyPassword(password, user.passwordHash);
  if (!ok) {
    return res.status(401).json({ message: '账号或密码错误' });
  }
  if (user.status !== 'active') {
    return res.status(403).json({ message: '用户状态异常' });
  }
  const token = signToken(user);
  store.addLog({ userId: user.id, action: 'login', detail: '用户登录', ip: req.ip });
  return res.json({ token });
});

router.get('/user/info', authMiddleware, (req: AuthRequest, res) => {
  const user = req.user!;
  return res.json({
    id: user.id,
    email: user.email,
    phone: user.phone,
    nickname: user.nickname,
    avatarUrl: user.avatarUrl,
    contact: user.contact,
    roles: user.roles,
    status: user.status,
    createdAt: user.createdAt,
  });
});

router.put('/user/info', authMiddleware, async (req: AuthRequest, res) => {
  const parsed = updateInfoSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ message: '参数错误', errors: parsed.error.flatten() });
  }
  const user = req.user!;
  const { password, ...rest } = parsed.data;
  const updated = store.updateUser(user.id, rest);
  if (!updated) {
    return res.status(404).json({ message: '用户不存在' });
  }
  if (password) {
    updated.passwordHash = await hashPassword(password);
  }
  store.addLog({ userId: user.id, action: 'update_info', detail: '更新个人信息', ip: req.ip });
  return res.json({ message: '更新成功' });
});

router.get('/user/list', authMiddleware, requireRoles(['admin']), (req, res) => {
  const users = store.listUsers();
  return res.json(
    users.map((u) => ({
      id: u.id,
      email: u.email,
      phone: u.phone,
      nickname: u.nickname,
      roles: u.roles,
      status: u.status,
      createdAt: u.createdAt,
    })),
  );
});

router.put('/user/role', authMiddleware, requireRoles(['admin']), (req, res) => {
  const parsed = setRoleSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ message: '参数错误', errors: parsed.error.flatten() });
  }
  const { userId, roles } = parsed.data;
  const updated = store.setUserRoles(userId, roles);
  if (!updated) {
    return res.status(404).json({ message: '用户不存在' });
  }
  store.addLog({
    userId: (req as AuthRequest).user?.id ?? null,
    action: 'set_role',
    detail: `设置用户角色: ${userId} -> ${roles.join(',')}`,
    ip: req.ip,
  });
  return res.json({ message: '角色更新成功' });
});

router.put('/user/status', authMiddleware, requireRoles(['admin']), (req, res) => {
  const parsed = setStatusSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ message: '参数错误', errors: parsed.error.flatten() });
  }
  const { userId, status } = parsed.data;
  const updated = store.setUserStatus(userId, status);
  if (!updated) {
    return res.status(404).json({ message: '用户不存在' });
  }
  store.addLog({
    userId: (req as AuthRequest).user?.id ?? null,
    action: 'set_status',
    detail: `设置用户状态: ${userId} -> ${status}`,
    ip: req.ip,
  });
  return res.json({ message: '状态更新成功' });
});

router.get('/logs', authMiddleware, requireRoles(['admin']), (req, res) => {
  const logs = store.listLogs();
  return res.json(logs);
});

export default router;

