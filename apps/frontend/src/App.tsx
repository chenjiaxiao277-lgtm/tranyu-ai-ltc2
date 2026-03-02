import React, { useEffect, useState } from 'react';
import {
  fetchMe,
  fetchUsers,
  login,
  setUserRole,
  setUserStatus,
  signup,
  updateMe,
  UserInfo,
} from './api';

type View = 'login' | 'signup' | 'profile' | 'admin';

export const App: React.FC = () => {
  const [view, setView] = useState<View>('login');
  const [me, setMe] = useState<UserInfo | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [users, setUsers] = useState<UserInfo[]>([]);

  useEffect(() => {
    (async () => {
      try {
        const info = await fetchMe();
        setMe(info);
        setView('profile');
      } catch {
        // ignore
      }
    })();
  }, []);

  const handleLogin = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const identifier = String(form.get('identifier') ?? '');
    const password = String(form.get('password') ?? '');
    setLoading(true);
    setError(null);
    try {
      await login({ identifier, password });
      const info = await fetchMe();
      setMe(info);
      setView('profile');
    } catch (err: any) {
      setError(err?.response?.data?.message ?? '登录失败');
    } finally {
      setLoading(false);
    }
  };

  const handleSignup = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const email = String(form.get('email') ?? '');
    const phone = String(form.get('phone') ?? '');
    const password = String(form.get('password') ?? '');
    const nickname = String(form.get('nickname') ?? '');
    setLoading(true);
    setError(null);
    try {
      await signup({
        email: email || undefined,
        phone: phone || undefined,
        password,
        nickname: nickname || undefined,
      });
      alert('注册成功，请等待管理员激活账户后再登录');
      setView('login');
    } catch (err: any) {
      setError(err?.response?.data?.message ?? '注册失败');
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateProfile = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const form = new FormData(e.currentTarget);
    const nickname = String(form.get('nickname') ?? '');
    const contact = String(form.get('contact') ?? '');
    const password = String(form.get('password') ?? '');
    setLoading(true);
    setError(null);
    try {
      await updateMe({
        nickname: nickname || undefined,
        contact: contact || undefined,
        password: password || undefined,
      });
      const info = await fetchMe();
      setMe(info);
      alert('更新成功');
    } catch (err: any) {
      setError(err?.response?.data?.message ?? '更新失败');
    } finally {
      setLoading(false);
    }
  };

  const loadUsers = async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await fetchUsers();
      setUsers(list);
    } catch (err: any) {
      setError(err?.response?.data?.message ?? '获取用户列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (view === 'admin') {
      loadUsers();
    }
  }, [view]);

  const handleSetRole = async (userId: string, role: string) => {
    await setUserRole({ userId, roles: [role] });
    await loadUsers();
  };

  const handleSetStatus = async (userId: string, status: string) => {
    await setUserStatus({ userId, status });
    await loadUsers();
  };

  const logout = () => {
    localStorage.removeItem('token');
    setMe(null);
    setView('login');
  };

  return (
    <div className="app">
      <header className="header">
        <div className="logo">用户管理系统</div>
        <nav className="nav">
          {!me && (
            <>
              <button onClick={() => setView('login')}>登录</button>
              <button onClick={() => setView('signup')}>注册</button>
            </>
          )}
          {me && (
            <>
              <button onClick={() => setView('profile')}>个人中心</button>
              {me.roles.includes('admin') && (
                <button onClick={() => setView('admin')}>管理员</button>
              )}
              <button onClick={logout}>退出登录</button>
            </>
          )}
        </nav>
      </header>

      <main className="main">
        {error && <div className="error">{error}</div>}
        {loading && <div className="loading">处理中...</div>}

        {view === 'login' && (
          <section className="card">
            <h2>登录</h2>
            <form onSubmit={handleLogin} className="form">
              <label>
                邮箱或手机号
                <input name="identifier" required />
              </label>
              <label>
                密码
                <input type="password" name="password" required />
              </label>
              <button type="submit">登录</button>
            </form>
          </section>
        )}

        {view === 'signup' && (
          <section className="card">
            <h2>注册</h2>
            <form onSubmit={handleSignup} className="form">
              <label>
                邮箱
                <input name="email" type="email" />
              </label>
              <label>
                手机号
                <input name="phone" />
              </label>
              <label>
                昵称
                <input name="nickname" />
              </label>
              <label>
                密码（至少8位）
                <input type="password" name="password" required minLength={8} />
              </label>
              <button type="submit">注册</button>
            </form>
          </section>
        )}

        {view === 'profile' && me && (
          <section className="card">
            <h2>个人中心</h2>
            <p>
              <strong>账号：</strong>
              {me.email || me.phone}
            </p>
            <p>
              <strong>角色：</strong>
              {me.roles.join(', ')}
            </p>
            <p>
              <strong>状态：</strong>
              {me.status}
            </p>
            <form onSubmit={handleUpdateProfile} className="form">
              <label>
                昵称
                <input name="nickname" defaultValue={me.nickname} />
              </label>
              <label>
                联系方式
                <input name="contact" defaultValue={me.contact} />
              </label>
              <label>
                新密码（可选）
                <input type="password" name="password" minLength={8} />
              </label>
              <button type="submit">更新信息</button>
            </form>
          </section>
        )}

        {view === 'admin' && me && me.roles.includes('admin') && (
          <section className="card">
            <h2>用户管理</h2>
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>账号</th>
                  <th>昵称</th>
                  <th>角色</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td>{u.id.slice(0, 8)}</td>
                    <td>{u.email || u.phone}</td>
                    <td>{u.nickname}</td>
                    <td>{u.roles.join(', ')}</td>
                    <td>{u.status}</td>
                    <td>
                      <select
                        value={u.roles[0]}
                        onChange={(e) => handleSetRole(u.id, e.target.value)}
                      >
                        <option value="admin">管理员</option>
                        <option value="user">普通用户</option>
                        <option value="guest">访客</option>
                      </select>
                      <select
                        value={u.status}
                        onChange={(e) => handleSetStatus(u.id, e.target.value)}
                      >
                        <option value="active">正常</option>
                        <option value="disabled">禁用</option>
                        <option value="pending">待激活</option>
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>
        )}
      </main>
    </div>
  );
};

