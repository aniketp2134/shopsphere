import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { CartAPI } from '../services/api';
import { useAuth } from './AuthContext';

const CartContext = createContext(null);

export function CartProvider({ children }) {
  const { user } = useAuth();
  const [cart, setCart] = useState({ items: [], totalItems: 0, subtotal: 0 });

  const refreshCart = useCallback(async () => {
    if (!user) {
      setCart({ items: [], totalItems: 0, subtotal: 0 });
      return;
    }
    try {
      const res = await CartAPI.get();
      setCart(res.data);
    } catch {
      setCart({ items: [], totalItems: 0, subtotal: 0 });
    }
  }, [user]);

  useEffect(() => {
    refreshCart();
  }, [refreshCart]);

  const addToCart = async (productId, qty = 1) => {
    const res = await CartAPI.add(productId, qty);
    setCart(res.data);
  };

  const updateQuantity = async (itemId, qty) => {
    const res = await CartAPI.update(itemId, qty);
    setCart(res.data);
  };

  const removeItem = async (itemId) => {
    const res = await CartAPI.remove(itemId);
    setCart(res.data);
  };

  return (
    <CartContext.Provider value={{ cart, refreshCart, addToCart, updateQuantity, removeItem }}>
      {children}
    </CartContext.Provider>
  );
}

export const useCart = () => useContext(CartContext);
