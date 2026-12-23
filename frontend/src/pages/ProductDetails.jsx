import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { ProductAPI, ReviewAPI, WishlistAPI } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import ProductCard from '../components/ProductCard';
import Loading from '../components/Loading';

export default function ProductDetails() {
  const { id } = useParams();
  const { user } = useAuth();
  const { addToCart } = useCart();
  const navigate = useNavigate();

  const [product, setProduct] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [recommended, setRecommended] = useState([]);
  const [selectedImg, setSelectedImg] = useState('');
  const [qty, setQty] = useState(1);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');

  const loadData = () => {
    Promise.all([
      ProductAPI.getById(id),
      ReviewAPI.getByProduct(id),
      ProductAPI.recommendations(id)
    ]).then(([pRes, rRes, recRes]) => {
      setProduct(pRes.data);
      setSelectedImg(pRes.data.images?.[0] || '');
      setReviews(rRes.data || []);
      setRecommended(recRes.data || []);
    });
  };

  useEffect(() => { loadData(); }, [id]);

  if (!product) return <Loading />;

  const handleAddToCart = async () => {
    if (!user) return navigate('/login');
    await addToCart(product.id, qty);
    alert('Added to cart!');
  };

  const handleWishlist = async () => {
    if (!user) return navigate('/login');
    await WishlistAPI.add(product.id);
    alert('Saved to wishlist!');
  };

  const handleReviewSubmit = async (e) => {
    e.preventDefault();
    if (!user) return navigate('/login');
    await ReviewAPI.submit(product.id, { rating: Number(rating), comment });
    setComment('');
    loadData();
  };

  return (
    <div className="container my-4">
      <div className="card border-0 shadow-sm p-4 mb-5">
        <div className="row g-4">
          <div className="col-md-5">
            <img src={selectedImg || 'https://via.placeholder.com/500'} alt={product.name}
              className="img-fluid rounded border w-100" style={{ maxHeight: 380, objectFit: 'cover' }} />
            <div className="d-flex gap-2 mt-2">
              {product.images?.map((img, i) => (
                <img key={i} src={img} alt="thumb" width={64} height={64}
                  className={`rounded border cursor-pointer ${selectedImg === img ? 'border-primary border-2' : ''}`}
                  style={{ objectFit: 'cover', cursor: 'pointer' }}
                  onClick={() => setSelectedImg(img)} />
              ))}
            </div>
          </div>
          <div className="col-md-7">
            <span className="badge bg-secondary mb-2">{product.categoryName}</span>
            <h2 className="fw-bold">{product.name}</h2>
            <p className="text-muted">Brand: <strong>{product.brand}</strong> · SKU: {product.sku}</p>
            <div className="mb-3">
              <span className="badge bg-warning text-dark me-2">★ {product.averageRating?.toFixed(1)}</span>
              <small className="text-muted">({product.reviewCount} reviews)</small>
            </div>
            <div className="d-flex align-items-baseline gap-3 mb-3">
              <h3 className="fw-bold text-primary mb-0">₹{Number(product.effectivePrice).toLocaleString('en-IN')}</h3>
              {product.discountPrice && product.discountPrice < product.price && (
                <span className="text-muted text-decoration-line-through fs-5">
                  ₹{Number(product.price).toLocaleString('en-IN')}
                </span>
              )}
            </div>
            <p className="mb-4">{product.description}</p>
            <p className={product.stockQuantity > 0 ? 'text-success fw-semibold' : 'text-danger fw-semibold'}>
              {product.stockQuantity > 0 ? `In Stock (${product.stockQuantity} available)` : 'Out of Stock'}
            </p>
            <div className="d-flex align-items-center gap-3 mt-3">
              <input type="number" min={1} max={Math.max(1, product.stockQuantity)} value={qty}
                onChange={(e) => setQty(Number(e.target.value))} className="form-control" style={{ width: 85 }} />
              <button className="btn btn-primary px-4" disabled={product.stockQuantity <= 0} onClick={handleAddToCart}>
                <i className="bi bi-cart-plus me-2"></i>Add to Cart
              </button>
              <button className="btn btn-outline-danger" onClick={handleWishlist}>
                <i className="bi bi-heart me-1"></i>Wishlist
              </button>
            </div>
          </div>
        </div>
      </div>

      <div className="row g-4 mb-5">
        <div className="col-md-7">
          <h5 className="fw-bold mb-3">Customer Reviews</h5>
          {reviews.length === 0 ? (
            <p className="text-muted">No reviews yet. Be the first to review this product.</p>
          ) : (
            reviews.map((r) => (
              <div className="card border-0 shadow-sm p-3 mb-2" key={r.id}>
                <div className="d-flex justify-content-between">
                  <strong>{r.userName}</strong>
                  <span className="text-warning">{'★'.repeat(r.rating)}</span>
                </div>
                <p className="mb-0 mt-1 text-secondary">{r.comment}</p>
              </div>
            ))
          )}
        </div>
        <div className="col-md-5">
          <div className="card border-0 shadow-sm p-3">
            <h6 className="fw-bold mb-3">Write a Review</h6>
            <form onSubmit={handleReviewSubmit}>
              <div className="mb-2">
                <label className="form-label small">Rating</label>
                <select className="form-select" value={rating} onChange={(e) => setRating(e.target.value)}>
                  {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} Stars</option>)}
                </select>
              </div>
              <div className="mb-3">
                <label className="form-label small">Comment</label>
                <textarea className="form-control" rows={3} required value={comment}
                  onChange={(e) => setComment(e.target.value)} />
              </div>
              <button className="btn btn-primary btn-sm w-100">Submit Review</button>
            </form>
          </div>
        </div>
      </div>

      {recommended.length > 0 && (
        <>
          <h5 className="fw-bold mb-3">Recommended Products</h5>
          <div className="row g-4">
            {recommended.map((p) => (
              <div className="col-sm-6 col-md-3" key={p.id}><ProductCard product={p} /></div>
            ))}
          </div>
        </>
      )}
    </div>
  );
}
