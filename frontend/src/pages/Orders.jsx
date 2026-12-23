import React, { useEffect, useState } from 'react';
import { OrderAPI } from '../services/api';

export default function Orders() {
  const [orders, setOrders] = useState([]);

  const loadOrders = () => OrderAPI.myOrders().then((res) => setOrders(res.data || []));
  useEffect(() => { loadOrders(); }, []);

  const handleCancel = async (id) => {
    if (!window.confirm('Cancel this order?')) return;
    await OrderAPI.cancel(id);
    loadOrders();
  };

  const handleReturn = async (id) => {
    const reason = window.prompt('Enter reason for return:');
    if (!reason) return;
    await OrderAPI.requestReturn(id, reason);
    loadOrders();
  };

  const printInvoice = (order) => {
    const win = window.open('', '_blank');
    win.document.write(`
      <html><head><title>Invoice ${order.orderNumber}</title></head>
      <body style="font-family:sans-serif;padding:24px;">
        <h2>ShopSphere Tax Invoice</h2>
        <p><strong>Order:</strong> ${order.orderNumber} | <strong>Date:</strong> ${new Date(order.createdAt).toLocaleString()}</p>
        <p><strong>Shipping Address:</strong> ${order.shippingAddress}</p>
        <hr/>
        <ul>${order.items.map(i => `<li>${i.productName} x ${i.quantity} = Rs. ${i.lineTotal}</li>`).join('')}</ul>
        <p><strong>Subtotal:</strong> Rs. ${order.subtotal} | <strong>Discount:</strong> -Rs. ${order.discountAmount} | <strong>Delivery:</strong> Rs. ${order.deliveryCharge}</p>
        <h3>Total Paid: Rs. ${order.totalAmount}</h3>
      </body></html>
    `);
    win.document.close();
    win.print();
  };

  return (
    <div className="container my-4">
      <h3 className="fw-bold mb-4">My Orders</h3>
      {orders.length === 0 ? (
        <p className="text-muted">You haven't placed any orders yet.</p>
      ) : (
        orders.map((o) => (
          <div className="card border-0 shadow-sm p-4 mb-3" key={o.id}>
            <div className="d-flex flex-wrap justify-content-between align-items-center mb-2">
              <div>
                <h6 className="fw-bold mb-0">{o.orderNumber}</h6>
                <small className="text-muted">{new Date(o.createdAt).toLocaleString()}</small>
              </div>
              <div className="d-flex gap-2">
                <span className="badge bg-primary">{o.status}</span>
                <span className="badge bg-success">{o.paymentStatus}</span>
              </div>
            </div>
            <p className="small text-muted mb-2"><i className="bi bi-geo-alt me-1"></i>{o.shippingAddress}</p>
            <ul className="list-group list-group-flush mb-3">
              {o.items.map((item, idx) => (
                <li className="list-group-item px-0 d-flex justify-content-between" key={idx}>
                  <span>{item.productName} × {item.quantity}</span>
                  <strong>₹{Number(item.lineTotal).toLocaleString('en-IN')}</strong>
                </li>
              ))}
            </ul>
            <div className="d-flex flex-wrap justify-content-between align-items-center">
              <div className="fw-bold fs-5">Total: ₹{Number(o.totalAmount).toLocaleString('en-IN')}</div>
              <div className="d-flex gap-2">
                <button className="btn btn-sm btn-outline-secondary" onClick={() => printInvoice(o)}>
                  <i className="bi bi-printer me-1"></i>Invoice
                </button>
                {['PENDING', 'CONFIRMED'].includes(o.status) && (
                  <button className="btn btn-sm btn-outline-danger" onClick={() => handleCancel(o.id)}>Cancel</button>
                )}
                {o.status === 'DELIVERED' && (
                  <button className="btn btn-sm btn-outline-warning" onClick={() => handleReturn(o.id)}>Request Return</button>
                )}
              </div>
            </div>
          </div>
        ))
      )}
    </div>
  );
}
