import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function ProductCard({ product }) {
  const { user } = useAuth();
  const { addToCart } = useCart();
  const navigate = useNavigate();

  const img = product.images?.[0] || 'https://via.placeholder.com/400x300?text=ShopSphere';
  const hasDiscount = product.discountPrice && product.discountPrice < product.price;

  const handleAdd = async () => {
    if (!user) {
      navigate('/login');
      return;
    }
    try {
      await addToCart(product.id, 1);
      alert(`${product.name} added to cart!`);
    } catch (err) {
      alert(err.response?.data?.message || 'Unable to add item');
    }
  };

  return (
    <div className="card product-card h-100">
      <Link to={`/products/${product.id}`} className="product-img-wrap d-block">
        <img src={img} alt={product.name} />
      </Link>
      <div className="card-body d-flex flex-column">
        <div className="d-flex justify-content-between align-items-center mb-1">
          <span className="badge bg-light text-dark border">{product.categoryName}</span>
          <small className="text-warning fw-semibold">
            <i className="bi bi-star-fill me-1"></i>{product.averageRating?.toFixed(1) || '4.5'}
          </small>
        </div>
        <Link to={`/products/${product.id}`} className="text-decoration-none text-dark">
          <h6 className="card-title fw-bold mb-1">{product.name}</h6>
        </Link>
        <small className="text-muted mb-2">{product.brand}</small>

        <div className="mt-auto">
          <div className="d-flex align-items-baseline gap-2 mb-2">
            <span className="fs-5 fw-bold text-primary">
              ₹{Number(product.effectivePrice).toLocaleString('en-IN')}
            </span>
            {hasDiscount && (
              <small className="text-muted text-decoration-line-through">
                ₹{Number(product.price).toLocaleString('en-IN')}
              </small>
            )}
          </div>
          <div className="d-flex justify-content-between align-items-center">
            <small className={product.stockQuantity > 0 ? 'text-success' : 'text-danger'}>
              {product.stockQuantity > 0 ? `${product.stockQuantity} in stock` : 'Out of stock'}
            </small>
            <button
              className="btn btn-sm btn-primary"
              disabled={product.stockQuantity <= 0}
              onClick={handleAdd}
            >
              <i className="bi bi-cart-plus me-1"></i>Add
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
