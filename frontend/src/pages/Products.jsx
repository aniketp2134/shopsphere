import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ProductAPI } from '../services/api';
import ProductCard from '../components/ProductCard';
import Loading from '../components/Loading';

export default function Products() {
  const [searchParams] = useSearchParams();
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [pageInfo, setPageInfo] = useState({ number: 0, totalPages: 1 });

  const [filters, setFilters] = useState({
    keyword: '',
    categoryId: searchParams.get('categoryId') || '',
    brand: '',
    minPrice: '',
    maxPrice: '',
    sortBy: 'createdAt',
    sortDir: 'desc',
    page: 0
  });

  useEffect(() => {
    ProductAPI.categories().then((res) => setCategories(res.data || []));
  }, []);

  useEffect(() => {
    setLoading(true);
    const params = {
      page: filters.page,
      size: 8,
      sortBy: filters.sortBy,
      sortDir: filters.sortDir
    };
    if (filters.keyword) params.keyword = filters.keyword;
    if (filters.categoryId) params.categoryId = filters.categoryId;
    if (filters.brand) params.brand = filters.brand;
    if (filters.minPrice) params.minPrice = filters.minPrice;
    if (filters.maxPrice) params.maxPrice = filters.maxPrice;

    ProductAPI.list(params)
      .then((res) => {
        setProducts(res.data.content || []);
        setPageInfo({ number: res.data.number, totalPages: res.data.totalPages || 1 });
      })
      .finally(() => setLoading(false));
  }, [filters]);

  return (
    <div className="container my-4">
      <h3 className="fw-bold mb-3">All Products</h3>
      <div className="card border-0 shadow-sm p-3 mb-4">
        <div className="row g-2">
          <div className="col-md-3">
            <input className="form-control" placeholder="Search products..." value={filters.keyword}
              onChange={(e) => setFilters({ ...filters, keyword: e.target.value, page: 0 })} />
          </div>
          <div className="col-md-2">
            <select className="form-select" value={filters.categoryId}
              onChange={(e) => setFilters({ ...filters, categoryId: e.target.value, page: 0 })}>
              <option value="">All Categories</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          <div className="col-md-2">
            <input className="form-control" placeholder="Min Price" type="number" value={filters.minPrice}
              onChange={(e) => setFilters({ ...filters, minPrice: e.target.value, page: 0 })} />
          </div>
          <div className="col-md-2">
            <input className="form-control" placeholder="Max Price" type="number" value={filters.maxPrice}
              onChange={(e) => setFilters({ ...filters, maxPrice: e.target.value, page: 0 })} />
          </div>
          <div className="col-md-3">
            <select className="form-select" value={`${filters.sortBy}-${filters.sortDir}`}
              onChange={(e) => {
                const [sortBy, sortDir] = e.target.value.split('-');
                setFilters({ ...filters, sortBy, sortDir, page: 0 });
              }}>
              <option value="createdAt-desc">Newest First</option>
              <option value="price-asc">Price: Low to High</option>
              <option value="price-desc">Price: High to Low</option>
              <option value="averageRating-desc">Top Rated</option>
            </select>
          </div>
        </div>
      </div>

      {loading ? <Loading /> : (
        <>
          <div className="row g-4">
            {products.length === 0 ? (
              <div className="text-center py-5 text-muted">No matching products found.</div>
            ) : (
              products.map((p) => (
                <div className="col-sm-6 col-md-4 col-lg-3" key={p.id}>
                  <ProductCard product={p} />
                </div>
              ))
            )}
          </div>
          <div className="d-flex justify-content-center gap-2 mt-4">
            <button className="btn btn-outline-secondary btn-sm" disabled={pageInfo.number === 0}
              onClick={() => setFilters({ ...filters, page: filters.page - 1 })}>Previous</button>
            <span className="align-self-center small">Page {pageInfo.number + 1} of {pageInfo.totalPages}</span>
            <button className="btn btn-outline-secondary btn-sm" disabled={pageInfo.number + 1 >= pageInfo.totalPages}
              onClick={() => setFilters({ ...filters, page: filters.page + 1 })}>Next</button>
          </div>
        </>
      )}
    </div>
  );
}
