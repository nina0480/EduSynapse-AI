import { useEffect, useState } from 'react';
import { api } from '../services/api.js';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { Button, Field } from '../components/ui.jsx';
import { landingPath } from '../utils/permissions.js';

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export default function Login() {
  const { user, login } = useAuth();
  const nav = useNavigate();
  const loc = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const [openLogin, setOpenLogin] = useState(false);

  useEffect(() => { api.get('/auth/config').then((c) => setOpenLogin(!!c.openLogin)).catch(() => {}); }, []);

  if (user) return <Navigate to={landingPath(user.role)} replace />;

  const submit = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!openLogin && !form.email.trim()) errs.email = 'Email is required'; else if (!openLogin && !EMAIL.test(form.email.trim())) errs.email = 'Enter a valid email address';
    if (!openLogin && !form.password) errs.password = 'Password is required';
    setErrors(errs); setFormError('');
    if (Object.keys(errs).length) return;
    setBusy(true);
    try {
      const u = await login(form.email.trim(), form.password);
      const from = loc.state?.from;
      nav(from && from !== '/login' ? from : landingPath(u.role), { replace: true });
    } catch (err) {
      setFormError(err.status === 401 ? 'Invalid email or password.' : err.message);
      setBusy(false);
    }
  };

  const bind = (k) => ({ value: form[k], onChange: (e) => { setForm({ ...form, [k]: e.target.value }); setErrors({ ...errors, [k]: undefined }); } });

  return (
    <div className="relative flex min-h-full items-center justify-center overflow-hidden bg-navy px-4 py-10">
      <div className="pointer-events-none absolute -left-32 -top-32 h-96 w-96 rounded-full bg-violet/30 blur-3xl" />
      <div className="pointer-events-none absolute -bottom-32 -right-32 h-96 w-96 rounded-full bg-cyan/20 blur-3xl" />
      <div className="relative w-full max-w-md">
        <div className="mb-8 text-center">
          <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-violet to-cyan text-2xl font-bold shadow-glow">E</div>
          <h1 className="text-3xl font-bold tracking-tight">EduSynapse <span className="bg-gradient-to-r from-violet-soft to-cyan bg-clip-text text-transparent">AI</span></h1>
          <p className="mt-2 text-sm text-ink-muted">Intelligent Education. Connected Institutions. Autonomous Decisions.</p>
        </div>
        <form onSubmit={submit} noValidate className="card space-y-5 p-6 shadow-2xl">
          <div>
            <h2 className="text-lg font-semibold">Sign in</h2>
            <p className="text-sm text-ink-muted">Use your institution account to continue.</p>
          </div>
          {formError && <p className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-sm text-rose-200" role="alert">{formError}</p>}
          <Field label="Email" error={errors.email}>
            <input type={openLogin ? 'text' : 'email'} autoComplete="username" autoFocus className={`input ${errors.email ? 'input-error' : ''}`} placeholder="you@institution.com" {...bind('email')} />
          </Field>
          <Field label="Password" error={errors.password}>
            <input type="password" autoComplete="current-password" className={`input ${errors.password ? 'input-error' : ''}`} placeholder="••••••••" {...bind('password')} />
          </Field>
          <Button type="submit" loading={busy} className="w-full">Sign in</Button>
        </form>
      </div>
    </div>
  );
}
