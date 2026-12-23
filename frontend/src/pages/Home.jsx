import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ProductAPI } from '../services/api';
import ProductCard from '../components/ProductCard';
import Loading from '../components/Loading';

export default function Home() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([ProductAPI.list({ page: 0, size: 8 }), ProductAPI.categories()])
      .then(([prodRes, catRes]) => {
        setProducts(prodRes.data.content || []);
        setCategories(catRes.data || []);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="container my-4">
      <div className="hero-banner text-white p-5 mb-5 shadow">
        <div className="row align-items-center">
          <div className="col-lg-8">
            <span className="badge bg-warning text-dark mb-2">Use Code WELCOME10 for 10% OFF</span>
            <h1 className="display-5 fw-bold mb-3">Upgrade Your Everyday Tech & Lifestyle</h1>
            <p className="lead text-light opacity-75 mb-4">
              ShopSphere brings electronics, fashion, audio, and smart home essentials together with fast checkout, order tracking, and instant savings.
            </p>
            <Link to="/products" className="btn btn-light btn-lg fw-semibold px-4">
              Explore Products <i className="bi bi-arrow-right ms-2"></i>
            </Link>
          </div>
        </div>
      </div>

      <h4 className="fw-bold mb-3">Shop by Category</h4>
      <div className="row g-3 mb-5">
        {categories.map((cat) => (
          <div className="col-6 col-md-3" key={cat.id}>
            <Link to={`/products?categoryId=${cat.id}`} className="text-decoration-none">
              <div className="card border-0 shadow-sm p-3 text-center h-100">
                <i className="bi bi-grid-fill fs-3 text-primary mb-2"></i>
                <h6 className="fw-bold text-dark mb-1">{cat.name}</h6>
                <small className="text-muted">{cat.description}</small>
              </div>
            </Link>
          </div>
        ))}
      </div>

      <div className="d-flex justify-content-between align-items-center mb-3">
        <h4 className="fw-bold mb-0">Featured Products</h4>
        <Link to="/products" className="btn btn-sm btn-outline-primary">View All</Link>
      </div>

      {loading ? (
        <Loading />
      ) : (
        <div className="row g-4">
          {products.map((p) => (
            <div className="col-sm-6 col-md-4 col-lg-3" key={p.id}>
              <ProductCard product={p} />
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
