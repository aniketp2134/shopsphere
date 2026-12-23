import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useCart } from '../context/CartContext';

export default function Cart() {
  const { cart, updateQuantity, removeItem } = useCart();
  const navigate = useNavigate();

  if (!cart.items || cart.items.length === 0) {
    return (
      <div className="container my-5 text-center">
        <h4>Your cart is empty</h4>
        <p className="text-muted">Browse our catalog and add items to get started.</p>
        <Link to="/products" className="btn btn-primary">Shop Now</Link>
      </div>
    );
  }

  return (
    <div className="container my-4">
      <h3 className="fw-bold mb-4">Shopping Cart ({cart.totalItems} items)</h3>
      <div className="row g-4">
        <div className="col-lg-8">
          {cart.items.map((item) => (
            <div className="card border-0 shadow-sm p-3 mb-3" key={item.itemId}>
              <div className="d-flex align-items-center gap-3">
                <img src={item.imageUrl || 'https://via.placeholder.com/80'} alt={item.productName}
                  width={80} height={80} className="rounded" style={{ objectFit: 'cover' }} />
                <div className="flex-grow-1">
                  <h6 className="fw-bold mb-0">{item.productName}</h6>
                  <small className="text-muted">{item.brand}</small>
                  <div className="text-primary fw-semibold mt-1">₹{Number(item.unitPrice).toLocaleString('en-IN')}</div>
                </div>
                <div className="d-flex align-items-center gap-2">
                  <button className="btn btn-sm btn-outline-secondary"
                    disabled={item.quantity <= 1}
                    onClick={() => updateQuantity(item.itemId, item.quantity - 1)}>-</button>
                  <span className="fw-bold px-2">{item.quantity}</span>
                  <button className="btn btn-sm btn-outline-secondary"
                    disabled={item.quantity >= item.availableStock}
                    onClick={() => updateQuantity(item.itemId, item.quantity + 1)}>+</button>
                </div>
                <div className="fw-bold" style={{ minWidth: 95, textAlign: 'right' }}>
                  ₹{Number(item.lineTotal).toLocaleString('en-IN')}
                </div>
                <button className="btn btn-sm btn-outline-danger" onClick={() => removeItem(item.itemId)}>
                  <i className="bi bi-trash"></i>
                </button>
              </div>
            </div>
          ))}
        </div>
        <div className="col-lg-4">
          <div className="card border-0 shadow-sm p-4">
            <h5 className="fw-bold mb-3">Order Summary</h5>
            <div className="d-flex justify-content-between mb-2">
              <span>Subtotal</span>
              <strong>₹{Number(cart.subtotal).toLocaleString('en-IN')}</strong>
            </div>
            <div className="d-flex justify-content-between mb-3 text-muted small">
              <span>Delivery</span>
              <span>{Number(cart.subtotal) >= 999 ? 'FREE' : '₹79'}</span>
            </div>
            <hr />
            <button className="btn btn-primary w-100 py-2" onClick={() => navigate('/checkout')}>
              Proceed to Checkout
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
