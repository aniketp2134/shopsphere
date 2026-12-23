import React, { useEffect, useState } from 'react';
import { AdminAPI, ProductAPI } from '../services/api';

const EMPTY_PRODUCT = {
  name: '',
  brand: '',
  sku: '',
  price: '',
  discountPrice: '',
  categoryId: '',
  stockQuantity: 10,
  lowStockThreshold: 5,
  description: '',
  imageUrlsText: ''
};

export default function AdminDashboard() {
  const [tab, setTab] = useState('overview');
  const [stats, setStats] = useState({});
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [users, setUsers] = useState([]);
  const [categories, setCategories] = useState([]);
  const [coupons, setCoupons] = useState([]);
  const [logs, setLogs] = useState([]);

  const [newProd, setNewProd] = useState(EMPTY_PRODUCT);
  const [editingId, setEditingId] = useState(null);
  const [editProd, setEditProd] = useState(EMPTY_PRODUCT);

  const loadAll = () => {
    AdminAPI.dashboard().then((r) => setStats(r.data));
    ProductAPI.list({ page: 0, size: 100 }).then((r) => setProducts(r.data.content || []));
    AdminAPI.orders().then((r) => setOrders(r.data));
    AdminAPI.inventory().then((r) => setInventory(r.data));
    AdminAPI.users().then((r) => setUsers(r.data));
    ProductAPI.categories().then((r) => setCategories(r.data));
    AdminAPI.coupons().then((r) => setCoupons(r.data));
    AdminAPI.auditLogs().then((r) => setLogs(r.data));
  };

  useEffect(() => { loadAll(); }, []);

  const buildProductPayload = (form) => ({
    name: form.name,
    brand: form.brand,
    sku: form.sku,
    price: Number(form.price),
    discountPrice: form.discountPrice !== '' && form.discountPrice !== null ? Number(form.discountPrice) : null,
    categoryId: Number(form.categoryId),
    stockQuantity: Number(form.stockQuantity),
    lowStockThreshold: Number(form.lowStockThreshold || 5),
    description: form.description,
    imageUrls: form.imageUrlsText
      ? form.imageUrlsText.split(',').map((u) => u.trim()).filter(Boolean)
      : []
  });

  const handleCreateProduct = async (e) => {
    e.preventDefault();
    try {
      await AdminAPI.createProduct(buildProductPayload(newProd));
      alert('Product created!');
      setNewProd(EMPTY_PRODUCT);
      loadAll();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create product');
    }
  };

  const startEditingProduct = (p) => {
    setEditingId(p.id);
    setEditProd({
      name: p.name || '',
      brand: p.brand || '',
      sku: p.sku || '',
      price: p.price ?? '',
      discountPrice: p.discountPrice ?? '',
      categoryId: p.categoryId ?? '',
      stockQuantity: p.stockQuantity ?? 0,
      lowStockThreshold: p.lowStockThreshold ?? 5,
      description: p.description || '',
      imageUrlsText: (p.images || []).join(', ')
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleUpdateProduct = async (e) => {
    e.preventDefault();
    try {
      await AdminAPI.updateProduct(editingId, buildProductPayload(editProd));
      alert('Product updated successfully!');
      setEditingId(null);
      setEditProd(EMPTY_PRODUCT);
      loadAll();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update product');
    }
  };

  const handleDeleteProduct = async (id, name) => {
    if (!window.confirm(`Remove "${name}" from storefront?`)) return;
    try {
      await AdminAPI.deleteProduct(id);
      if (editingId === id) setEditingId(null);
      loadAll();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to delete product');
    }
  };

  const handleStatusChange = async (orderId, status) => {
    await AdminAPI.updateOrderStatus(orderId, status);
    loadAll();
  };

  const handleStockUpdate = async (productId, currentQty) => {
    const val = window.prompt('Enter updated stock quantity:', currentQty);
    if (val === null) return;
    await AdminAPI.updateStock(productId, Number(val));
    loadAll();
  };

  return (
    <div className="container my-4">
      <h3 className="fw-bold mb-4">Admin Dashboard</h3>
      <div className="row g-3 mb-4">
        <div className="col-md-3">
          <div className="card stat-card p-3 bg-primary text-white">
            <small>Total Revenue</small>
            <h4 className="fw-bold mb-0">₹{Number(stats.totalRevenue || 0).toLocaleString('en-IN')}</h4>
          </div>
        </div>
        <div className="col-md-3">
          <div className="card stat-card p-3 bg-success text-white">
            <small>Total Orders</small>
            <h4 className="fw-bold mb-0">{stats.totalOrders || 0}</h4>
          </div>
        </div>
        <div className="col-md-3">
          <div className="card stat-card p-3 bg-dark text-white">
            <small>Total Users</small>
            <h4 className="fw-bold mb-0">{stats.totalUsers || 0}</h4>
          </div>
        </div>
        <div className="col-md-3">
          <div className="card stat-card p-3 bg-warning text-dark">
            <small>Low Stock Alerts</small>
            <h4 className="fw-bold mb-0">{stats.lowStockCount || 0}</h4>
          </div>
        </div>
      </div>

      <ul className="nav nav-tabs mb-4">
        {['overview', 'products', 'add-product', 'orders', 'inventory', 'users', 'coupons', 'audit'].map((t) => (
          <li className="nav-item" key={t}>
            <button className={`nav-link text-capitalize ${tab === t ? 'active fw-bold' : ''}`} onClick={() => setTab(t)}>
              {t.replace('-', ' ')}
            </button>
          </li>
        ))}
      </ul>

      {tab === 'overview' && (
        <div className="card border-0 shadow-sm p-4">
          <h5 className="fw-bold">Platform Summary</h5>
          <p className="text-muted mb-0">
            Total Active Catalog Products: <strong>{products.length}</strong> · Active Coupons: <strong>{coupons.length}</strong>.
            Use the tabs above to edit or add products, update order fulfillment status, adjust stock levels, or inspect admin audit logs.
          </p>
        </div>
      )}

      {tab === 'products' && (
        <div>
          {editingId && (
            <div className="card border-primary shadow-sm p-4 mb-4">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <h5 className="fw-bold text-primary mb-0">Edit Product #{editingId}</h5>
                <button className="btn btn-sm btn-outline-secondary" onClick={() => setEditingId(null)}>Cancel</button>
              </div>
              <form onSubmit={handleUpdateProduct} className="row g-3">
                <div className="col-md-6">
                  <label className="form-label small">Product Name</label>
                  <input className="form-control" required value={editProd.name}
                    onChange={(e) => setEditProd({ ...editProd, name: e.target.value })} />
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Brand</label>
                  <input className="form-control" required value={editProd.brand}
                    onChange={(e) => setEditProd({ ...editProd, brand: e.target.value })} />
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Unique SKU</label>
                  <input className="form-control" required value={editProd.sku}
                    onChange={(e) => setEditProd({ ...editProd, sku: e.target.value })} />
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Price (INR)</label>
                  <input type="number" step="0.01" className="form-control" required value={editProd.price}
                    onChange={(e) => setEditProd({ ...editProd, price: e.target.value })} />
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Discount Price (Optional)</label>
                  <input type="number" step="0.01" className="form-control" value={editProd.discountPrice}
                    onChange={(e) => setEditProd({ ...editProd, discountPrice: e.target.value })} />
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Category</label>
                  <select className="form-select" required value={editProd.categoryId}
                    onChange={(e) => setEditProd({ ...editProd, categoryId: e.target.value })}>
                    <option value="">Select Category</option>
                    {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                  </select>
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Stock Quantity</label>
                  <input type="number" min={0} className="form-control" required value={editProd.stockQuantity}
                    onChange={(e) => setEditProd({ ...editProd, stockQuantity: e.target.value })} />
                </div>
                <div className="col-md-3">
                  <label className="form-label small">Low Stock Alert Threshold</label>
                  <input type="number" min={1} className="form-control" required value={editProd.lowStockThreshold}
                    onChange={(e) => setEditProd({ ...editProd, lowStockThreshold: e.target.value })} />
                </div>
                <div className="col-md-9">
                  <label className="form-label small">Image URLs (comma-separated for multiple images)</label>
                  <input className="form-control" value={editProd.imageUrlsText}
                    onChange={(e) => setEditProd({ ...editProd, imageUrlsText: e.target.value })} />
                </div>
                <div className="col-12">
                  <label className="form-label small">Description</label>
                  <textarea className="form-control" rows={3} value={editProd.description}
                    onChange={(e) => setEditProd({ ...editProd, description: e.target.value })} />
                </div>
                <div className="col-12 d-flex gap-2">
                  <button className="btn btn-primary">Save Changes</button>
                  <button type="button" className="btn btn-outline-secondary" onClick={() => setEditingId(null)}>Cancel</button>
                </div>
              </form>
            </div>
          )}

          <div className="table-responsive bg-white rounded shadow-sm p-3">
            <table className="table align-middle mb-0">
              <thead>
                <tr>
                  <th>Product</th>
                  <th>SKU</th>
                  <th>Category</th>
                  <th>Price</th>
                  <th>Stock</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {products.map((p) => (
                  <tr key={p.id}>
                    <td>
                      <div className="d-flex align-items-center gap-2">
                        <img
                          src={p.images?.[0] || 'https://via.placeholder.com/48'}
                          alt={p.name}
                          width={44}
                          height={44}
                          className="rounded"
                          style={{ objectFit: 'cover' }}
                        />
                        <div>
                          <div className="fw-semibold">{p.name}</div>
                          <small className="text-muted">{p.brand}</small>
                        </div>
                      </div>
                    </td>
                    <td><code>{p.sku}</code></td>
                    <td>{p.categoryName}</td>
                    <td>
                      <strong>₹{Number(p.effectivePrice).toLocaleString('en-IN')}</strong>
                      {p.discountPrice && p.discountPrice < p.price && (
                        <small className="text-muted text-decoration-line-through ms-1">
                          ₹{Number(p.price).toLocaleString('en-IN')}
                        </small>
                      )}
                    </td>
                    <td>{p.stockQuantity}</td>
                    <td>
                      <div className="d-flex gap-2">
                        <button className="btn btn-sm btn-outline-primary" onClick={() => startEditingProduct(p)}>
                          Edit
                        </button>
                        <button className="btn btn-sm btn-outline-danger" onClick={() => handleDeleteProduct(p.id, p.name)}>
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'add-product' && (
        <div className="card border-0 shadow-sm p-4">
          <h5 className="fw-bold mb-3">Add New Product</h5>
          <form onSubmit={handleCreateProduct} className="row g-3">
            <div className="col-md-6"><input className="form-control" placeholder="Product Name" required value={newProd.name} onChange={(e) => setNewProd({ ...newProd, name: e.target.value })} /></div>
            <div className="col-md-3"><input className="form-control" placeholder="Brand" required value={newProd.brand} onChange={(e) => setNewProd({ ...newProd, brand: e.target.value })} /></div>
            <div className="col-md-3"><input className="form-control" placeholder="Unique SKU" required value={newProd.sku} onChange={(e) => setNewProd({ ...newProd, sku: e.target.value })} /></div>
            <div className="col-md-3"><input type="number" step="0.01" className="form-control" placeholder="Price (INR)" required value={newProd.price} onChange={(e) => setNewProd({ ...newProd, price: e.target.value })} /></div>
            <div className="col-md-3"><input type="number" step="0.01" className="form-control" placeholder="Discount Price (Optional)" value={newProd.discountPrice} onChange={(e) => setNewProd({ ...newProd, discountPrice: e.target.value })} /></div>
            <div className="col-md-3">
              <select className="form-select" required value={newProd.categoryId} onChange={(e) => setNewProd({ ...newProd, categoryId: e.target.value })}>
                <option value="">Select Category</option>
                {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
            <div className="col-md-3"><input type="number" min={0} className="form-control" placeholder="Stock Qty" required value={newProd.stockQuantity} onChange={(e) => setNewProd({ ...newProd, stockQuantity: e.target.value })} /></div>
            <div className="col-12"><input className="form-control" placeholder="Image URLs (comma-separated, e.g. https://...)" value={newProd.imageUrlsText} onChange={(e) => setNewProd({ ...newProd, imageUrlsText: e.target.value })} /></div>
            <div className="col-12"><textarea className="form-control" rows={3} placeholder="Product Description" value={newProd.description} onChange={(e) => setNewProd({ ...newProd, description: e.target.value })} /></div>
            <div className="col-12"><button className="btn btn-primary">Create Product</button></div>
          </form>
        </div>
      )}

      {tab === 'orders' && (
        <div className="table-responsive bg-white rounded shadow-sm p-3">
          <table className="table align-middle mb-0">
            <thead><tr><th>Order #</th><th>Customer</th><th>Total</th><th>Payment</th><th>Status</th></tr></thead>
            <tbody>
              {orders.map((o) => (
                <tr key={o.id}>
                  <td className="fw-semibold">{o.orderNumber}</td>
                  <td>{o.customerName}</td>
                  <td>₹{Number(o.totalAmount).toLocaleString('en-IN')}</td>
                  <td><span className="badge bg-info text-dark">{o.paymentStatus}</span></td>
                  <td>
                    <select className="form-select form-select-sm" value={o.status}
                      onChange={(e) => handleStatusChange(o.id, e.target.value)}>
                      {['PENDING', 'CONFIRMED', 'PACKED', 'SHIPPED', 'DELIVERED', 'CANCELLED'].map((s) => (
                        <option key={s} value={s}>{s}</option>
                      ))}
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'inventory' && (
        <div className="table-responsive bg-white rounded shadow-sm p-3">
          <table className="table align-middle mb-0">
            <thead><tr><th>Product</th><th>SKU</th><th>Stock</th><th>Alert</th><th>Action</th></tr></thead>
            <tbody>
              {inventory.map((i) => (
                <tr key={i.inventoryId}>
                  <td>{i.productName}</td>
                  <td><code>{i.sku}</code></td>
                  <td className="fw-bold">{i.stockQuantity}</td>
                  <td>{i.lowStock ? <span className="badge bg-danger">Low Stock</span> : <span className="badge bg-success">Healthy</span>}</td>
                  <td><button className="btn btn-sm btn-outline-primary" onClick={() => handleStockUpdate(i.productId, i.stockQuantity)}>Update Stock</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'users' && (
        <div className="table-responsive bg-white rounded shadow-sm p-3">
          <table className="table align-middle mb-0">
            <thead><tr><th>Name</th><th>Email</th><th>Roles</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td>{u.fullName}</td>
                  <td>{u.email}</td>
                  <td>{u.roles?.join(', ')}</td>
                  <td>{u.active ? <span className="badge bg-success">Active</span> : <span className="badge bg-secondary">Disabled</span>}</td>
                  <td><button className="btn btn-sm btn-outline-dark" onClick={() => AdminAPI.toggleUser(u.id).then(loadAll)}>Toggle</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'coupons' && (
        <div className="table-responsive bg-white rounded shadow-sm p-3">
          <table className="table align-middle mb-0">
            <thead><tr><th>Code</th><th>Type</th><th>Value</th><th>Min Order</th><th>Used</th></tr></thead>
            <tbody>
              {coupons.map((c) => (
                <tr key={c.id}>
                  <td className="fw-bold">{c.code}</td>
                  <td>{c.discountType}</td>
                  <td>{c.discountValue}</td>
                  <td>₹{c.minOrderAmount}</td>
                  <td>{c.usedCount} / {c.usageLimit}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'audit' && (
        <div className="table-responsive bg-white rounded shadow-sm p-3">
          <table className="table table-sm mb-0">
            <thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
            <tbody>
              {logs.map((l) => (
                <tr key={l.id}>
                  <td>{new Date(l.createdAt).toLocaleString()}</td>
                  <td>{l.actorEmail}</td>
                  <td><span className="badge bg-secondary">{l.action}</span></td>
                  <td>{l.entityType} #{l.entityId}</td>
                  <td>{l.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}