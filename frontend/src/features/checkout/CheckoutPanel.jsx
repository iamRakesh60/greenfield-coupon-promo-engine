import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { resultsCleared, submitOrders } from './checkoutSlice';

const BURST_SIZE = 50;

const OUTCOME_LABELS = {
  ACCEPTED: 'Accepted',
  CODE_EXHAUSTED: 'Sold out',
  ALREADY_REDEEMED: 'Already used by this shopper',
  CODE_INACTIVE: 'Code is not active',
  CODE_NOT_FOUND: 'Code does not exist',
  PROMO_UNAVAILABLE: 'Promo service unavailable, safe to retry',
  UNREACHABLE: 'Checkout service not reachable'
};

const newId = (prefix) => `${prefix}-${crypto.randomUUID().slice(0, 8)}`;

// Each mode exercises a different rule of the promo service.
const MODES = {
  newShopper: {
    label: 'New shopper every time (tests the limit)',
    order: () => ({ userId: newId('user'), orderId: newId('order') })
  },
  newOrder: {
    label: 'Same shopper, new order (tests once per user)',
    order: (cart) => ({ userId: cart.userId, orderId: newId('order') })
  },
  retry: {
    label: 'Same shopper, same order (tests safe retries)',
    order: (cart) => cart
  }
};

export default function CheckoutPanel() {
  const dispatch = useDispatch();
  const promoCode = useSelector((state) => state.promo.code);
  const { inFlight, totals, last } = useSelector((state) => state.checkout);
  const [mode, setMode] = useState('newShopper');
  const [cart] = useState(() => ({ userId: newId('user'), orderId: newId('order') }));

  // The buttons stay enabled while requests are running on purpose: this page
  // exists to show that the server holds the limit, not the UI.
  const redeem = (count) => {
    const orders = Array.from({ length: count }, () => MODES[mode].order(cart));
    dispatch(submitOrders({ promoCode, orders }));
  };

  return (
    <section>
      <h2>Checkout</h2>
      {Object.entries(MODES).map(([key, { label }]) => (
        <label key={key} className="option">
          <input type="radio" name="mode" checked={mode === key} onChange={() => setMode(key)} />
          {label}
        </label>
      ))}

      <div className="row">
        <button className="primary" onClick={() => redeem(1)}>Redeem {promoCode}</button>
        <button onClick={() => redeem(BURST_SIZE)}>Send {BURST_SIZE} at once</button>
        <button onClick={() => dispatch(resultsCleared())}>Clear results</button>
      </div>

      <h3>Results {inFlight > 0 && `(${inFlight} running)`}</h3>
      {last && <p>Last: {last.userId} / {last.orderId} - {OUTCOME_LABELS[last.outcome] ?? last.outcome}</p>}
      <ul>
        {Object.entries(totals).map(([outcome, count]) => (
          <li key={outcome}>{OUTCOME_LABELS[outcome] ?? outcome}: <strong>{count}</strong></li>
        ))}
      </ul>
    </section>
  );
}
