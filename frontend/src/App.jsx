import React from 'react';
import PromoPanel from './features/promo/PromoPanel';
import CheckoutPanel from './features/checkout/CheckoutPanel';

export default function App() {
  return (
    <main>
      <h1>Promo checkout</h1>
      <PromoPanel />
      <CheckoutPanel />
    </main>
  );
}
