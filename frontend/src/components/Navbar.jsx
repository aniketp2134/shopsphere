import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const { cart } = useCart();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="navbar navbar-expand-lg navbar-dark bg-dark sticky-top shadow-sm">
      <div className="container">
        <Link className="navbar-brand fw-bold fs-4" to="/">
          <i className="bi bi-bag-check-fill text-primary me-2"></i>ShopSphere
        </Link>
        <button className="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav">
          <span className="navbar-toggler-icon"></span>
        </button>
        <div className="collapse navbar-collapse" id="mainNav">
          <ul className="navbar-nav me-auto">
            <li className="nav-item">
              <Link className="nav-link" to="/products">Shop All</Link>
            </li>
            {user && (
              <>
                <li className="nav-item">
                  <Link className="nav-link" to="/wishlist">Wishlist</Link>
                </li>
                <li className="nav-item">
                  <Link className="nav-link" to="/orders">My Orders</Link>
                </li>
              </>
            )}
            {isAdmin && (
              <li className="nav-item">
                <Link className="nav-link text-warning fw-semibold" to="/admin">
                  <i className="bi bi-speedometer2 me-1"></i>Admin Dashboard
                </Link>
              </li>
            )}
          </ul>
          <div className="d-flex align-items-center gap-3">
            <Link className="btn btn-outline-light position-relative btn-sm" to="/cart">
              <i className="bi bi-cart3 me-1"></i>Cart
              {cart.totalItems > 0 && (
                <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-primary">
                  {cart.totalItems}
                </span>
              )}
            </Link>
            {user ? (
              <div className="d-flex align-items-center gap-2 text-light">
                <span className="small d-none d-md-inline">Hi, {user.fullName.split(' ')[0]}</span>
                <button className="btn btn-sm btn-danger" onClick={handleLogout}>Logout</button>
              </div>
            ) : (
              <div className="d-flex gap-2">
                <Link className="btn btn-sm btn-outline-light" to="/login">Login</Link>
                <Link className="btn btn-sm btn-primary" to="/register">Register</Link>
              </div>
            )}
          </div>
        </div>
      </div>
    </nav>
  );
}
