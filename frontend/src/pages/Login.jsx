import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data = await login(email, password);
      if (data.roles?.includes('ROLE_ADMIN')) {
        navigate('/admin');
      } else {
        navigate('/');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Please check credentials.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container my-5" style={{ maxWidth: 460 }}>
      <div className="card shadow-sm border-0 p-4">
        <h3 className="fw-bold mb-1">Welcome Back</h3>
        <p className="text-muted mb-4">Sign in to your ShopSphere account</p>
        {error && <div className="alert alert-danger">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <label className="form-label">Email Address</label>
            <input type="email" className="form-control" required value={email} onChange={(e) => setEmail(e.target.value)} />
          </div>
          <div className="mb-3">
            <label className="form-label">Password</label>
            <input type="password" className="form-control" required value={password} onChange={(e) => setPassword(e.target.value)} />
          </div>
          <button className="btn btn-primary w-100 py-2" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
        <div className="mt-4 p-3 bg-light rounded small">
          <div className="fw-bold mb-1">Demo Credentials:</div>
          <div>Admin: <code>admin@shopsphere.com</code> / <code>Admin@123</code></div>
          <div>Customer: <code>customer@shopsphere.com</code> / <code>Customer@123</code></div>
        </div>
        <p className="text-center mt-3 mb-0 small">
          New to ShopSphere? <Link to="/register">Create an account</Link>
        </p>
      </div>
    </div>
  );
}
