import React, { useEffect, useState } from 'react';
import { WishlistAPI } from '../services/api';
import { useCart } from '../context/CartContext';

export default function Wishlist() {
  const [items, setItems] = useState([]);
  const { addToCart } = useCart();

  const load = () => WishlistAPI.get().then((res) => setItems(res.data || []));
  useEffect(() => { load(); }, []);

  const moveToCart = async (productId) => {
    await addToCart(productId, 1);
    await WishlistAPI.remove(productId);
    load();
  };

  return (
    <div className="container my-4">
      <h3 className="fw-bold mb-4">My Wishlist</h3>
      {items.length === 0 ? (
        <p className="text-muted">No saved products yet.</p>
      ) : (
        <div className="row g-3">
          {items.map((p) => (
            <div className="col-md-4" key={p.id}>
              <div className="card border-0 shadow-sm p-3 h-100">
                <h6 className="fw-bold">{p.name}</h6>
                <p className="text-primary fw-bold">₹{Number(p.effectivePrice).toLocaleString('en-IN')}</p>
                <div className="d-flex gap-2 mt-auto">
                  <button className="btn btn-sm btn-primary" onClick={() => moveToCart(p.id)}>Move to Cart</button>
                  <button className="btn btn-sm btn-outline-danger" onClick={() => WishlistAPI.remove(p.id).then(load)}>Remove</button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
