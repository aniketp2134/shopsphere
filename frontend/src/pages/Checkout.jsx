import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AddressAPI, OrderAPI, PaymentAPI } from '../services/api';
import { useCart } from '../context/CartContext';

export default function Checkout() {
  const { cart, refreshCart } = useCart();
  const navigate = useNavigate();

  const [addresses, setAddresses] = useState([]);
  const [selectedAddressId, setSelectedAddressId] = useState('');
  const [newAddress, setNewAddress] = useState({
    recipientName: '', phone: '', streetLine: '', city: '', state: '', postalCode: '', country: 'India'
  });
  const [couponCode, setCouponCode] = useState('');
  const [discount, setDiscount] = useState(0);
  const [couponMsg, setCouponMsg] = useState('');
  const [placing, setPlacing] = useState(false);

  const loadAddresses = () => {
    AddressAPI.list().then((res) => {
      setAddresses(res.data || []);
      if (res.data?.length > 0 && !selectedAddressId) {
        setSelectedAddressId(res.data[0].id);
      }
    });
  };

  useEffect(() => { loadAddresses(); }, []);

  const handleSaveAddress = async (e) => {
    e.preventDefault();
    const res = await AddressAPI.create(newAddress);
    setSelectedAddressId(res.data.id);
    setNewAddress({ recipientName: '', phone: '', streetLine: '', city: '', state: '', postalCode: '', country: 'India' });
    loadAddresses();
  };

  const applyCoupon = async () => {
    setCouponMsg('');
    try {
      const res = await OrderAPI.validateCoupon(couponCode, cart.subtotal);
      setDiscount(Number(res.data.discountAmount));
      setCouponMsg(`Coupon ${res.data.code} applied! Saved ₹${res.data.discountAmount}`);
    } catch (err) {
      setDiscount(0);
      setCouponMsg(err.response?.data?.message || 'Invalid coupon');
    }
  };

  const handlePlaceOrder = async () => {
    if (!selectedAddressId) return alert('Please add/select a delivery address.');
    setPlacing(true);
    try {
      const orderRes = await OrderAPI.create({
        addressId: Number(selectedAddressId),
        couponCode: discount > 0 ? couponCode : null,
        idempotencyKey: `idem_${Date.now()}`
      });

      const payInit = await PaymentAPI.create(orderRes.data.id);
      await PaymentAPI.verify({
        gatewayOrderId: payInit.data.gatewayOrderId,
        gatewayPaymentId: `pay_test_${Date.now()}`,
        signature: 'TEST_MODE_SIGNATURE'
      });

      await refreshCart();
      alert(`Order ${orderRes.data.orderNumber} confirmed & paid!`);
      navigate('/orders');
    } catch (err) {
      alert(err.response?.data?.message || 'Checkout failed');
    } finally {
      setPlacing(false);
    }
  };

  const subtotal = Number(cart.subtotal || 0);
  const delivery = subtotal - discount >= 999 ? 0 : 79;
  const total = Math.max(0, subtotal - discount + delivery);

  return (
    <div className="container my-4">
      <h3 className="fw-bold mb-4">Checkout</h3>
      <div className="row g-4">
        <div className="col-lg-7">
          <div className="card border-0 shadow-sm p-4 mb-4">
            <h5 className="fw-bold mb-3">1. Delivery Address</h5>
            {addresses.map((a) => (
              <div className="form-check border rounded p-3 mb-2" key={a.id}>
                <input className="form-check-input" type="radio" name="address"
                  checked={Number(selectedAddressId) === a.id}
                  onChange={() => setSelectedAddressId(a.id)} />
                <label className="form-check-label ms-2">{a.formatted}</label>
              </div>
            ))}
            <hr />
            <h6 className="fw-semibold mb-2">Add New Address</h6>
            <form onSubmit={handleSaveAddress} className="row g-2">
              <div className="col-md-6">
                <input className="form-control form-control-sm" placeholder="Full Name" required
                  value={newAddress.recipientName} onChange={(e) => setNewAddress({ ...newAddress, recipientName: e.target.value })} />
              </div>
              <div className="col-md-6">
                <input className="form-control form-control-sm" placeholder="Phone" required
                  value={newAddress.phone} onChange={(e) => setNewAddress({ ...newAddress, phone: e.target.value })} />
              </div>
              <div className="col-12">
                <input className="form-control form-control-sm" placeholder="Street / Flat / Landmark" required
                  value={newAddress.streetLine} onChange={(e) => setNewAddress({ ...newAddress, streetLine: e.target.value })} />
              </div>
              <div className="col-md-4">
                <input className="form-control form-control-sm" placeholder="City" required
                  value={newAddress.city} onChange={(e) => setNewAddress({ ...newAddress, city: e.target.value })} />
              </div>
              <div className="col-md-4">
                <input className="form-control form-control-sm" placeholder="State" required
                  value={newAddress.state} onChange={(e) => setNewAddress({ ...newAddress, state: e.target.value })} />
              </div>
              <div className="col-md-4">
                <input className="form-control form-control-sm" placeholder="PIN Code" required
                  value={newAddress.postalCode} onChange={(e) => setNewAddress({ ...newAddress, postalCode: e.target.value })} />
              </div>
              <div className="col-12">
                <button className="btn btn-sm btn-outline-primary">Save Address</button>
              </div>
            </form>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="card border-0 shadow-sm p-4">
            <h5 className="fw-bold mb-3">2. Coupon & Payment</h5>
            <div className="input-group mb-2">
              <input className="form-control" placeholder="Try WELCOME10 or SAVE500"
                value={couponCode} onChange={(e) => setCouponCode(e.target.value)} />
              <button className="btn btn-outline-secondary" onClick={applyCoupon}>Apply</button>
            </div>
            {couponMsg && <small className="text-info d-block mb-3">{couponMsg}</small>}

            <div className="d-flex justify-content-between mb-1"><span>Subtotal</span><span>₹{subtotal.toLocaleString('en-IN')}</span></div>
            <div className="d-flex justify-content-between mb-1 text-success"><span>Discount</span><span>-₹{discount.toLocaleString('en-IN')}</span></div>
            <div className="d-flex justify-content-between mb-2"><span>Delivery</span><span>{delivery === 0 ? 'FREE' : `₹${delivery}`}</span></div>
            <hr />
            <div className="d-flex justify-content-between fs-5 fw-bold mb-3">
              <span>Total Payable</span>
              <span className="text-primary">₹{total.toLocaleString('en-IN')}</span>
            </div>
            <button className="btn btn-success w-100 py-2 fw-semibold" disabled={placing || subtotal === 0} onClick={handlePlaceOrder}>
              {placing ? 'Processing Payment...' : 'Pay & Place Order (Razorpay Test Mode)'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
